package com.twxstudios.npcs;

import org.bukkit.*;
import org.bukkit.entity.*;
import org.bukkit.event.*;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.entity.*;
import org.bukkit.event.player.*;
import java.util.*;

public class NPCListener implements Listener {
    private final ForbloodSentientNPCs plugin;
    private final Map<UUID, String> activeConversations = new HashMap<>();

    public NPCListener(ForbloodSentientNPCs plugin) { this.plugin = plugin; }

    @EventHandler
    public void onNPCInteract(PlayerInteractEntityEvent event) {
        Entity entity = event.getRightClicked();
        String npcId = plugin.getNpcManager().getNPCId(entity);
        if (npcId == null) return;

        event.setCancelled(true);
        Player player = event.getPlayer();
        activeConversations.put(player.getUniqueId(), npcId);

        int aff = plugin.getMemoryManager().getAffinity(player.getUniqueId(), npcId);
        String rel = plugin.getMemoryManager().getRelationshipLabel(aff);
        String name = plugin.getNpcManager().getDisplayName(npcId);

        player.playSound(player.getLocation(), Sound.ENTITY_VILLAGER_AMBIENT, 1f, 1.1f);
        player.spawnParticle(Particle.HEART, entity.getLocation().add(0, 2.2, 0), 3);
        player.sendMessage("§e💬 Talking to " + name + " §8(§d" + rel + ": " + aff + "§8) §7— Type in chat or §cexit§7.");
    }

    @EventHandler
    public void onChat(AsyncPlayerChatEvent event) {
        Player player = event.getPlayer();
        String npcId = activeConversations.get(player.getUniqueId());
        if (npcId == null) return;

        event.setCancelled(true);
        String msg = event.getMessage();
        if (msg.equalsIgnoreCase("exit") || msg.equalsIgnoreCase("bye")) {
            activeConversations.remove(player.getUniqueId());
            player.sendMessage("§7Left conversation.");
            return;
        }
        player.sendMessage("§8[§aYou§8] §7" + msg);
        plugin.getAiBrain().chatWithNPC(player, npcId, msg);
    }

    @EventHandler
    public void onDamage(EntityDamageEvent event) {
        if (plugin.getNpcManager().getNPCId(event.getEntity()) != null) event.setCancelled(true);
    }

    @EventHandler
    public void onBlockBreak(BlockBreakEvent event) {
        plugin.getQuestManager().progressQuest(event.getPlayer(), "MINE", event.getBlock().getType().name());
    }

    @EventHandler
    public void onMobKill(EntityDeathEvent event) {
        if (event.getEntity().getKiller() != null) {
            plugin.getQuestManager().progressQuest(event.getEntity().getKiller(), "KILL", event.getEntityType().name());
        }
    }
}
