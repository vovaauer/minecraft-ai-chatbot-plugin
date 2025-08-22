package com.example.geminichat;

import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;

/**
 * Smart context provider that only includes relevant information based on the user's message
 */
public class SmartContextProvider {
    
    /**
     * Analyzes the user message and provides only relevant context
     */
    public static String getRelevantContext(Player player, String userMessage, ConfigManager config) {
        if (!config.isPlayerContextEnabled()) {
            return null;
        }
        
        String message = userMessage.toLowerCase();
        List<String> contextParts = new ArrayList<>();
        
        // Location-related keywords
        if (containsLocationKeywords(message)) {
            if (config.includeCoordinates()) {
                String coords = PlayerContextProvider.getCoordinates(player);
                if (coords != null) {
                    contextParts.add("Location: " + coords);
                }
            }
            
            if (config.includeEnvironment()) {
                String biome = PlayerContextProvider.getBiome(player);
                if (biome != null) {
                    contextParts.add("Biome: " + biome);
                }
                
                String world = PlayerContextProvider.getWorld(player);
                if (world != null && !world.equals("world")) {
                    contextParts.add("World: " + world);
                }
            }
        }
        
        // Time-related keywords
        if (containsTimeKeywords(message) && config.includeEnvironment()) {
            String timeOfDay = PlayerContextProvider.getTimeOfDay(player);
            if (timeOfDay != null) {
                contextParts.add("Time: " + timeOfDay);
            }
        }
        
        // Health/survival keywords
        if (containsHealthKeywords(message) && config.includeStats()) {
            String health = PlayerContextProvider.getHealthAndFood(player);
            if (health != null) {
                contextParts.add(health);
            }
        }
        
        // Building/crafting keywords
        if (containsBuildingKeywords(message) && config.includeInventory()) {
            String inventory = PlayerContextProvider.getRelevantInventory(player);
            if (inventory != null && !inventory.trim().isEmpty()) {
                contextParts.add("Available items: " + inventory);
            }
        }
        
        // Combat/danger keywords
        if (containsCombatKeywords(message)) {
            if (config.includeStats()) {
                String health = PlayerContextProvider.getHealthAndFood(player);
                if (health != null) {
                    contextParts.add(health);
                }
            }
            
            if (config.includeInventory()) {
                String weapons = PlayerContextProvider.getCombatItems(player);
                if (weapons != null && !weapons.trim().isEmpty()) {
                    contextParts.add("Combat gear: " + weapons);
                }
            }
        }
        
        // General help - include basic context
        if (containsHelpKeywords(message)) {
            if (config.includeStats()) {
                String level = PlayerContextProvider.getExperienceLevel(player);
                if (level != null) {
                    contextParts.add("Level: " + level);
                }
            }
        }
        
        return contextParts.isEmpty() ? null : String.join(", ", contextParts);
    }
    
    private static boolean containsLocationKeywords(String message) {
        return message.contains("where") || message.contains("lost") || message.contains("find") ||
               message.contains("go") || message.contains("direction") || message.contains("coordinates") ||
               message.contains("location") || message.contains("biome") || message.contains("spawn");
    }
    
    private static boolean containsTimeKeywords(String message) {
        return message.contains("time") || message.contains("day") || message.contains("night") ||
               message.contains("morning") || message.contains("evening") || message.contains("dark") ||
               message.contains("sleep") || message.contains("bed");
    }
    
    private static boolean containsHealthKeywords(String message) {
        return message.contains("health") || message.contains("hungry") || message.contains("food") ||
               message.contains("eat") || message.contains("heal") || message.contains("dying") ||
               message.contains("damage") || message.contains("hurt");
    }
    
    private static boolean containsBuildingKeywords(String message) {
        return message.contains("build") || message.contains("craft") || message.contains("make") ||
               message.contains("create") || message.contains("recipe") || message.contains("materials") ||
               message.contains("blocks") || message.contains("items") || message.contains("tools") ||
               message.contains("house") || message.contains("structure");
    }
    
    private static boolean containsCombatKeywords(String message) {
        return message.contains("fight") || message.contains("kill") || message.contains("attack") ||
               message.contains("defend") || message.contains("monster") || message.contains("mob") ||
               message.contains("zombie") || message.contains("skeleton") || message.contains("creeper") ||
               message.contains("spider") || message.contains("enderman") || message.contains("pvp") ||
               message.contains("sword") || message.contains("bow") || message.contains("armor");
    }
    
    private static boolean containsHelpKeywords(String message) {
        return message.contains("help") || message.contains("what") || message.contains("how") ||
               message.contains("should") || message.contains("do") || message.contains("next") ||
               message.contains("advice") || message.contains("suggest");
    }
}