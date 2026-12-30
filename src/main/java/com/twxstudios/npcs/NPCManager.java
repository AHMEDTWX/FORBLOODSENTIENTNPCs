package com.twxstudios.npcs;

import org.bukkit.*;
import org.bukkit.configuration.file.*;
import org.bukkit.entity.*;
import org.bukkit.persistence.PersistentDataType;
import java.io.*;
import java.util.*;

public class NPCManager {
    private final ForbloodSentientNPCs plugin;
    private final File file;
    private FileConfiguration config;
    private final NamespacedKey npcKey;
    private final Map<String, String> personalities = new HashMap<>();
    private final Map<String, String> displayNames = new HashMap<>();
    private final Map<String, UUID> entities = new HashMap<>();

    public NPCManager(ForbloodSentientNPCs plugin) {
        this.plugin = plugin;
        this.file = new File(plugin.getDataFolder(), "npcs.yml");
        this.npcKey = new NamespacedKey(plugin, "sentient_npc_id");
        loadNPCs();
    }

    public void createNPC(Location loc, String id, String displayName, String personality) {
        String key = id.toLowerCase();
        removeNPC(key);

        Villager npc = (Villager) loc.getWorld().spawnEntity(loc, EntityType.VILLAGER);
        npc.setCustomName(ChatColor.translateAlternateColorCodes('&', displayName));
        npc.setCustomNameVisible(true);
        npc.setAI(false);
        npc.setInvulnerable(true);
        npc.setSilent(true);
        npc.getPersistentDataContainer().set(npcKey, PersistentDataType.STRING, key);

        personalities.put(key, personality);
        displayNames.put(key, displayName);
        entities.put(key, npc.getUniqueId());
        saveNPCs();
    }

    public boolean removeNPC(String id) {
        String key = id.toLowerCase();
        UUID uuid = entities.remove(key);
        personalities.remove(key);
        displayNames.remove(key);
        if (uuid != null) {
            Entity e = Bukkit.getEntity(uuid);
            if (e != null) e.remove();
        }
        saveNPCs();
        return uuid != null;
    }

    public String getNPCId(Entity entity) {
        if (entity == null) return null;
        return entity.getPersistentDataContainer().get(npcKey, PersistentDataType.STRING);
    }

    public String getPersonality(String id) {
        return personalities.getOrDefault(id.toLowerCase(), "A wise and charismatic medieval merchant.");
    }

    public String getDisplayName(String id) {
        return ChatColor.translateAlternateColorCodes('&', displayNames.getOrDefault(id.toLowerCase(), id));
    }

    public UUID getEntityUUID(String id) { return entities.get(id.toLowerCase()); }
    public Set<String> getAllIds() { return personalities.keySet(); }

    public void startLivingBehaviorTask() {
        Bukkit.getScheduler().runTaskTimer(plugin, () -> {
            if (!plugin.getConfig().getBoolean("settings.look-at-players", true)) return;
            for (UUID uuid : entities.values()) {
                Entity e = Bukkit.getEntity(uuid);
                if (!(e instanceof LivingEntity npc) || !npc.isValid()) continue;

                Player nearest = null;
                double bestDist = 7.0;
                for (Player p : npc.getWorld().getPlayers()) {
                    double d = p.getLocation().distance(npc.getLocation());
                    if (d < bestDist) { bestDist = d; nearest = p; }
                }
                if (nearest != null) {
                    Location loc = npc.getLocation();
                    loc.setDirection(nearest.getEyeLocation().toVector().subtract(npc.getEyeLocation().toVector()));
                    npc.teleport(loc);
                }
            }
        }, 20L, 15L);
    }

    private void loadNPCs() {
        if (!file.exists()) return;
        config = YamlConfiguration.loadConfiguration(file);
        if (config.getConfigurationSection("npcs") == null) return;
        for (String id : config.getConfigurationSection("npcs").getKeys(false)) {
            personalities.put(id, config.getString("npcs." + id + ".personality"));
            displayNames.put(id, config.getString("npcs." + id + ".name", id));
            String u = config.getString("npcs." + id + ".uuid");
            if (u != null) entities.put(id, UUID.fromString(u));
        }
    }

    public void saveNPCs() {
        config = new YamlConfiguration();
        for (String id : personalities.keySet()) {
            config.set("npcs." + id + ".personality", personalities.get(id));
            config.set("npcs." + id + ".name", displayNames.get(id));
            if (entities.containsKey(id)) config.set("npcs." + id + ".uuid", entities.get(id).toString());
        }
        try { config.save(file); } catch (IOException ignored) {}
    }
}
