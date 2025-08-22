package com.example.geminichat;

import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.plugin.java.JavaPlugin;

public class GeminiChatPlugin extends JavaPlugin {
    
    private ConfigManager configManager;
    private GeminiApiClient geminiClient;
    private ChatListener chatListener;
    private ChatHistoryManager chatHistory;
    private DeathListener deathListener;
    
    @Override
    public void onEnable() {
        getLogger().info("Starting GeminiChatPlugin initialization...");
        
        // Initialize configuration
        saveDefaultConfig();
        configManager = new ConfigManager(this);
        getLogger().info("Configuration manager initialized");
        
        // Initialize chat history manager
        chatHistory = new ChatHistoryManager(configManager.getMaxHistorySize());
        getLogger().info("Chat history manager initialized");
        
        // Initialize Gemini API client
        geminiClient = new GeminiApiClient(configManager);
        getLogger().info("Gemini API client initialized");
        
        // Register chat listener
        chatListener = new ChatListener(this, configManager, geminiClient, chatHistory);
        getServer().getPluginManager().registerEvents(chatListener, this);
        getLogger().info("Chat listener registered");
        
        // Register death listener
        deathListener = new DeathListener(this, configManager, geminiClient, chatHistory);
        getServer().getPluginManager().registerEvents(deathListener, this);
        getLogger().info("Death listener registered");
        
        // Log configuration details
        getLogger().info("Configured triggers: " + configManager.getTriggers());
        getLogger().info("Rate limiting enabled: " + configManager.isRateLimitEnabled());
        getLogger().info("Cooldown seconds: " + configManager.getCooldownSeconds());
        getLogger().info("Max requests per hour: " + configManager.getMaxRequestsPerHour());
        getLogger().info("Bot name: " + configManager.getBotName());
        getLogger().info("Chat format: " + configManager.getChatFormat());
        
        getLogger().info("GeminiChatPlugin has been enabled!");
        
        // Validate API key
        if (configManager.getApiKey().equals("YOUR_GEMINI_API_KEY_HERE")) {
            getLogger().warning("=== IMPORTANT ===");
            getLogger().warning("Please set your Gemini API key in the config.yml file!");
            getLogger().warning("The plugin will not work until you configure a valid API key.");
            getLogger().warning("=================");
        } else {
            getLogger().info("API key configured (length: " + configManager.getApiKey().length() + " characters)");
        }
    }
    
    @Override
    public void onDisable() {
        getLogger().info("GeminiChatPlugin has been disabled!");
    }
    
    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (command.getName().equalsIgnoreCase("geminichat")) {
            if (!sender.hasPermission("geminichat.admin")) {
                sender.sendMessage("§cYou don't have permission to use this command!");
                return true;
            }
            
            if (args.length == 1 && args[0].equalsIgnoreCase("reload")) {
                reloadConfig();
                configManager.reloadConfig();
                sender.sendMessage("§aGeminiChatPlugin configuration reloaded!");
                return true;
            }
            
            sender.sendMessage("§cUsage: /geminichat reload");
            return true;
        }
        
        return false;
    }
    
    public ConfigManager getConfigManager() {
        return configManager;
    }
    
    public GeminiApiClient getGeminiClient() {
        return geminiClient;
    }
}