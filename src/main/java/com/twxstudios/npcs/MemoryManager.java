package com.twxstudios.npcs;

import org.bukkit.configuration.file.*;
import java.io.*;
import java.util.*;

public class MemoryManager {
    private final ForbloodSentientNPCs plugin;
    private final File file;
    private FileConfiguration config;
    private final Map<String, List<String>> chatMemory = new HashMap<>();
    private final Map<String, Integer> affinityScores = new HashMap<>();

    public MemoryManager(ForbloodSentientNPCs plugin) {
        this.plugin = plugin;
        this.file = new File(plugin.getDataFolder(), "memory.yml");
        loadAll();
    }

    public List<String> getHistory(UUID playerUuid, String npcId) {
        return chatMemory.computeIfAbsent(playerUuid + ":" + npcId.toLowerCase(), k -> new ArrayList<>());
    }

    public void addMessage(UUID playerUuid, String npcId, String line) {
        List<String> list = getHistory(playerUuid, npcId);
        list.add(line);
        int max = plugin.getConfig().getInt("settings.max-memory-messages", 10);
        while (list.size() > max) list.remove(0);
    }

    public int getAffinity(UUID playerUuid, String npcId) {
        return affinityScores.getOrDefault(playerUuid + ":" + npcId.toLowerCase(), 0);
    }

    public void modifyAffinity(UUID playerUuid, String npcId, int delta) {
        String key = playerUuid + ":" + npcId.toLowerCase();
        int updated = Math.max(-100, Math.min(100, getAffinity(playerUuid, npcId) + delta));
        affinityScores.put(key, updated);
    }

    public String getRelationshipLabel(int affinity) {
        if (affinity >= 60) return "Best Friend / Hero";
        if (affinity >= 20) return "Friendly Ally";
        if (affinity <= -40) return "Hostile / Annoyed";
        return "Neutral Stranger";
    }

    private void loadAll() {
        if (!file.exists()) return;
        config = YamlConfiguration.loadConfiguration(file);
        if (config.getConfigurationSection("affinity") != null) {
            for (String k : config.getConfigurationSection("affinity").getKeys(false)) {
                affinityScores.put(k, config.getInt("affinity." + k));
            }
        }
        if (config.getConfigurationSection("history") != null) {
            for (String k : config.getConfigurationSection("history").getKeys(false)) {
                chatMemory.put(k, new ArrayList<>(config.getStringList("history." + k)));
            }
        }
    }

    public void saveAll() {
        config = new YamlConfiguration();
        for (var e : affinityScores.entrySet()) config.set("affinity." + e.getKey(), e.getValue());
        for (var e : chatMemory.entrySet()) config.set("history." + e.getKey(), e.getValue());
        try { config.save(file); } catch (IOException ignored) {}
    }
}
