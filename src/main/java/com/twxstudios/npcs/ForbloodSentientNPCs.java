package com.twxstudios.npcs;

import org.bukkit.Bukkit;
import org.bukkit.plugin.java.JavaPlugin;
import java.util.Objects;

public class ForbloodSentientNPCs extends JavaPlugin {
    private static ForbloodSentientNPCs instance;
    private NPCManager npcManager;
    private MemoryManager memoryManager;
    private QuestManager questManager;
    private NPCAIBrain aiBrain;

    @Override
    public void onEnable() {
        instance = this;
        saveDefaultConfig();
        this.memoryManager = new MemoryManager(this);
        this.npcManager = new NPCManager(this);
        this.questManager = new QuestManager(this);
        this.aiBrain = new NPCAIBrain(this);

        Bukkit.getPluginManager().registerEvents(new NPCListener(this), this);
        Bukkit.getPluginManager().registerEvents(new NPCGUI(this), this);
        Objects.requireNonNull(getCommand("snpc")).setExecutor(new NPCCommand(this));
        Objects.requireNonNull(getCommand("quest")).setExecutor(new NPCCommand(this));

        npcManager.startLivingBehaviorTask();
        getLogger().info("FORBLOOD SentientNPCs v2.0 (Living World Edition) by TWX Studios enabled!");
    }

    @Override
    public void onDisable() {
        if (npcManager != null) npcManager.saveNPCs();
        if (memoryManager != null) memoryManager.saveAll();
    }

    public static ForbloodSentientNPCs getInstance() { return instance; }
    public NPCManager getNpcManager() { return npcManager; }
    public MemoryManager getMemoryManager() { return memoryManager; }
    public QuestManager getQuestManager() { return questManager; }
    public NPCAIBrain getAiBrain() { return aiBrain; }
}
