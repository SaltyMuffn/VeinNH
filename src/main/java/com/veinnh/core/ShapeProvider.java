package com.veinnh.core;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;

/** FTB-Ultimine-style fixed shapes. Origin is always the first element when mineable. */
public final class ShapeProvider {

    /** facing 0=south(+z) 1=west(-x) 2=north(-z) 3=east(+x), matching vanilla yaw quadrants. */
    private static final int[] HX = { 0, -1, 0, 1 };
    private static final int[] HZ = { 1, 0, -1, 0 };
    /** Outward normal per hit side (0=down,1=up,2=north,3=south,4=west,5=east). */
    private static final int[] NX = { 0, 0, 0, 0, -1, 1 };
    private static final int[] NY = { -1, 1, 0, 0, 0, 0 };
    private static final int[] NZ = { 0, 0, -1, 1, 0, 0 };

    private ShapeProvider() {}

    public static int facingFromYaw(float yaw) {
        return MathHelper.floor_double((double) (yaw * 4.0F / 360.0F) + 0.5D) & 3;
    }

    public static List<BlockCoord> find(World w, EntityPlayer pl, int ox, int oy, int oz, int side, int facing,
        VeinParams p) {
        List<BlockCoord> out = new ArrayList<BlockCoord>();
        // Shapes cut straight lines through the terrain, so they leave trees (logs, leaves, saplings, also modded
        // ones) standing, unless the targeted block itself is part of a tree.
        boolean skipTrees = !TreeBlocks.isTree(w, ox, oy, oz);
        int hx = HX[facing & 3], hz = HZ[facing & 3];
        int steps = p.searchRadius;
        switch (p.shape) {
            case SMALL_TUNNEL:
                for (int i = 0; i <= steps; i++) {
                    for (int dy = 0; dy <= 1; dy++) {
                        if (!add(w, pl, p, skipTrees, out, ox + hx * i, oy + dy, oz + hz * i)) return out;
                    }
                }
                break;
            case STAIRCASE_DOWN:
                for (int i = 0; i <= steps; i++) {
                    if (!add(w, pl, p, skipTrees, out, ox + hx * i, oy - i, oz + hz * i)) return out;
                    if (!add(w, pl, p, skipTrees, out, ox + hx * i, oy - i + 1, oz + hz * i)) return out;
                }
                break;
            case STAIRCASE_UP:
                for (int i = 0; i <= steps; i++) {
                    if (!add(w, pl, p, skipTrees, out, ox + hx * i, oy + i, oz + hz * i)) return out;
                    if (!add(w, pl, p, skipTrees, out, ox + hx * i, oy + i + 1, oz + hz * i)) return out;
                }
                break;
            case MINING_COLUMN: {
                int dir = side == 0 ? 1 : -1; // looking at the underside digs upward, otherwise down
                for (int i = 0; i <= steps; i++) {
                    if (!add(w, pl, p, skipTrees, out, ox, oy + dir * i, oz)) return out;
                }
                break;
            }
            case TUNNEL_3X3: {
                int s = side < 0 || side > 5 ? 1 : side;
                int dx = -NX[s], dy = -NY[s], dz = -NZ[s];
                // layer offsets ordered centre -> edges -> corners
                int[][] layer = { { 0, 0 }, { 1, 0 }, { -1, 0 }, { 0, 1 }, { 0, -1 }, { 1, 1 }, { 1, -1 }, { -1, 1 },
                    { -1, -1 } };
                for (int i = 0; i <= steps; i++) {
                    for (int[] l : layer) {
                        int a = l[0], b = l[1];
                        int x = ox + dx * i, y = oy + dy * i, z = oz + dz * i;
                        if (dy != 0) {
                            x += a;
                            z += b;
                        } else if (dx != 0) {
                            y += a;
                            z += b;
                        } else {
                            x += a;
                            y += b;
                        }
                        if (!add(w, pl, p, skipTrees, out, x, y, z)) return out;
                    }
                }
                break;
            }
            default:
                break;
        }
        return out;
    }

    /** @return false when the block limit has been reached (stop). */
    private static boolean add(World w, EntityPlayer pl, VeinParams p, boolean skipTrees, List<BlockCoord> out, int x,
        int y, int z) {
        if (y < 0 || y > 255 || !w.blockExists(x, y, z)) return true;
        if (skipTrees && TreeBlocks.isTree(w, x, y, z)) return true;
        if (BreakRules.canMine(w, pl, x, y, z, p)) {
            out.add(new BlockCoord(x, y, z));
            if (out.size() >= p.blockLimit) return false;
        }
        return true;
    }
}
