package com.christian34.survivalgames.listeners;

import com.christian34.survivalgames.PluginTestBase;
import com.christian34.survivalgames.game.GameType;
import org.bukkit.Material;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.event.player.PlayerCommandPreprocessEvent;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

import java.util.HashSet;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Real items and money stay out of the games: commands of other plugins and the ender chest.
 *
 * @author Christian34
 */
class CommandListenerTest extends PluginTestBase {
    private PlayerMock steve;

    @BeforeEach
    void setUpGame() {
        createGame("arena1", GameType.SURVIVAL_GAMES, 4);
        steve = addPlayer("Steve");
    }

    private boolean isBlocked(PlayerMock player, String message) {
        PlayerCommandPreprocessEvent event = new PlayerCommandPreprocessEvent(player, message, new HashSet<>());
        server.getPluginManager().callEvent(event);
        return event.isCancelled();
    }

    @Test
    void commandsThatMoveItemsAreBlockedInAGame() {
        assertFalse(isBlocked(steve, "/ec"), "not in a game");
        execute(steve, "sg join arena1");
        messages(steve);
        assertTrue(isBlocked(steve, "/ec"));
        assertContains(messages(steve), "You can't use /ec in a game.");
        assertTrue(isBlocked(steve, "/EC"));
        assertTrue(isBlocked(steve, "/essentials:sell all"));
        assertFalse(isBlocked(steve, "/sg kit"));
        assertFalse(isBlocked(steve, "/msg Alex ec"));
        execute(steve, "sg leave");
        assertFalse(isBlocked(steve, "/ec"));
    }

    @Test
    void everyAliasIsBlocked() {
        Command vaults = new Command("enderchest", "", "", List.of("eec")) {
            @Override
            public boolean execute(@NotNull CommandSender sender, @NotNull String label, @NotNull String @NotNull [] args) {
                return true;
            }
        };
        server.getCommandMap().register("other", vaults);
        execute(steve, "sg join arena1");
        assertTrue(isBlocked(steve, "/eec"));
        assertTrue(isBlocked(steve, "/other:eec"));
        config().set("blocked-commands", List.of("/eec"));
        assertTrue(isBlocked(steve, "/enderchest"), "the list may contain any alias");
        config().set("blocked-commands", List.of());
        assertFalse(isBlocked(steve, "/eec"));
    }

    @Test
    void adminsMayUseThem() {
        PlayerMock admin = addAdmin("Admin");
        execute(admin, "sg join arena1");
        assertNotNull(plugin.getUser(admin).getGame());
        assertFalse(isBlocked(admin, "/ec"));
    }

    @Test
    void theEnderChestIsEmptyInAGame() {
        steve.getEnderChest().setItem(3, new ItemStack(Material.DIAMOND, 5));
        execute(steve, "sg join arena1");
        assertTrue(steve.getEnderChest().isEmpty());
        steve.getEnderChest().setItem(0, new ItemStack(Material.DIRT));
        execute(steve, "sg leave");
        assertNull(steve.getEnderChest().getItem(0));
        assertEquals(new ItemStack(Material.DIAMOND, 5), steve.getEnderChest().getItem(3));
    }

}
