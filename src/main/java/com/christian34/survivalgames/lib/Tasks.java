package com.christian34.survivalgames.lib;

import io.papermc.paper.threadedregions.scheduler.ScheduledTask;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.entity.Entity;
import org.bukkit.plugin.Plugin;
import org.bukkit.scheduler.BukkitTask;
import org.jetbrains.annotations.Nullable;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;

/**
 * all tasks of the plugin go through here: on Paper/Purpur they run on the server thread like before, on Folia on the
 * global region, the region of a location or the thread of an entity (the plugin doesn't run on Folia yet, see
 * decisions.md - this is the preparation for it)
 */
public final class Tasks {

    private static final long MILLIS_PER_TICK = 50;
    private static boolean folia = classExists("io.papermc.paper.threadedregions.RegionizedServer");

    private Tasks() {
    }

    /**
     * a scheduled task that can be cancelled
     */
    public interface Task {

        Task NONE = new Task() {
            @Override
            public void cancel() {
            }

            @Override
            public boolean isCancelled() {
                return true;
            }
        };

        void cancel();

        boolean isCancelled();
    }

    public static boolean isFolia() {
        return folia;
    }

    /**
     * the tests run the Folia schedulers of MockBukkit with this
     */
    static void setFolia(boolean folia) {
        Tasks.folia = folia;
    }

    /**
     * whether the code may touch the server right now: the server thread, on Folia a thread of a region
     */
    public static boolean isServerThread() {
        return Bukkit.isPrimaryThread();
    }

    // ---------------------------------------------------------------- global (game logic, the server as a whole)

    /**
     * with the next tick
     */
    public static Task run(Plugin plugin, Runnable task) {
        if (folia) return wrap(Bukkit.getGlobalRegionScheduler().run(plugin, scheduled -> task.run()));
        return wrap(Bukkit.getScheduler().runTask(plugin, task));
    }

    public static Task later(Plugin plugin, Runnable task, long delayTicks) {
        if (folia) {
            return wrap(Bukkit.getGlobalRegionScheduler().runDelayed(plugin, scheduled -> task.run(),
                    Math.max(1, delayTicks)));
        }
        return wrap(Bukkit.getScheduler().runTaskLater(plugin, task, delayTicks));
    }

    public static Task timer(Plugin plugin, Runnable task, long delayTicks, long periodTicks) {
        return timer(plugin, self -> task.run(), delayTicks, periodTicks);
    }

    /**
     * the task gets itself, so it can stop on its own
     */
    public static Task timer(Plugin plugin, Consumer<Task> task, long delayTicks, long periodTicks) {
        if (folia) {
            return wrap(Bukkit.getGlobalRegionScheduler().runAtFixedRate(plugin, scheduled -> task.accept(
                    wrap(scheduled)), Math.max(1, delayTicks), Math.max(1, periodTicks)));
        }
        Task[] self = new Task[1];
        self[0] = wrap(Bukkit.getScheduler().runTaskTimer(plugin, () -> task.accept(self[0]), delayTicks,
                periodTicks));
        return self[0];
    }

    // ---------------------------------------------------------------- entities and locations

    /**
     * on the thread of the entity (Folia: nothing happens if it is gone by then)
     */
    public static Task run(Plugin plugin, Entity entity, Runnable task) {
        return later(plugin, entity, task, 1);
    }

    public static Task later(Plugin plugin, Entity entity, Runnable task, long delayTicks) {
        if (folia) {
            return wrap(entity.getScheduler().runDelayed(plugin, scheduled -> task.run(), null,
                    Math.max(1, delayTicks)));
        }
        return wrap(Bukkit.getScheduler().runTaskLater(plugin, task, delayTicks));
    }

    /**
     * every period ticks on the thread of the entity; stops on its own when the entity is removed (Folia)
     */
    public static Task timer(Plugin plugin, Entity entity, Consumer<Task> task, long delayTicks, long periodTicks) {
        if (folia) {
            return wrap(entity.getScheduler().runAtFixedRate(plugin, scheduled -> task.accept(wrap(scheduled)), null,
                    Math.max(1, delayTicks), Math.max(1, periodTicks)));
        }
        return timer(plugin, task, delayTicks, periodTicks);
    }

    /**
     * in the region of the location (blocks, signs)
     */
    public static Task run(Plugin plugin, Location location, Runnable task) {
        if (folia) {
            return wrap(Bukkit.getRegionScheduler().runDelayed(plugin, location, scheduled -> task.run(), 1));
        }
        return wrap(Bukkit.getScheduler().runTask(plugin, task));
    }

    public static Task timer(Plugin plugin, Location location, Consumer<Task> task, long delayTicks,
                             long periodTicks) {
        if (folia) {
            return wrap(Bukkit.getRegionScheduler().runAtFixedRate(plugin, location, scheduled -> task.accept(
                    wrap(scheduled)), Math.max(1, delayTicks), Math.max(1, periodTicks)));
        }
        return timer(plugin, task, delayTicks, periodTicks);
    }

    /**
     * Paper: right away, like Entity#teleport; Folia only knows teleportAsync
     */
    public static CompletableFuture<Boolean> teleport(Entity entity, Location location) {
        if (folia) return entity.teleportAsync(location);
        return CompletableFuture.completedFuture(entity.teleport(location));
    }

    // ---------------------------------------------------------------- async (files, network)

    public static Task async(Plugin plugin, Runnable task) {
        if (folia) return wrap(Bukkit.getAsyncScheduler().runNow(plugin, scheduled -> task.run()));
        return wrap(Bukkit.getScheduler().runTaskAsynchronously(plugin, task));
    }

    public static Task asyncTimer(Plugin plugin, Runnable task, long delayTicks, long periodTicks) {
        if (folia) {
            return wrap(Bukkit.getAsyncScheduler().runAtFixedRate(plugin, scheduled -> task.run(),
                    delayTicks * MILLIS_PER_TICK, Math.max(1, periodTicks) * MILLIS_PER_TICK, TimeUnit.MILLISECONDS));
        }
        return wrap(Bukkit.getScheduler().runTaskTimerAsynchronously(plugin, task, delayTicks, periodTicks));
    }

    // ----------------------------------------------------------------

    private static Task wrap(BukkitTask task) {
        return new Task() {
            @Override
            public void cancel() {
                task.cancel();
            }

            @Override
            public boolean isCancelled() {
                return task.isCancelled();
            }
        };
    }

    /**
     * the entity scheduler gives null when the entity is already gone
     */
    private static Task wrap(@Nullable ScheduledTask task) {
        if (task == null) return Task.NONE;
        return new Task() {
            @Override
            public void cancel() {
                task.cancel();
            }

            @Override
            public boolean isCancelled() {
                return task.isCancelled();
            }
        };
    }

    private static boolean classExists(String name) {
        try {
            Class.forName(name);
            return true;
        } catch (ClassNotFoundException ex) {
            return false;
        }
    }

}
