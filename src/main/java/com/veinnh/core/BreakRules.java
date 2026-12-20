package com.veinnh.core;

import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.world.World;
import net.minecraftforge.common.ForgeHooks;

/** Per-block "may VeinNH break this" rules, identical on client (preview) and server (execution). */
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
        if (player == null || player.capabilities.isCreativeMode) return true;
        if (hardness == 0.0F) return true; // instant-break: leaves, crops, torches...
        // Machines, pipes, multiblock parts etc. handle their own drops and tool rules (wrench, any pickaxe...);
        // only tile-less blocks and ores are gated on the held tool being able to harvest them.
        if (b.hasTileEntity(meta) && !OreMatcher.isOreBlock(w, x, y, z)) return true;
        return ForgeHooks.canHarvestBlock(b, player, meta);
    }
}
