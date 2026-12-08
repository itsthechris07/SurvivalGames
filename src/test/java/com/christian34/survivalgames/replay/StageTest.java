package com.christian34.survivalgames.replay;

import com.christian34.survivalgames.PluginTestBase;
import org.bukkit.Chunk;
import org.bukkit.Material;
import org.jetbrains.annotations.NotNull;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.world.WorldMock;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

import static org.junit.jupiter.api.Assertions.*;

/**
 * The mannequins of a replay wait for their chunks instead of loading them on the server thread.
 *
 * @author Christian34
 */
class StageTest extends PluginTestBase {
    private final Map<Long, CompletableFuture<Chunk>> loading = new HashMap<>();
    private WorldMock replayWorld;
    private Stage stage;

    @BeforeEach
    void setUpStage() {
        this.replayWorld = new WorldMock(Material.GRASS_BLOCK, 64) {
            @Override
            public @NotNull CompletableFuture<Chunk> getChunkAtAsync(int x, int z, boolean gen, boolean urgent) {
                return loading.computeIfAbsent(StageTest.key(x, z), k -> new CompletableFuture<>());
            }
        };
        server.addWorld(replayWorld);
        this.stage = new Stage(plugin, replayWorld, List.of(
                new Recording.Actor(UUID.randomUUID(), "Steve", null, null, null, null)));
    }

    private static long key(int x, int z) {
        return ((long) x << 32) | (z & 0xFFFFFFFFL);
    }

    private void load(int x, int z) {
        Chunk chunk = replayWorld.getChunkAt(x, z);
        chunk.load();
        loading.get(key(x, z)).complete(chunk);
    }

    private static Stage.ActorState at(double x, double z) {
        Stage.ActorState state = new Stage.ActorState();
        state.present = true;
        state.x = x;
        state.y = 65;
        state.z = z;
        return state;
    }

    @Test
    void theMannequinWaitsForItsChunk() {
        Stage.ActorState state = at(1000, 1000);
        stage.show(0, state);
        assertNull(stage.getMannequin(0));
        assertFalse(replayWorld.isChunkLoaded(62, 62));

        // he has walked on while the chunk was loading
        state.x = 1001;
        load(62, 62);
        assertNotNull(stage.getMannequin(0));
        assertEquals(1001, stage.getMannequin(0).getLocation().getX(), 0.01);
    }

    @Test
    void aTeleportedMannequinWaitsForTheNewChunk() {
        replayWorld.getChunkAt(0, 0).load();
        Stage.ActorState state = at(1, 1);
        stage.show(0, state);
        assertNotNull(stage.getMannequin(0));

        state.x = 2000;
        state.z = 2000;
        stage.move(0, state);
        assertNull(stage.getMannequin(0));
        load(125, 125);
        assertEquals(2000, stage.getMannequin(0).getLocation().getX(), 0.01);
    }

    @Test
    void aMannequinThatLeftIsNotSpawnedLater() {
        stage.show(0, at(1000, 1000));
        stage.hide(0, false);
        load(62, 62);
        assertNull(stage.getMannequin(0));
    }

}
