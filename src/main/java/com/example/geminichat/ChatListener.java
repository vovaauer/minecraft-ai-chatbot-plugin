package com.example.geminichat;

import io.papermc.paper.event.player.AsyncChatEvent;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

public class ChatListener implements Listener {
    
    private final GeminiChatPlugin plugin;
    private final ConfigManager configManager;
    private final GeminiApiClient geminiClient;
    private final ChatHistoryManager chatHistory;
    private final Map<UUID, Long> lastRequestTime = new HashMap<>();
    private final Map<UUID, Integer> hourlyRequestCount = new HashMap<>();
    private final Map<UUID, Long> hourlyResetTime = new HashMap<>();
    
    public ChatListener(GeminiChatPlugin plugin, ConfigManager configManager, 
                       GeminiApiClient geminiClient, ChatHistoryManager chatHistory) {
        this.plugin = plugin;
        this.configManager = configManager;
        this.geminiClient = geminiClient;
        this.chatHistory = chatHistory;
    }
    
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onAsyncChat(AsyncChatEvent event) {
        Player player = event.getPlayer();
        String message = PlainTextComponentSerializer.plainText().serialize(event.message());
        
        plugin.getLogger().info("Processing chat message from " + player.getName() + ": " + message);
        
        // Add message to chat history if enabled
        if (configManager.isChatHistoryEnabled()) {
            chatHistory.addMessage(player.getName(), message);
        }
        
        // Check if message contains any trigger
        String trigger = null;
        for (String configTrigger : configManager.getTriggers()) {
            if (message.contains(configTrigger)) {
                trigger = configTrigger;
                plugin.getLogger().info("Found trigger '" + trigger + "' in message from " + player.getName());
                break;
            }
        }
        
        if (trigger == null) {
            plugin.getLogger().fine("No trigger found in message from " + player.getName());
            return;
        }
        
        // No permission check - available to all players
        
        plugin.getLogger().info("Player " + player.getName() + " has permission to use AI chat");
        
        // Check rate limiting
        if (!checkRateLimit(player)) {
            plugin.getLogger().info("Rate limit check failed for player " + player.getName());
            return;
        }
        
        plugin.getLogger().info("Rate limit check passed for player " + player.getName());
        
        // Extract the actual question (remove the trigger)
        String question = message.replace(trigger, "").trim();
        if (question.isEmpty()) {
            plugin.getLogger().info("Empty question from player " + player.getName() + " after removing trigger");
            player.sendMessage("§cPlease provide a question after " + trigger);
            return;
        }
        
        plugin.getLogger().info("Processing AI request from " + player.getName() + " with question: " + question);
        
        // Process the request asynchronously
        CompletableFuture.supplyAsync(() -> {
            try {
                plugin.getLogger().info("Starting AI response generation for player " + player.getName());
                
                // Gather smart context (only relevant information)
                String playerContext = null;
                String recentHistory = null;
                
                if (configManager.isPlayerContextEnabled()) {
                    if (configManager.isSmartContextEnabled()) {
                        // Smart context - only include relevant information
                        playerContext = SmartContextProvider.getRelevantContext(player, question, configManager);
                        if (playerContext != null) {
                            plugin.getLogger().info("Relevant context gathered for " + player.getName() + ": " + playerContext);
                        } else {
                            plugin.getLogger().info("No relevant context needed for " + player.getName());
                        }
                    } else {
                        // Full context - include everything (old behavior)
                        playerContext = PlayerContextProvider.getPlayerContext(player);
                        plugin.getLogger().info("Full context gathered for " + player.getName());
                    }
                }
                
                if (configManager.isChatHistoryEnabled() && configManager.includeChatHistoryInResponses()) {
                    recentHistory = chatHistory.getRecentHistory(configManager.getChatHistoryContextSize());
                    plugin.getLogger().info("Chat history context gathered (" + configManager.getChatHistoryContextSize() + " messages)");
                }
                
                String response = geminiClient.generateResponse(question, player.getName(), playerContext, recentHistory);
                plugin.getLogger().info("AI response generated successfully for player " + player.getName() + ": " + response);
                return response;
            } catch (Exception e) {
                plugin.getLogger().severe("Error generating AI response for player " + player.getName() + ": " + e.getMessage());
                e.printStackTrace();
                return "Sorry, I'm having trouble processing your request right now. Error: " + e.getMessage();
            }
        }).thenAccept(response -> {
            plugin.getLogger().info("Scheduling response broadcast for player " + player.getName());
            
            try {
                // For Folia compatibility, we need to run this on the global region
                // Since broadcasting is a global operation, we can do it directly
                String formattedResponse = configManager.formatChatMessage(response);
                plugin.getLogger().info("Broadcasting formatted response: " + formattedResponse);
                
                // Broadcast the response to all players (without permission requirements)
                Component responseComponent = Component.text(formattedResponse);
                
                // Send to all online players individually to avoid permission issues
                for (Player onlinePlayer : plugin.getServer().getOnlinePlayers()) {
                    onlinePlayer.sendMessage(responseComponent);
                }
                
                plugin.getLogger().info("Response sent to " + plugin.getServer().getOnlinePlayers().size() + " players");
            } catch (Exception e) {
                plugin.getLogger().severe("Error broadcasting AI response: " + e.getMessage());
                e.printStackTrace();
            }
        }).exceptionally(throwable -> {
            plugin.getLogger().severe("Unexpected error in AI response processing: " + throwable.getMessage());
            throwable.printStackTrace();
            return null;
        });
    }
    
    private boolean checkRateLimit(Player player) {
        if (!configManager.isRateLimitEnabled()) {
            plugin.getLogger().info("Rate limiting is disabled, allowing request from " + player.getName());
            return true;
        }
        
        UUID playerId = player.getUniqueId();
        long currentTime = System.currentTimeMillis();
        
        plugin.getLogger().info("Checking rate limit for player " + player.getName() + " (UUID: " + playerId + ")");
        
        // Check cooldown
        Long lastRequest = lastRequestTime.get(playerId);
        if (lastRequest != null) {
            long timeSinceLastRequest = (currentTime - lastRequest) / 1000;
            plugin.getLogger().info("Time since last request for " + player.getName() + ": " + timeSinceLastRequest + " seconds");
            if (timeSinceLastRequest < configManager.getCooldownSeconds()) {
                long remainingCooldown = configManager.getCooldownSeconds() - timeSinceLastRequest;
                plugin.getLogger().info("Cooldown active for " + player.getName() + ", remaining: " + remainingCooldown + " seconds");
                player.sendMessage("§cPlease wait " + remainingCooldown + " seconds before making another request.");
                return false;
            }
        } else {
            plugin.getLogger().info("No previous request found for " + player.getName());
        }
        
        // Check hourly limit
        Long hourlyReset = hourlyResetTime.get(playerId);
        if (hourlyReset == null || currentTime - hourlyReset > 3600000) { // 1 hour
            plugin.getLogger().info("Resetting hourly counter for " + player.getName());
            hourlyRequestCount.put(playerId, 0);
            hourlyResetTime.put(playerId, currentTime);
        }
        
        int currentHourlyCount = hourlyRequestCount.getOrDefault(playerId, 0);
        plugin.getLogger().info("Current hourly request count for " + player.getName() + ": " + currentHourlyCount + "/" + configManager.getMaxRequestsPerHour());
        
        if (currentHourlyCount >= configManager.getMaxRequestsPerHour()) {
            plugin.getLogger().info("Hourly limit exceeded for " + player.getName());
            player.sendMessage("§cYou have reached the maximum number of requests per hour (" + 
                             configManager.getMaxRequestsPerHour() + ").");
            return false;
        }
        
        // Update counters
        lastRequestTime.put(playerId, currentTime);
        hourlyRequestCount.put(playerId, currentHourlyCount + 1);
        
        plugin.getLogger().info("Rate limit check passed for " + player.getName() + ", updated counters");
        return true;
    }
}