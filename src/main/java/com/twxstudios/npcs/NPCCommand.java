package com.twxstudios.npcs;

import org.bukkit.ChatColor;
import org.bukkit.command.*;
import org.bukkit.entity.Player;
import java.util.Arrays;

public class NPCCommand implements CommandExecutor {
    private final ForbloodSentientNPCs plugin;
    public NPCCommand(ForbloodSentientNPCs plugin) { this.plugin = plugin; }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (command.getName().equalsIgnoreCase("quest")) {
            if (!(sender instanceof Player player)) return true;
            QuestManager.ActiveQuest q = plugin.getQuestManager().getQuest(player.getUniqueId());
            if (q == null) player.sendMessage("§7No active quest. Talk to an AI NPC and ask for a task!");
            else player.sendMessage("§6📜 Active Quest (" + q.npcName + "§6): §f" + q.type + " " + q.current + "/" + q.required + " " + q.targetName);
            return true;
        }

        if (!sender.hasPermission("snpc.admin")) { sender.sendMessage("§cNo permission."); return true; }
        if (args.length == 0 || args[0].equalsIgnoreCase("gui")) {
            if (sender instanceof Player admin) NPCGUI.openGUI(admin, plugin);
            return true;
        }

        switch (args[0].toLowerCase()) {
            case "create" -> {
                if (!(sender instanceof Player player) || args.length < 4) {
                    sender.sendMessage("§cUsage: /snpc create <id> <DisplayName> <Personality...>");
                    return true;
                }
                String id = args[1];
                String name = args[2];
                String personality = String.join(" ", Arrays.copyOfRange(args, 3, args.length));
                plugin.getNpcManager().createNPC(player.getLocation(), id, name, personality);
                sender.sendMessage(ChatColor.GREEN + "Created Living AI NPC '" + id + "'!");
            }
            case "remove" -> {
                if (args.length >= 2 && plugin.getNpcManager().removeNPC(args[1])) sender.sendMessage("§aRemoved NPC " + args[1]);
            }
            case "reload" -> { plugin.reloadConfig(); sender.sendMessage("§aReloaded!"); }
            default -> sender.sendMessage("§e/snpc <gui|create|remove|reload>");
        }
        return true;
    }
}
