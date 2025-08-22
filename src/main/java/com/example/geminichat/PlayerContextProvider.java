package com.example.geminichat;

import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Biome;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;

import java.util.ArrayList;
import java.util.List;

public class PlayerContextProvider {
    
    public static String getPlayerContext(Player player) {
        StringBuilder context = new StringBuilder();
        
        // Basic player info
        context.append("Player: ").append(player.getName()).append("\n");
        context.append("Health: ").append(Math.round(player.getHealth())).append("/20\n");
        context.append("Food Level: ").append(player.getFoodLevel()).append("/20\n");
        context.append("Experience Level: ").append(player.getLevel()).append("\n");
        
        // Location info
        Location loc = player.getLocation();
        context.append("Location: X=").append(Math.round(loc.getX()))
               .append(", Y=").append(Math.round(loc.getY()))
               .append(", Z=").append(Math.round(loc.getZ())).append("\n");
        
        // World and biome
        World world = player.getWorld();
        context.append("World: ").append(world.getName()).append("\n");
        
        try {
            Biome biome = world.getBiome(loc);
            context.append("Biome: ").append(formatBiomeName(biome.name())).append("\n");
        } catch (Exception e) {
            context.append("Biome: Unknown\n");
        }
        
        // Time of day
        long time = world.getTime();
        String timeOfDay = getTimeOfDay(time);
        context.append("Time: ").append(timeOfDay).append("\n");
        
        // Weather
        if (world.hasStorm()) {
            context.append("Weather: Stormy\n");
        } else if (world.isThundering()) {
            context.append("Weather: Thundering\n");
        } else {
            context.append("Weather: Clear\n");
        }
        
        // Game mode
        context.append("Game Mode: ").append(player.getGameMode().name().toLowerCase()).append("\n");
        
        // Inventory summary
        context.append("Inventory: ").append(getInventorySummary(player)).append("\n");
        
        // Held item
        ItemStack heldItem = player.getInventory().getItemInMainHand();
        if (heldItem != null && heldItem.getType() != Material.AIR) {
            context.append("Holding: ").append(formatItemName(heldItem.getType().name()));
            if (heldItem.getAmount() > 1) {
                context.append(" (x").append(heldItem.getAmount()).append(")");
            }
            context.append("\n");
        }
        
        // Armor
        String armorSummary = getArmorSummary(player);
        if (!armorSummary.isEmpty()) {
            context.append("Armor: ").append(armorSummary).append("\n");
        }
        
        return context.toString();
    }
    
    private static String getInventorySummary(Player player) {
        PlayerInventory inv = player.getInventory();
        List<String> items = new ArrayList<>();
        
        // Count items by type
        for (ItemStack item : inv.getContents()) {
            if (item != null && item.getType() != Material.AIR) {
                String itemName = formatItemName(item.getType().name());
                int amount = item.getAmount();
                
                // Only mention significant items or stacks
                if (amount >= 8 || isImportantItem(item.getType())) {
                    if (amount > 1) {
                        items.add(itemName + " (x" + amount + ")");
                    } else {
                        items.add(itemName);
                    }
                }
            }
        }
        
        if (items.isEmpty()) {
            return "mostly empty";
        }
        
        // Limit to most important items
        if (items.size() > 8) {
            items = items.subList(0, 8);
            return String.join(", ", items) + ", and more...";
        }
        
        return String.join(", ", items);
    }
    
    private static String getArmorSummary(Player player) {
        PlayerInventory inv = player.getInventory();
        List<String> armor = new ArrayList<>();
        
        if (inv.getHelmet() != null && inv.getHelmet().getType() != Material.AIR) {
            armor.add(formatItemName(inv.getHelmet().getType().name()));
        }
        if (inv.getChestplate() != null && inv.getChestplate().getType() != Material.AIR) {
            armor.add(formatItemName(inv.getChestplate().getType().name()));
        }
        if (inv.getLeggings() != null && inv.getLeggings().getType() != Material.AIR) {
            armor.add(formatItemName(inv.getLeggings().getType().name()));
        }
        if (inv.getBoots() != null && inv.getBoots().getType() != Material.AIR) {
            armor.add(formatItemName(inv.getBoots().getType().name()));
        }
        
        return String.join(", ", armor);
    }
    
    private static boolean isImportantItem(Material material) {
        String name = material.name().toLowerCase();
        return name.contains("diamond") || name.contains("netherite") || name.contains("emerald") ||
               name.contains("gold") || name.contains("iron") || name.contains("sword") ||
               name.contains("pickaxe") || name.contains("axe") || name.contains("shovel") ||
               name.contains("bow") || name.contains("crossbow") || name.contains("trident") ||
               name.contains("elytra") || name.contains("totem") || name.contains("enchanted") ||
               name.equals("ender_pearl") || name.equals("ender_eye") || name.equals("blaze_rod") ||
               name.equals("nether_star") || name.equals("dragon_egg");
    }
    
    private static String formatItemName(String materialName) {
        String[] words = materialName.toLowerCase().replace("_", " ").split(" ");
        StringBuilder result = new StringBuilder();
        for (String word : words) {
            if (word.length() > 0) {
                result.append(Character.toUpperCase(word.charAt(0)))
                      .append(word.substring(1))
                      .append(" ");
            }
        }
        return result.toString().trim();
    }
    
    private static String formatBiomeName(String biomeName) {
        String[] words = biomeName.toLowerCase().replace("_", " ").split(" ");
        StringBuilder result = new StringBuilder();
        for (String word : words) {
            if (word.length() > 0) {
                result.append(Character.toUpperCase(word.charAt(0)))
                      .append(word.substring(1))
                      .append(" ");
            }
        }
        return result.toString().trim();
    }
    
    private static String getTimeOfDay(long time) {
        time = time % 24000; // Minecraft day cycle is 24000 ticks
        
        if (time >= 0 && time < 6000) {
            return "Morning";
        } else if (time >= 6000 && time < 12000) {
            return "Day";
        } else if (time >= 12000 && time < 18000) {
            return "Evening";
        } else {
            return "Night";
        }
    }
    
    // Individual context methods for smart context provider
    public static String getCoordinates(Player player) {
        return String.format("X=%.0f, Y=%.0f, Z=%.0f", 
            player.getLocation().getX(), 
            player.getLocation().getY(), 
            player.getLocation().getZ());
    }
    
    public static String getBiome(Player player) {
        return formatBiomeName(player.getLocation().getBlock().getBiome().name());
    }
    
    public static String getWorld(Player player) {
        return player.getWorld().getName();
    }
    
    public static String getTimeOfDay(Player player) {
        return getTimeOfDay(player.getWorld().getTime());
    }
    
    public static String getHealthAndFood(Player player) {
        return String.format("Health: %.0f/20, Food: %d/20", 
            player.getHealth(), player.getFoodLevel());
    }
    
    public static String getExperienceLevel(Player player) {
        return String.valueOf(player.getLevel());
    }
    
    public static String getRelevantInventory(Player player) {
        StringBuilder items = new StringBuilder();
        
        // Check main hand
        if (player.getInventory().getItemInMainHand().getType() != org.bukkit.Material.AIR) {
            String itemName = formatItemName(player.getInventory().getItemInMainHand().getType().name());
            items.append(itemName);
        }
        
        // Check for building materials
        for (org.bukkit.inventory.ItemStack item : player.getInventory().getContents()) {
            if (item != null && item.getType() != org.bukkit.Material.AIR) {
                String name = item.getType().name().toLowerCase();
                if (isBuildingMaterial(name) && item.getAmount() >= 8) {
                    if (items.length() > 0) items.append(", ");
                    items.append(formatItemName(name)).append(" (").append(item.getAmount()).append(")");
                }
            }
        }
        
        return items.toString();
    }
    
    public static String getCombatItems(Player player) {
        StringBuilder items = new StringBuilder();
        
        // Check armor
        if (player.getInventory().getHelmet() != null) {
            items.append(formatItemName(player.getInventory().getHelmet().getType().name()));
        }
        
        // Check weapons
        for (org.bukkit.inventory.ItemStack item : player.getInventory().getContents()) {
            if (item != null && item.getType() != org.bukkit.Material.AIR) {
                String name = item.getType().name().toLowerCase();
                if (isWeapon(name) || isArmor(name)) {
                    if (items.length() > 0) items.append(", ");
                    items.append(formatItemName(name));
                }
            }
        }
        
        return items.toString();
    }
    
    private static boolean isBuildingMaterial(String name) {
        return name.contains("wood") || name.contains("stone") || name.contains("brick") ||
               name.contains("plank") || name.contains("log") || name.contains("cobblestone") ||
               name.contains("dirt") || name.contains("sand") || name.contains("gravel") ||
               name.contains("glass") || name.contains("wool");
    }
    
    private static boolean isWeapon(String name) {
        return name.contains("sword") || name.contains("bow") || name.contains("crossbow") ||
               name.contains("trident") || name.contains("axe") && !name.contains("pickaxe");
    }
    
    private static boolean isArmor(String name) {
        return name.contains("helmet") || name.contains("chestplate") || 
               name.contains("leggings") || name.contains("boots") || name.contains("shield");
    }
}