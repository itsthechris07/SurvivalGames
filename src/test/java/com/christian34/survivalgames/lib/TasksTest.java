package com.christian34.survivalgames.lib;

import com.christian34.survivalgames.PluginTestBase;
import org.bukkit.Location;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * the tasks run the same with the Bukkit scheduler (Paper) and the schedulers of Folia (MockBukkit can't cancel the
 * tasks of the Folia schedulers and has no teleportAsync)
 */
class TasksTest extends PluginTestBase {

    @AfterEach
    void paper() {
        Tasks.setFolia(false);
    }

    @ParameterizedTest
    @ValueSource(booleans = {false, true})
    void runAndLater(boolean folia) {
        Tasks.setFolia(folia);
        PlayerMock player = addPlayer("Alex");
        AtomicInteger runs = new AtomicInteger();
        AtomicInteger later = new AtomicInteger();
        Tasks.run(plugin, runs::incrementAndGet);
        Tasks.run(plugin, player, runs::incrementAndGet);
        Tasks.run(plugin, player.getLocation(), runs::incrementAndGet);
        Tasks.later(plugin, later::incrementAndGet, 10);
        Tasks.later(plugin, player, later::incrementAndGet, 10);
        server.getScheduler().performTicks(9);
        assertEquals(3, runs.get());
        assertEquals(0, later.get());
        server.getScheduler().performTicks(2);
        assertEquals(2, later.get());
    }

    @Test
    void timer() {
        AtomicInteger stopping = new AtomicInteger();
        AtomicInteger runs = new AtomicInteger();
        Tasks.timer(plugin, task -> {
            if (stopping.incrementAndGet() == 3) task.cancel();
        }, 1, 1);
        Tasks.Task timer = Tasks.timer(plugin, runs::incrementAndGet, 1, 1);
        server.getScheduler().performTicks(5);
        timer.cancel();
        server.getScheduler().performTicks(5);
        assertTrue(timer.isCancelled());
        assertEquals(3, stopping.get());
        assertEquals(5, runs.get());
    }

    @Test
    void teleport() {
        PlayerMock player = addPlayer("Alex");
        Location target = new Location(world, 10, 80, 10);
        assertTrue(Tasks.teleport(player, target).join());
        assertEquals(target, player.getLocation());
    }

}
