package com.veinnh.core;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.world.World;

/**
 * Shared BFS solver. Used by the client preview AND the server executor with identical inputs,
 * so the previewed blocks are exactly the blocks that get mined.
 */
public final class VeinFinder {

    private static final int[][][] OFFSETS = new int[ServerSettingsConst.MAX_STEP + 1][][];

    private VeinFinder() {}

    /**
     * @param side   hit face (0..5) of the targeted block, used by shapes
     * @param facing player horizontal facing (see {@link ShapeProvider#facingFromYaw})
     * @return mineable blocks, origin first, nearest-first; empty if the origin itself cannot be mined
     */
    public static List<BlockCoord> find(World w, EntityPlayer player, int ox, int oy, int oz, int side, int facing,
        VeinParams p) {
        if (oy < 0 || oy > 255 || !w.blockExists(ox, oy, oz)) return Collections.emptyList();
        if (!BreakRules.canMine(w, player, ox, oy, oz, p)) return Collections.emptyList();
        if (p.shape != ShapeMode.SHAPELESS) {
            List<BlockCoord> shaped = ShapeProvider.find(w, player, ox, oy, oz, side, facing, p);
            if (shaped.isEmpty() || shaped.get(0).x != ox || shaped.get(0).y != oy || shaped.get(0).z != oz) {
                // guarantee the origin is first/present
                List<BlockCoord> fixed = new ArrayList<BlockCoord>();
                fixed.add(new BlockCoord(ox, oy, oz));
                for (BlockCoord c : shaped) {
                    if (!(c.x == ox && c.y == oy && c.z == oz) && fixed.size() < p.blockLimit) fixed.add(c);
                }
                return fixed;
            }
            return shaped;
        }
        return flood(w, player, ox, oy, oz, p);
    }

    private static List<BlockCoord> flood(World w, EntityPlayer player, int ox, int oy, int oz, VeinParams p) {
        OreMatcher.OreKey origin = OreMatcher.keyAt(w, ox, oy, oz);
        List<BlockCoord> result = new ArrayList<BlockCoord>();
        if (origin == null) return result;

        int[][] offsets = offsets(p.jumpLimit + 1);
        int radius = p.searchRadius;
        Set<Long> visited = new HashSet<Long>();
        BlockCoord start = new BlockCoord(ox, oy, oz);
        result.add(start);
        visited.add(start.key());
        int scanned = 0;

        // result doubles as the BFS queue
        for (int i = 0; i < result.size() && result.size() < p.blockLimit; i++) {
            BlockCoord c = result.get(i);
            for (int[] o : offsets) {
                int nx = c.x + o[0], ny = c.y + o[1], nz = c.z + o[2];
                if (ny < 0 || ny > 255) continue;
                if (Math.abs(nx - ox) > radius || Math.abs(ny - oy) > radius || Math.abs(nz - oz) > radius) continue;
                if (!visited.add(BlockCoord.pack(nx, ny, nz))) continue;
                if (++scanned > p.maxScannedNodes) return result;
                if (!w.blockExists(nx, ny, nz)) continue;
                if (OreMatcher.matches(origin, w, nx, ny, nz, p) && BreakRules.canMine(w, player, nx, ny, nz, p)) {
                    result.add(new BlockCoord(nx, ny, nz));
                    if (result.size() >= p.blockLimit) return result;
                }
            }
        }
        return result;
    }

    /** All offsets within Chebyshev distance {@code step}, ordered face -> edge -> corner -> farther jumps. */
    private static synchronized int[][] offsets(int step) {
        step = Math.max(1, Math.min(ServerSettingsConst.MAX_STEP, step));
        if (OFFSETS[step] != null) return OFFSETS[step];
        List<int[]> list = new ArrayList<int[]>();
        for (int dx = -step; dx <= step; dx++)
            for (int dy = -step; dy <= step; dy++) for (int dz = -step; dz <= step; dz++)
                if (dx != 0 || dy != 0 || dz != 0) list.add(new int[] { dx, dy, dz });
        Collections.sort(list, new Comparator<int[]>() {

            @Override
            public int compare(int[] a, int[] b) {
                int da = a[0] * a[0] + a[1] * a[1] + a[2] * a[2];
                int db = b[0] * b[0] + b[1] * b[1] + b[2] * b[2];
                if (da != db) return da < db ? -1 : 1;
                // stable, deterministic tie-break so client and server agree
                int c = Integer.compare(a[1], b[1]);
                if (c != 0) return c;
                c = Integer.compare(a[0], b[0]);
                return c != 0 ? c : Integer.compare(a[2], b[2]);
            }
        });
        int[][] arr = list.toArray(new int[list.size()][]);
        OFFSETS[step] = arr;
        return arr;
    }

    /** Max step = max jumpLimit (4) + 1. */
    private static final class ServerSettingsConst {

        static final int MAX_STEP = 5;
    }
}
