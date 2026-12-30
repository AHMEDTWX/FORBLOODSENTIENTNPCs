package com.twxstudios.npcs;

import org.bukkit.*;
import org.bukkit.entity.*;
import org.bukkit.event.*;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.*;
import org.bukkit.inventory.meta.ItemMeta;
import java.util.*;

public class NPCGUI implements Listener {
    private final ForbloodSentientNPCs plugin;
    private static final String TITLE = "§6§lFORBLOOD SentientNPCs §8| §7Manager";

    public NPCGUI(ForbloodSentientNPCs plugin) { this.plugin = plugin; }

    public static void openGUI(Player admin, ForbloodSentientNPCs plugin) {
        Inventory inv = Bukkit.createInventory(null, 54, TITLE);
        int slot = 0;
        for (String id : plugin.getNpcManager().getAllIds()) {
            if (slot >= 45) break;
            ItemStack item = new ItemStack(Material.VILLAGER_SPAWN_EGG);
            ItemMeta meta = item.getItemMeta();
            if (meta != null) {
                meta.setDisplayName(plugin.getNpcManager().getDisplayName(id) + " §8(" + id + ")");
                meta.setLore(List.of(
                        "§7Personality: §f" + plugin.getNpcManager().getPersonality(id),
                        "",
                        "§eLeft-Click: §fTeleport to NPC",
                        "§cRight-Click: §fDelete NPC"
                ));
                item.setItemMeta(meta);
            }
            inv.setItem(slot++, item);
        }
        admin.openInventory(inv);
    }

    @EventHandler
    public void onClick(InventoryClickEvent event) {
        if (!event.getView().getTitle().equals(TITLE)) return;
        event.setCancelled(true);
        if (!(event.getWhoClicked() instanceof Player admin)) return;
        ItemStack item = event.getCurrentItem();
        if (item == null || !item.hasItemMeta()) return;

        String disp = ChatColor.stripColor(item.getItemMeta().getDisplayName());
        String id = disp.substring(disp.lastIndexOf("(") + 1, disp.lastIndexOf(")"));

        admin.closeInventory();
        if (event.isLeftClick()) {
            UUID u = plugin.getNpcManager().getEntityUUID(id);
            Entity e = u != null ? Bukkit.getEntity(u) : null;
            if (e != null) admin.teleport(e.getLocation());
        } else if (event.isRightClick()) {
            plugin.getNpcManager().removeNPC(id);
            admin.sendMessage("§cRemoved NPC: " + id);
        }
    }
}
