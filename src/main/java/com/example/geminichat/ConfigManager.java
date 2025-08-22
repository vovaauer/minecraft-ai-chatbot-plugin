package com.example.geminichat;

import org.bukkit.ChatColor;
import org.bukkit.configuration.file.FileConfiguration;

import java.util.List;

public class ConfigManager {
    
    private final GeminiChatPlugin plugin;
    private FileConfiguration config;
    
    public ConfigManager(GeminiChatPlugin plugin) {
        this.plugin = plugin;
        this.config = plugin.getConfig();
    }
    
    public void reloadConfig() {
        plugin.reloadConfig();
        this.config = plugin.getConfig();
    }
    
    // Gemini API Configuration
    public String getApiKey() {
        return config.getString("gemini.api-key", "YOUR_GEMINI_API_KEY_HERE");
    }
    
    public String getApiUrl() {
        return config.getString("gemini.api-url", 
            "https://generativelanguage.googleapis.com/v1beta/models/gemini-2.5-flash-lite:generateContent");
    }
    
    public int getTimeout() {
        return config.getInt("gemini.timeout", 30);
    }
    
    // Trigger Configuration
    public List<String> getTriggers() {
        return config.getStringList("triggers");
    }
    
    // Formatting Configuration
    public String getBotName() {
        return config.getString("formatting.bot-name", "ChatGPT");
    }
    
    public String getChatFormat() {
        return config.getString("formatting.chat-format", "&f<{bot_name}> {message}");
    }
    
    public int getMaxResponseLength() {
        return config.getInt("formatting.max-response-length", 500);
    }
    
    public String formatChatMessage(String message) {
        String format = getChatFormat();
        format = format.replace("{bot_name}", getBotName());
        format = format.replace("{message}", message);
        return ChatColor.translateAlternateColorCodes('&', format);
    }
    
    // Rate Limiting Configuration
    public boolean isRateLimitEnabled() {
        return config.getBoolean("rate-limit.enabled", true);
    }
    
    public int getCooldownSeconds() {
        return config.getInt("rate-limit.cooldown-seconds", 10);
    }
    
    public int getMaxRequestsPerHour() {
        return config.getInt("rate-limit.max-requests-per-hour", 20);
    }
    
    // System Configuration
    public String getSystemPrompt() {
        return config.getString("system.prompt", 
            "You are a helpful assistant in a Minecraft server. Keep responses brief and friendly. Avoid using markdown formatting.");
    }
    
    public boolean shouldIncludePlayerName() {
        return config.getBoolean("system.include-player-name", true);
    }
    
    // Chat history configuration
    public boolean isChatHistoryEnabled() {
        return config.getBoolean("chat-history.enabled", true);
    }
    
    public int getMaxHistorySize() {
        return config.getInt("chat-history.max-history-size", 1000);
    }
    
    public int getChatHistoryContextSize() {
        return config.getInt("chat-history.context-size", 20);
    }
    
    public boolean includeChatHistoryInResponses() {
        return config.getBoolean("chat-history.include-in-responses", true);
    }
    
    // Death insults configuration
    public boolean isDeathInsultsEnabled() {
        return config.getBoolean("death-insults.enabled", true);
    }
    
    public int getDeathInsultCooldownSeconds() {
        return config.getInt("death-insults.cooldown-seconds", 30);
    }
    
    // Player context configuration
    public boolean isPlayerContextEnabled() {
        return config.getBoolean("player-context.enabled", true);
    }
    
    public boolean isSmartContextEnabled() {
        return config.getBoolean("player-context.smart-context", true);
    }
    
    public boolean includeCoordinates() {
        return config.getBoolean("player-context.include-coordinates", true);
    }
    
    public boolean includeInventory() {
        return config.getBoolean("player-context.include-inventory", true);
    }
    
    public boolean includeEnvironment() {
        return config.getBoolean("player-context.include-environment", true);
    }
    
    public boolean includeStats() {
        return config.getBoolean("player-context.include-stats", true);
    }
}