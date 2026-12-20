package com.veinnh.core;

import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.world.World;

/** Per-block selection rules (tool-independent), identical on client (preview) and server (execution). */
public final class BreakRules {

    private BreakRules() {}

    public static boolean canMine(World w, EntityPlayer player, int x, int y, int z, VeinParams p) {
        Block b = w.getBlock(x, y, z);
        if (b == null) return false;
        Material m = b.getMaterial();
        if (m == Material.air || m.isLiquid()) return false;
        float hardness = b.getBlockHardness(w, x, y, z);
        if (hardness < 0.0F) return false; // bedrock & co.
        int meta = w.getBlockMetadata(x, y, z);
        if (p.blacklist != null && p.blacklist.contains(b, meta)) return false;
        // Selection is deliberately independent of the held tool: preview and search only care about WHAT is
        // there. Whether the tool may actually harvest it is decided at break time (ToolSafety.canHarvest).
        return true;
    }
}
