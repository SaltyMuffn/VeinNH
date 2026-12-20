package com.veinnh.core;

import java.util.HashSet;
import java.util.Locale;
import java.util.Set;

import net.minecraft.block.Block;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraftforge.oredict.OreDictionary;

/** Parsed form of the blockBlacklist config: "modid:name", "modid:name@meta", "ore:oreDictName". */
public final class Blacklist {

    public static final Blacklist EMPTY = new Blacklist(
        new HashSet<String>(),
        new HashSet<String>(),
        new HashSet<String>());

    private final Set<String> blocks;
    private final Set<String> blocksMeta;
    private final Set<String> ores;

    private Blacklist(Set<String> blocks, Set<String> blocksMeta, Set<String> ores) {
        this.blocks = blocks;
        this.blocksMeta = blocksMeta;
        this.ores = ores;
    }

    public static Blacklist parse(String[] entries) {
        if (entries == null || entries.length == 0) return EMPTY;
        Set<String> b = new HashSet<String>(), bm = new HashSet<String>(), o = new HashSet<String>();
        for (String raw : entries) {
            if (raw == null) continue;
            String s = raw.trim();
            if (s.isEmpty()) continue;
            if (s.toLowerCase(Locale.ROOT)
                .startsWith("ore:")) {
                o.add(
                    s.substring(4)
                        .trim());
            } else if (s.indexOf('@') >= 0) {
                bm.add(s);
            } else {
                b.add(s);
            }
        }
        return new Blacklist(b, bm, o);
    }

    public boolean isEmpty() {
        return blocks.isEmpty() && blocksMeta.isEmpty() && ores.isEmpty();
    }

    public boolean contains(Block block, int meta) {
        if (isEmpty()) return false;
        String name = Block.blockRegistry.getNameForObject(block);
        if (name != null) {
            if (blocks.contains(name)) return true;
            if (!blocksMeta.isEmpty() && blocksMeta.contains(name + "@" + meta)) return true;
        }
        if (!ores.isEmpty()) {
            Item item = Item.getItemFromBlock(block);
            if (item != null) {
                int[] ids = OreDictionary.getOreIDs(new ItemStack(item, 1, meta));
                for (int id : ids) if (ores.contains(OreDictionary.getOreName(id))) return true;
            }
        }
        return false;
    }
}
