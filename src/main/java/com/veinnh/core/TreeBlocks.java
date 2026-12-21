package com.veinnh.core;

import java.util.Locale;

import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;
import net.minecraftforge.oredict.OreDictionary;

/**
 * Detects tree blocks (logs, leaves, saplings), including those from other mods, using every hint available:
 * Forge's isWood/isLeaves hooks, block material, OreDictionary names and the registry name as a last resort.
 */
public final class TreeBlocks {

    private TreeBlocks() {}

    public static boolean isTree(World w, int x, int y, int z) {
        Block b = w.getBlock(x, y, z);
        if (b == null) return false;
        Material m = b.getMaterial();
        if (m == Material.air) return false;
        try {
            if (b.isWood(w, x, y, z) || b.isLeaves(w, x, y, z)) return true;
        } catch (Throwable ignored) {
            // misbehaving modded block: fall through to the other checks
        }
        if (m == Material.leaves) return true;

        try {
            Item item = Item.getItemFromBlock(b);
            if (item != null) {
                int[] ids = OreDictionary.getOreIDs(new ItemStack(item, 1, b.getDamageValue(w, x, y, z)));
                for (int id : ids) {
                    String n = OreDictionary.getOreName(id);
                    if (n.startsWith("logWood") || n.startsWith("treeLeaves") || n.startsWith("treeSapling")) {
                        return true;
                    }
                }
            }
        } catch (Throwable ignored) {
            // ignore, use name heuristics
        }

        String name = Block.blockRegistry.getNameForObject(b);
        if (name != null) {
            String n = name.toLowerCase(Locale.ROOT);
            if (n.contains("leaves") || n.contains("leaf")) return true;
            if (m == Material.wood && (n.endsWith("log") || n.contains("log_")
                || n.contains("_log")
                || n.contains("logs")
                || n.contains("trunk"))) {
                return true;
            }
        }
        return false;
    }
}
