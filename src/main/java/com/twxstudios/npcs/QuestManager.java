package com.twxstudios.npcs;

import org.bukkit.*;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public class QuestManager {
    public static class ActiveQuest {
        public final String npcId, npcName, type, targetName;
        public final int required;
        public int current = 0;

        public ActiveQuest(String npcId, String npcName, String type, String targetName, int required) {
            this.npcId = npcId; this.npcName = npcName; this.type = type;
            this.targetName = targetName; this.required = required;
        }
    }

    private final ForbloodSentientNPCs plugin;
    private final Map<UUID, ActiveQuest> activeQuests = new ConcurrentHashMap<>();

    public QuestManager(ForbloodSentientNPCs plugin) { this.plugin = plugin; }
    public ActiveQuest getQuest(UUID uuid) { return activeQuests.get(uuid); }

    public void assignQuest(Player player, String npcId, String npcName, String type, String target, int amount) {
        ActiveQuest q = new ActiveQuest(npcId, npcName, type.toUpperCase(), target.toUpperCase(), amount);
        activeQuests.put(player.getUniqueId(), q);
        player.playSound(player.getLocation(), Sound.ENTITY_EXPERIENCE_ORB_PICKUP, 1f, 1.2f);
        player.sendMessage("§8§m----------------------------------------");
        player.sendMessage("§6§l📜 NEW DYNAMIC QUEST FROM " + npcName + "§6§l!");
        player.sendMessage("§eObjective: §f" + (q.type.equals("KILL") ? "Slay " : "Gather ") + amount + "x " + target);
        player.sendMessage("§7Track anytime with §e/quest");
        player.sendMessage("§8§m----------------------------------------");
    }

    public void progressQuest(Player player, String type, String targetName) {
        ActiveQuest q = activeQuests.get(player.getUniqueId());
        if (q == null || !q.type.equals(type) || !targetName.toUpperCase().contains(q.targetName)) return;

        q.current++;
        player.sendActionBar("§6📜 Quest: §e" + q.current + "/" + q.required + " " + q.targetName);

        if (q.current >= q.required) {
            activeQuests.remove(player.getUniqueId());
            plugin.getMemoryManager().modifyAffinity(player.getUniqueId(), q.npcId, 15);
            int affinity = plugin.getMemoryManager().getAffinity(player.getUniqueId(), q.npcId);

            int bonus = affinity >= 50 ? 2 : 0;
            int diamonds = plugin.getConfig().getInt("settings.base-reward-diamonds", 3) + bonus;
            int xp = plugin.getConfig().getInt("settings.base-reward-xp", 200) + (bonus * 100);

            player.getInventory().addItem(new ItemStack(Material.DIAMOND, diamonds));
            player.giveExp(xp);
            player.playSound(player.getLocation(), Sound.UI_TOAST_CHALLENGE_COMPLETE, 1f, 1f);
            player.sendMessage("§a§l✔ QUEST COMPLETED! §7Affinity +15 (Now: §d" + affinity + "§7) | Reward: §b" + diamonds + " Diamonds §7& §a" + xp + " XP!");
        }
    }
}
