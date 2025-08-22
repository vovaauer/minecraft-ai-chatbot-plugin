package com.example.geminichat;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ConcurrentLinkedQueue;

public class ChatHistoryManager {
    
    private final ConcurrentLinkedQueue<ChatMessage> chatHistory;
    private final int maxHistorySize;
    private final DateTimeFormatter timeFormatter;
    
    public ChatHistoryManager(int maxHistorySize) {
        this.chatHistory = new ConcurrentLinkedQueue<>();
        this.maxHistorySize = maxHistorySize;
        this.timeFormatter = DateTimeFormatter.ofPattern("HH:mm:ss");
    }
    
    public void addMessage(String playerName, String message) {
        ChatMessage chatMessage = new ChatMessage(
            playerName, 
            message, 
            LocalDateTime.now().format(timeFormatter)
        );
        
        chatHistory.offer(chatMessage);
        
        // Remove oldest messages if we exceed the limit
        while (chatHistory.size() > maxHistorySize) {
            chatHistory.poll();
        }
    }
    
    public void addSystemMessage(String message) {
        addMessage("Server", message);
    }
    
    public void addDeathMessage(String playerName, String deathMessage) {
        addMessage("Death", playerName + " " + deathMessage);
    }
    
    public String getRecentHistory(int messageCount) {
        List<ChatMessage> recentMessages = new ArrayList<>();
        
        // Get the last N messages
        ChatMessage[] historyArray = chatHistory.toArray(new ChatMessage[0]);
        int startIndex = Math.max(0, historyArray.length - messageCount);
        
        for (int i = startIndex; i < historyArray.length; i++) {
            recentMessages.add(historyArray[i]);
        }
        
        if (recentMessages.isEmpty()) {
            return "No recent chat history available.";
        }
        
        StringBuilder historyBuilder = new StringBuilder();
        historyBuilder.append("Recent chat history:\n");
        
        for (ChatMessage msg : recentMessages) {
            historyBuilder.append("[").append(msg.timestamp).append("] ");
            historyBuilder.append("<").append(msg.playerName).append("> ");
            historyBuilder.append(msg.message).append("\n");
        }
        
        return historyBuilder.toString();
    }
    
    public String getAllHistory() {
        return getRecentHistory(chatHistory.size());
    }
    
    public int getHistorySize() {
        return chatHistory.size();
    }
    
    public void clearHistory() {
        chatHistory.clear();
    }
    
    private static class ChatMessage {
        final String playerName;
        final String message;
        final String timestamp;
        
        ChatMessage(String playerName, String message, String timestamp) {
            this.playerName = playerName;
            this.message = message;
            this.timestamp = timestamp;
        }
    }
}