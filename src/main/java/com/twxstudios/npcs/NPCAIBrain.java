package com.twxstudios.npcs;

import org.bukkit.*;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import java.io.OutputStream;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.util.*;

public class NPCAIBrain {
    private final ForbloodSentientNPCs plugin;
    public NPCAIBrain(ForbloodSentientNPCs plugin) { this.plugin = plugin; }

    public void chatWithNPC(Player player, String npcId, String playerMessage) {
        String apiKey = plugin.getConfig().getString("ai.api-key", "");
        String apiUrl = plugin.getConfig().getString("ai.provider-url", "https://openrouter.ai");
        String model = plugin.getConfig().getString("ai.model", "mistralai/mistral-7b-instruct:free");

        if (apiKey.isEmpty() || apiKey.equals("PUT_YOUR_FREE_API_KEY_HERE")) {
            player.sendMessage("§c[SentientNPCs] Set your API key in config.yml first!");
            return;
        }

        MemoryManager mem = plugin.getMemoryManager();
        mem.addMessage(player.getUniqueId(), npcId, "Player (" + player.getName() + "): " + playerMessage);

        int affinity = mem.getAffinity(player.getUniqueId(), npcId);
        String relation = mem.getRelationshipLabel(affinity);
        String displayName = ChatColor.stripColor(plugin.getNpcManager().getDisplayName(npcId));
        String personality = plugin.getNpcManager().getPersonality(npcId);

        String systemPrompt = "You are a living Minecraft RPG NPC named " + displayName + ". Personality: " + personality + ". " +
                "Your relationship with " + player.getName() + " is: " + relation + " (Affinity: " + affinity + "/100). " +
                "Reply in character in 1-2 short sentences using the player's language. " +
                "TAGS YOU CAN APPEND AT THE VERY END:\n" +
                "1) If player asks for a quest/task: [QUEST:KILL:ZOMBIE:6] or [QUEST:MINE:IRON_ORE:12]\n" +
                "2) If player proposes a fair item trade/barter: [TRADE:GIVE_MATERIAL:AMOUNT:RECEIVE_MATERIAL:AMOUNT] (e.g. [TRADE:IRON_INGOT:10:DIAMOND:1])\n" +
                "3) If player is rude or very kind: [MOOD:+5] or [MOOD:-10]";

        String fullPrompt = systemPrompt + "\nHistory:\n" + String.join("\n", mem.getHistory(player.getUniqueId(), npcId));

        Bukkit.getScheduler().runTaskAsynchronously(plugin, () -> {
            try {
                HttpURLConnection conn = (HttpURLConnection) new URL(apiUrl).openConnection();
                conn.setRequestMethod("POST");
                conn.setRequestProperty("Authorization", "Bearer " + apiKey);
                conn.setRequestProperty("Content-Type", "application/json");
                conn.setDoOutput(true);

                String safe = fullPrompt.replace("\"", "'").replace("\n", " ");
                String json = "{\"model\":\"" + model + "\",\"messages\":[{\"role\":\"user\",\"content\":\"" + safe + "\"}]}";
                try (OutputStream os = conn.getOutputStream()) { os.write(json.getBytes(StandardCharsets.UTF_8)); }

                Scanner s = new Scanner(conn.getInputStream(), StandardCharsets.UTF_8).useDelimiter("\\A");
                String reply = extractContent(s.hasNext() ? s.next() : "");
                s.close();

                mem.addMessage(player.getUniqueId(), npcId, displayName + ": " + reply);
                Bukkit.getScheduler().runTask(plugin, () -> processActions(player, npcId, reply));
            } catch (Exception e) {
                Bukkit.getScheduler().runTask(plugin, () -> player.sendMessage("§c[NPC Error] " + e.getMessage()));
            }
        });
    }

    private void processActions(Player player, String npcId, String reply) {
        String clean = reply;
        String coloredName = plugin.getNpcManager().getDisplayName(npcId);

        // 1. Parse [MOOD:delta]
        if (clean.contains("[MOOD:")) {
            int s = clean.indexOf("[MOOD:"), e = clean.indexOf("]", s);
            if (e != -1) {
                try {
                    int delta = Integer.parseInt(clean.substring(s + 6, e).replace("+", "").trim());
                    plugin.getMemoryManager().modifyAffinity(player.getUniqueId(), npcId, delta);
                } catch (Exception ignored) {}
                clean = (clean.substring(0, s) + clean.substring(e + 1)).trim();
            }
        }

        // 2. Parse [QUEST:TYPE:TARGET:AMOUNT]
        if (clean.contains("[QUEST:")) {
            int s = clean.indexOf("[QUEST:"), e = clean.indexOf("]", s);
            if (e != -1) {
                String[] parts = clean.substring(s + 7, e).split(":");
                if (parts.length == 3) {
                    try {
                        plugin.getQuestManager().assignQuest(player, npcId, coloredName, parts[0].trim(), parts[1].trim(), Integer.parseInt(parts[2].trim()));
                    } catch (Exception ignored) {}
                }
                clean = (clean.substring(0, s) + clean.substring(e + 1)).trim();
            }
        }

        // 3. Parse [TRADE:GIVE:AMT:GET:AMT]
        if (clean.contains("[TRADE:") && plugin.getConfig().getBoolean("settings.allow-ai-bartering", true)) {
            int s = clean.indexOf("[TRADE:"), e = clean.indexOf("]", s);
            if (e != -1) {
                String[] p = clean.substring(s + 7, e).split(":");
                if (p.length == 4) {
                    try {
                        Material giveMat = Material.valueOf(p[0].trim().toUpperCase());
                        int giveAmt = Integer.parseInt(p[1].trim());
                        Material getMat = Material.valueOf(p[2].trim().toUpperCase());
                        int getAmt = Integer.parseInt(p[3].trim());

                        if (player.getInventory().containsAtLeast(new ItemStack(giveMat), giveAmt)) {
                            player.getInventory().removeItem(new ItemStack(giveMat, giveAmt));
                            player.getInventory().addItem(new ItemStack(getMat, getAmt));
                            player.playSound(player.getLocation(), Sound.ENTITY_VILLAGER_TRADE, 1f, 1f);
                            player.sendMessage("§a§l⇄ AI BARTER COMPLETED! §7Traded §e" + giveAmt + "x " + giveMat.name() + " §7for §b" + getAmt + "x " + getMat.name());
                        } else {
                            player.sendMessage("§c[Trade Failed] You don't have " + giveAmt + "x " + giveMat.name() + " in your inventory!");
                        }
                    } catch (Exception ignored) {}
                }
                clean = (clean.substring(0, s) + clean.substring(e + 1)).trim();
            }
        }

        player.sendMessage("§8[" + coloredName + "§8] §f" + clean);
    }

    private String extractContent(String json) {
        int idx = json.indexOf("\"content\":\"");
        if (idx == -1) return "Hmm... interesting.";
        int start = idx + 11, end = json.indexOf("\"", start);
        return (end == -1 ? json.substring(start) : json.substring(start, end)).replace("\\n", " ");
    }
}
