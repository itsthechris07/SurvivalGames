package com.christian34.survivalgames.listeners;

import com.christian34.survivalgames.SurvivalGames;
import com.christian34.survivalgames.lib.lang.I;
import com.christian34.survivalgames.lib.lang.LangText;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerCommandPreprocessEvent;

import java.util.List;
import java.util.Locale;

/**
 * Commands of other plugins that move items or money (vaults, shops, auctions, kits) don't work in a game and while
 * watching a replay: blocked-commands in config.yml. Admins may use them.
 *
 * @author Christian34
 */
public class CommandListener implements Listener {
    private final SurvivalGames plugin;

    public CommandListener(SurvivalGames plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onCommand(PlayerCommandPreprocessEvent e) {
        Player player = e.getPlayer();
        if (plugin.getUser(player).getGame() == null && plugin.getReplays().getPlayback(player) == null) return;
        if (player.hasPermission(SurvivalGames.ADMIN_PERMISSION)) return;
        String label = label(e.getMessage());
        if (!isBlocked(label, plugin.getFileManager().getConfigFile().getData().getStringList("blocked-commands"))) return;
        e.setCancelled(true);
        player.sendMessage(I.prefixed(player, LangText.BLOCKED_COMMAND, "/" + label));
    }

    /**
     * @return the first word of the message without the slash, e.g. "essentials:ec" of "/essentials:ec Steve"
     */
    private static String label(String message) {
        String command = message.startsWith("/") ? message.substring(1) : message;
        return command.strip().split("\\s", 2)[0].toLowerCase(Locale.ROOT);
    }

    /**
     * @return true if the list contains the command: its label (also with the plugin in front), its name or another
     * one of its aliases
     */
    private static boolean isBlocked(String label, List<String> blocked) {
        if (label.isEmpty() || blocked.isEmpty()) return false;
        String plain = label.substring(label.indexOf(':') + 1);
        Command command = Bukkit.getCommandMap().getCommand(label);
        for (String entry : blocked) {
            String name = label(entry);
            if (name.isEmpty()) continue;
            if (name.equals(label) || name.equals(plain)) return true;
            if (command != null && (name.equalsIgnoreCase(command.getName())
                    || command == Bukkit.getCommandMap().getCommand(name))) return true;
        }
        return false;
    }

}
