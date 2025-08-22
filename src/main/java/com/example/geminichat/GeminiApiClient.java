package com.example.geminichat;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

public class GeminiApiClient {
    
    private final ConfigManager configManager;
    private final HttpClient httpClient;
    private final Gson gson;
    private final java.util.logging.Logger logger;
    
    public GeminiApiClient(ConfigManager configManager) {
        this.configManager = configManager;
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(configManager.getTimeout()))
                .build();
        this.gson = new Gson();
        this.logger = java.util.logging.Logger.getLogger("GeminiApiClient");
    }
    
    public String generateResponse(String userMessage, String playerName) throws IOException, InterruptedException {
        return generateResponse(userMessage, playerName, null, null);
    }
    
    public String generateResponse(String userMessage, String playerName, String playerContext, String chatHistory) throws IOException, InterruptedException {
        String apiKey = configManager.getApiKey();
        String apiUrl = configManager.getApiUrl();
        
        logger.info("Starting response generation for player: " + playerName);
        logger.info("User message: " + userMessage);
        logger.info("API URL: " + apiUrl);
        
        if (apiKey.equals("YOUR_GEMINI_API_KEY_HERE")) {
            logger.severe("ERROR: API key not configured!");
            return "Error: Gemini API key not configured. Please contact an administrator.";
        }
        
        logger.info("API key configured (length: " + apiKey.length() + ")");
        
        // Build the request payload
        JsonObject requestBody = buildRequestBody(userMessage, playerName, playerContext, chatHistory);
        logger.info("Request payload: " + requestBody.toString());
        
        // Create HTTP request
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(apiUrl))
                .header("Content-Type", "application/json")
                .header("X-goog-api-key", apiKey)
                .POST(HttpRequest.BodyPublishers.ofString(requestBody.toString()))
                .timeout(Duration.ofSeconds(configManager.getTimeout()))
                .build();
        
        logger.info("Sending HTTP request to Gemini API...");
        
        try {
            // Send request
            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            
            logger.info("Received response with status code: " + response.statusCode());
            logger.info("Response body: " + response.body());
            
            if (response.statusCode() == 200) {
                String parsedResponse = parseResponse(response.body());
                logger.info("Parsed response: " + parsedResponse);
                return parsedResponse;
            } else {
                String errorMsg = "API request failed with status code: " + response.statusCode() + 
                                ", body: " + response.body();
                logger.severe("ERROR: " + errorMsg);
                throw new IOException(errorMsg);
            }
        } catch (Exception e) {
            String errorMsg = "Failed to communicate with Gemini API: " + e.getMessage();
            logger.severe("EXCEPTION: " + errorMsg);
            e.printStackTrace();
            throw new IOException(errorMsg, e);
        }
    }
    
    private JsonObject buildRequestBody(String userMessage, String playerName) {
        return buildRequestBody(userMessage, playerName, null, null);
    }
    
    private JsonObject buildRequestBody(String userMessage, String playerName, String playerContext, String chatHistory) {
        JsonObject requestBody = new JsonObject();
        JsonArray contents = new JsonArray();
        JsonObject content = new JsonObject();
        JsonArray parts = new JsonArray();
        JsonObject part = new JsonObject();
        
        // Build the enhanced prompt
        StringBuilder promptBuilder = new StringBuilder();
        
        String systemPrompt = configManager.getSystemPrompt();
        if (!systemPrompt.isEmpty()) {
            promptBuilder.append(systemPrompt);
            if (configManager.shouldIncludePlayerName()) {
                promptBuilder.append(" The player's name is ").append(playerName).append(".");
            }
            promptBuilder.append("\n\n");
        }
        
        // Add player context if provided
        if (playerContext != null && !playerContext.trim().isEmpty()) {
            promptBuilder.append("Player context:\n").append(playerContext).append("\n\n");
        }
        
        // Add chat history if provided
        if (chatHistory != null && !chatHistory.trim().isEmpty()) {
            promptBuilder.append(chatHistory).append("\n\n");
        }
        
        promptBuilder.append("Player message: ").append(userMessage);
        
        part.addProperty("text", promptBuilder.toString());
        parts.add(part);
        content.add("parts", parts);
        contents.add(content);
        requestBody.add("contents", contents);
        
        return requestBody;
    }
    
    private String parseResponse(String responseBody) {
        logger.info("Parsing response body...");
        try {
            JsonObject jsonResponse = gson.fromJson(responseBody, JsonObject.class);
            logger.info("JSON parsed successfully");
            
            if (jsonResponse.has("candidates") && jsonResponse.getAsJsonArray("candidates").size() > 0) {
                logger.info("Found candidates in response");
                JsonObject candidate = jsonResponse.getAsJsonArray("candidates").get(0).getAsJsonObject();
                
                if (candidate.has("content")) {
                    logger.info("Found content in candidate");
                    JsonObject content = candidate.getAsJsonObject("content");
                    if (content.has("parts") && content.getAsJsonArray("parts").size() > 0) {
                        logger.info("Found parts in content");
                        JsonObject part = content.getAsJsonArray("parts").get(0).getAsJsonObject();
                        if (part.has("text")) {
                            String text = part.get("text").getAsString().trim();
                            logger.info("Extracted text: " + text);
                            
                            // Limit response length
                            int maxLength = configManager.getMaxResponseLength();
                            if (text.length() > maxLength) {
                                text = text.substring(0, maxLength - 3) + "...";
                                logger.info("Text truncated to max length: " + maxLength);
                            }
                            
                            return text;
                        } else {
                            logger.warning("No 'text' field in part");
                        }
                    } else {
                        logger.warning("No 'parts' in content or parts array is empty");
                    }
                } else {
                    logger.warning("No 'content' in candidate");
                }
            } else {
                logger.warning("No candidates found or candidates array is empty");
            }
            
            // Check for error in response
            if (jsonResponse.has("error")) {
                JsonObject error = jsonResponse.getAsJsonObject("error");
                String errorMessage = error.has("message") ? error.get("message").getAsString() : "Unknown error";
                logger.severe("API returned error: " + errorMessage);
                return "Error: " + errorMessage;
            }
            
            logger.warning("Could not extract response text from JSON");
            return "Sorry, I couldn't generate a response.";
            
        } catch (Exception e) {
            logger.severe("Exception while parsing response: " + e.getMessage());
            e.printStackTrace();
            return "Error parsing response: " + e.getMessage();
        }
    }
}