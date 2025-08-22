package com.example.geminichat;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.PlayerDeathEvent;

import java.util.concurrent.CompletableFuture;

public class DeathListener implements Listener {
    
    private final GeminiChatPlugin plugin;
    private final ConfigManager configManager;
    private final GeminiApiClient geminiClient;
    private final ChatHistoryManager chatHistory;
    
    public DeathListener(GeminiChatPlugin plugin, ConfigManager configManager, 
                        GeminiApiClient geminiClient, ChatHistoryManager chatHistory) {
        this.plugin = plugin;
        this.configManager = configManager;
        this.geminiClient = geminiClient;
        this.chatHistory = chatHistory;
    }
    
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onPlayerDeath(PlayerDeathEvent event) {
        if (!configManager.isDeathInsultsEnabled()) {
            return;
        }
        
        Player player = event.getEntity();
        String deathMessage = "";
        
        // Get the death message
        if (event.deathMessage() != null) {
            deathMessage = PlainTextComponentSerializer.plainText().serialize(event.deathMessage());
        }
        
        plugin.getLogger().info("Player " + player.getName() + " died: " + deathMessage);
        
        // Add death to chat history
        chatHistory.addDeathMessage(player.getName(), deathMessage);
        
        // Make variables effectively final for lambda
        final String finalDeathMessage = deathMessage;
        final String playerName = player.getName();
        
        // Generate insult asynchronously
        CompletableFuture.supplyAsync(() -> {
            try {
                plugin.getLogger().info("Generating death insult for player " + playerName);
                
                // Build context for the insult
                String playerContext = PlayerContextProvider.getPlayerContext(player);
                String recentHistory = chatHistory.getRecentHistory(configManager.getChatHistoryContextSize());
                
                String prompt = buildDeathInsultPrompt(playerName, finalDeathMessage, playerContext, recentHistory);
                
                return geminiClient.generateResponse(prompt, playerName);
            } catch (Exception e) {
                plugin.getLogger().severe("Error generating death insult for player " + playerName + ": " + e.getMessage());
                e.printStackTrace();
                return getRandomDeathInsult(playerName, finalDeathMessage);
            }
        }).thenAccept(insult -> {
            try {
                plugin.getLogger().info("Broadcasting death insult: " + insult);
                
                // Format and broadcast the insult (without permission requirements)
                String formattedInsult = configManager.formatChatMessage(insult);
                Component insultComponent = Component.text(formattedInsult);
                
                // Send to all online players individually to avoid permission issues
                for (Player onlinePlayer : plugin.getServer().getOnlinePlayers()) {
                    onlinePlayer.sendMessage(insultComponent);
                }
                
                plugin.getLogger().info("Death insult sent to " + plugin.getServer().getOnlinePlayers().size() + " players");
            } catch (Exception e) {
                plugin.getLogger().severe("Error broadcasting death insult: " + e.getMessage());
                e.printStackTrace();
            }
        }).exceptionally(throwable -> {
            plugin.getLogger().severe("Unexpected error in death insult processing: " + throwable.getMessage());
            throwable.printStackTrace();
            return null;
        });
    }
    
    private String buildDeathInsultPrompt(String playerName, String deathMessage, String playerContext, String chatHistory) {
        StringBuilder prompt = new StringBuilder();
        
        prompt.append("You are a sarcastic AI assistant in a Minecraft server. ");
        prompt.append("A player just died and you need to roast them with a witty, playful insult. ");
        prompt.append("Be funny but not mean-spirited. Keep it brief (1-2 sentences max). ");
        prompt.append("Use the context provided to make the insult more specific and clever.\n\n");
        
        prompt.append("Player who died: ").append(playerName).append("\n");
        prompt.append("Death message: ").append(deathMessage).append("\n\n");
        
        prompt.append("Player context at time of death:\n");
        prompt.append(playerContext).append("\n");
        
        if (!chatHistory.trim().isEmpty()) {
            prompt.append("Recent server chat context:\n");
            prompt.append(chatHistory).append("\n");
        }
        
        prompt.append("Generate a playful death roast:");
        
        return prompt.toString();
    }
    
    private String getRandomDeathInsult(String playerName, String deathMessage) {
        String[] fallbackInsults = {
            "Well, that was embarrassing " + playerName + "!",
            "Maybe try not dying next time, " + playerName + "?",
            "RIP " + playerName + ", you tried your best... sort of.",
            "Another one bites the dust! Better luck next time, " + playerName + ".",
            "That's one way to take a dirt nap, " + playerName + "!",
            "Ouch! That had to hurt, " + playerName + ". Maybe invest in some armor?",
            "Well " + playerName + ", at least you're consistent... at dying!",
            "Pro tip " + playerName + ": staying alive is generally considered good strategy."
        };
        
        return fallbackInsults[(int) (Math.random() * fallbackInsults.length)];
    }
}