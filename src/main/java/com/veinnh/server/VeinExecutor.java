package com.veinnh.server;

import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.world.World;

import com.veinnh.config.ServerConfig;
import com.veinnh.config.ServerSettings;
import com.veinnh.core.BlockCoord;
import com.veinnh.core.BreakRules;
import com.veinnh.core.ToolSafety;
import com.veinnh.core.VeinParams;

/** Server-side executor: real block breaking via tryHarvestBlock, batching, hunger and tool safety. */
public final class VeinExecutor {

    /** Re-entrancy guard: players currently inside a VeinNH batch (AoE tools must not re-trigger us). */
    private static final Set<UUID> RUNNING = new HashSet<UUID>();
    private static final Map<UUID, Task> PENDING = new LinkedHashMap<UUID, Task>();

    private VeinExecutor() {}

    private static final class Task {

        final EntityPlayerMP player;
        final World world;
        final int ox, oy, oz;
        final List<BlockCoord> blocks;
        final VeinParams params;
        final boolean skipHunger;
        int idx;

        Task(EntityPlayerMP player, World world, int ox, int oy, int oz, List<BlockCoord> blocks, VeinParams params,
            boolean skipHunger) {
            this.player = player;
            this.world = world;
            this.ox = ox;
            this.oy = oy;
            this.oz = oz;
            this.blocks = blocks;
            this.params = params;
            this.skipHunger = skipHunger;
        }
    }

    public static boolean isRunning(EntityPlayer p) {
        return RUNNING.contains(p.getUniqueID());
    }

    /** @param blocks blocks to break in order, NOT including the origin (vanilla breaks that one). */
    public static void start(EntityPlayerMP player, World world, int ox, int oy, int oz, List<BlockCoord> blocks,
        VeinParams params, boolean skipHunger) {
        if (blocks.isEmpty()) return;
        UUID id = player.getUniqueID();
        if (PENDING.containsKey(id)) return;
        ServerSettings s = ServerConfig.get();
        Task t = new Task(player, world, ox, oy, oz, blocks, params, skipHunger);
        if (s.blocksPerTick <= 0) {
            run(t, Integer.MAX_VALUE);
        } else {
            PENDING.put(id, t);
        }
    }

    public static void cancel(UUID id) {
        PENDING.remove(id);
    }

    public static void clearAll() {
        PENDING.clear();
        RUNNING.clear();
    }

    /** Call once per server tick (END). */
    public static void tick() {
        if (PENDING.isEmpty()) return;
        int budget = Math.max(1, ServerConfig.get().blocksPerTick);
        Iterator<Map.Entry<UUID, Task>> it = PENDING.entrySet()
            .iterator();
        while (it.hasNext()) {
            Task t = it.next()
                .getValue();
            boolean finished;
            try {
                finished = run(t, budget);
            } catch (Throwable ex) {
                com.veinnh.VeinNH.LOG.error("VeinNH batch failed", ex);
                finished = true;
            }
            if (finished) it.remove();
        }
    }

    /** @return true when the task is finished (completed or aborted). */
    private static boolean run(Task t, int budget) {
        ServerSettings s = ServerConfig.get();
        EntityPlayerMP pl = t.player;
        if (pl.isDead || pl.worldObj != t.world || pl.playerNetServerHandler == null) return true;

        boolean creative = pl.capabilities.isCreativeMode;
        boolean hunger = s.consumeHunger && !creative && !t.skipHunger;
        DropCapture cap = (s.consolidateDrops || s.autoPickupDrops) ? new DropCapture(t.world) : null;
        UUID id = pl.getUniqueID();
        boolean finished = false;
        int attempts = 0;

        RUNNING.add(id);
        DropCapture.current = cap;
        try {
            while (t.idx < t.blocks.size()) {
                if (attempts >= budget) break;
                if (hunger && s.minHungerLevel > 0
                    && pl.getFoodStats()
                        .getFoodLevel() <= s.minHungerLevel) {
                    finished = true;
                    break;
                }
                if (!ToolSafety.canContinue(pl, s, creative)) {
                    finished = true;
                    break;
                }
                BlockCoord c = t.blocks.get(t.idx++);
                if (!BreakRules.canMine(t.world, pl, c.x, c.y, c.z, t.params)) continue;
                // The tool decides here (not during selection): skip blocks it cannot harvest instead of destroying
                // them.
                if (!ToolSafety
                    .canHarvest(pl, t.world.getBlock(c.x, c.y, c.z), t.world.getBlockMetadata(c.x, c.y, c.z))) continue;
                attempts++;
                boolean broke = pl.theItemInWorldManager.tryHarvestBlock(c.x, c.y, c.z);
                if (broke && hunger && s.exhaustionPerBlock > 0.0D) {
                    pl.addExhaustion((float) s.exhaustionPerBlock);
                }
            }
            if (t.idx >= t.blocks.size()) finished = true;
        } finally {
            DropCapture.current = null;
            RUNNING.remove(id);
        }
        if (cap != null) cap.flush(pl, t.ox, t.oy, t.oz, s.autoPickupDrops);
        return finished;
    }
}
