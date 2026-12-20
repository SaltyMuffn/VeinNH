package com.veinnh.core;

import java.lang.reflect.Field;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;
import net.minecraftforge.oredict.OreDictionary;

/**
 * Block matching with GregTech 5u / BartWorks awareness. No compile-time dependency on either mod:
 * everything optional is detected by class name, reflection, NBT, OreDictionary and Block/meta fallbacks.
 */
public final class OreMatcher {

    public static final int NONE = 0, GT = 1, BW = 2;
    private static final int[] EMPTY = new int[0];

    private static final String GT_TILE = "gregtech.common.blocks.TileEntityOres";

    /** Cache: oredict ids for plain (tile-less) blocks keyed by blockId*16+meta. */
    private static final Map<Integer, int[]> DICT_CACHE = new ConcurrentHashMap<Integer, int[]>();
    private static final Map<Class<?>, Integer> KIND_CACHE = new ConcurrentHashMap<Class<?>, Integer>();
    private static final Map<Class<?>, Object> FIELD_CACHE = new ConcurrentHashMap<Class<?>, Object>();

    private OreMatcher() {}

    public static final class OreKey {

        public Block block;
        public int meta;
        public int kind = NONE;
        public int fullMeta = -1;
        public int material = -1;
        public boolean small;
        public boolean isOre;
        public int pickId = -1;
        public int tileId = -1;
        public int identity = -1;
        public Class<?> tileClass;
        public int[] dict = EMPTY;
    }

    public static void clearCaches() {
        DICT_CACHE.clear();
    }

    /** @return key describing the block at the position, or null for air. */
    public static OreKey keyAt(World w, int x, int y, int z) {
        Block b = w.getBlock(x, y, z);
        if (b == null || b.getMaterial() == Material.air) return null;
        int meta = w.getBlockMetadata(x, y, z);
        OreKey k = new OreKey();
        k.block = b;
        k.meta = meta;
        try {
            k.identity = b.damageDropped(meta); // orientation-insensitive variant id (logs, furnaces, ...)
        } catch (Throwable t) {
            k.identity = meta;
        }

        if (b.hasTileEntity(meta)) {
            TileEntity te = w.getTileEntity(x, y, z);
            if (te != null) {
                int kind = kindOf(te.getClass(), b.getClass());
                if (kind != NONE) {
                    int m = readTileMeta(te);
                    if (m < 0) m = safeDamage(b, w, x, y, z, meta);
                    k.kind = kind;
                    k.fullMeta = m;
                    k.isOre = true;
                    if (kind == GT) {
                        if (m >= 16000) {
                            k.small = true;
                            k.material = m - 16000;
                        } else {
                            k.material = m % 1000;
                        }
                    } else {
                        k.material = m;
                    }
                } else {
                    // Machines, pipes, multiblock parts, ...: identify by pick-block and/or tile NBT id.
                    k.tileClass = te.getClass();
                    k.tileId = readTileId(te);
                    ItemStack pick = safePick(b, w, x, y, z);
                    if (pick != null && pick.getItem() != null) {
                        k.pickId = Item.getIdFromItem(pick.getItem()) * 65536 + (pick.getItemDamage() & 0xFFFF);
                        k.dict = OreDictionary.getOreIDs(pick);
                    }
                }
            }
        }
        if (k.kind == NONE && k.dict.length == 0) {
            int cacheKey = Block.getIdFromBlock(b) * 16 + (meta & 15);
            int[] ids = k.pickId >= 0 ? null : DICT_CACHE.get(cacheKey);
            if (ids == null) {
                Item item = Item.getItemFromBlock(b);
                ids = item == null ? EMPTY
                    : OreDictionary.getOreIDs(new ItemStack(item, 1, safeDamage(b, w, x, y, z, meta)));
                if (k.pickId < 0 && !b.hasTileEntity(meta)) DICT_CACHE.put(cacheKey, ids);
            }
            k.dict = ids;
        }
        if (!k.isOre) {
            for (int id : k.dict) {
                String n = OreDictionary.getOreName(id);
                if (n.length() > 3 && n.startsWith("ore") && Character.isUpperCase(n.charAt(3))) {
                    k.isOre = true;
                    break;
                }
            }
        }
        return k;
    }

    /** Does the block at (x,y,z) match the origin key under the active mode? Caller guarantees blockExists. */
    public static boolean matches(OreKey origin, World w, int x, int y, int z, VeinParams p) {
        Block b = w.getBlock(x, y, z);
        if (b == null || b.getMaterial() == Material.air) return false;
        int meta = w.getBlockMetadata(x, y, z);
        if (b == origin.block && meta == origin.meta
            && origin.kind == NONE
            && origin.pickId < 0
            && !b.hasTileEntity(meta)) {
            return true; // identical plain block: matches in every mode
        }
        OreKey c = keyAt(w, x, y, z);
        return c != null && matches(origin, c, p.match, p.separateSmallOres);
    }

    public static boolean matches(OreKey o, OreKey c, MatchMode mode, boolean separateSmall) {
        switch (mode) {
            case STRICT:
                if (o.block != c.block || o.meta != c.meta || o.kind != c.kind) return false;
                if (o.kind != NONE) return o.fullMeta == c.fullMeta;
                return o.pickId == c.pickId && o.tileId == c.tileId && o.tileClass == c.tileClass;
            case ORE_FAMILY:
                if (o.isOre) return c.isOre;
                return sameMaterial(o, c, separateSmall);
            case SAME_ORE_MATERIAL:
            default:
                return sameMaterial(o, c, separateSmall);
        }
    }

    private static boolean sameMaterial(OreKey o, OreKey c, boolean separateSmall) {
        if (o.kind == GT && c.kind == GT) {
            return o.material == c.material && (!separateSmall || o.small == c.small);
        }
        if (o.kind == BW && c.kind == BW) {
            return o.material == c.material;
        }
        if (o.kind != NONE || c.kind != NONE) {
            return intersects(o.dict, c.dict); // e.g. GT ore vs. other mod's ore sharing "oreCopper"
        }
        if (o.block == c.block && o.tileClass == c.tileClass) {
            // Fuzzy: same block and same logical item, regardless of orientation/connection metadata.
            if (o.pickId >= 0 || c.pickId >= 0) {
                if (o.pickId == c.pickId) return true;
            } else if (o.tileId >= 0 || c.tileId >= 0) {
                if (o.tileId == c.tileId) return true;
            } else if (o.meta == c.meta || o.identity == c.identity) {
                return true;
            }
        }
        return intersects(o.dict, c.dict);
    }

    private static boolean intersects(int[] a, int[] b) {
        for (int x : a) for (int y : b) if (x == y) return true;
        return false;
    }

    // ---------- optional-mod helpers (reflection, never throws) ----------

    private static int kindOf(Class<?> teClass, Class<?> blockClass) {
        Integer cached = KIND_CACHE.get(teClass);
        if (cached != null) return cached;
        int kind = NONE;
        for (Class<?> c = teClass; c != null && c != Object.class; c = c.getSuperclass()) {
            if (GT_TILE.equals(c.getName())) {
                kind = GT;
                break;
            }
        }
        if (kind == NONE) {
            for (Class<?> c = teClass; c != null && c != Object.class; c = c.getSuperclass()) {
                String n = c.getName()
                    .toLowerCase();
                if (n.contains("bartworks") && n.contains("ore")) {
                    kind = BW;
                    break;
                }
            }
        }
        if (kind == NONE) {
            for (Class<?> c = blockClass; c != null && c != Object.class; c = c.getSuperclass()) {
                String n = c.getName()
                    .toLowerCase();
                if (n.contains("bw_metagenerated") && n.contains("ore")) {
                    kind = BW;
                    break;
                }
            }
        }
        KIND_CACHE.put(teClass, kind);
        return kind;
    }

    /** Reads TileEntityOres.mMetaData by reflection; falls back to the "m" NBT short. -1 if unavailable. */
    private static int readTileMeta(TileEntity te) {
        Class<?> cls = te.getClass();
        Object f = FIELD_CACHE.get(cls);
        if (f == null) {
            f = findMetaField(cls);
            FIELD_CACHE.put(cls, f == null ? Boolean.FALSE : f);
        }
        if (f instanceof Field) {
            try {
                return ((Field) f).getInt(te) & 0xFFFF;
            } catch (Throwable ignored) {
                // fall through to NBT
            }
        }
        try {
            NBTTagCompound t = new NBTTagCompound();
            te.writeToNBT(t);
            if (t.hasKey("m")) return t.getShort("m") & 0xFFFF;
        } catch (Throwable ignored) {
            // unreadable
        }
        return -1;
    }

    private static Field findMetaField(Class<?> cls) {
        for (Class<?> c = cls; c != null && c != Object.class; c = c.getSuperclass()) {
            try {
                Field f = c.getDeclaredField("mMetaData");
                if (f.getType() == short.class || f.getType() == int.class) {
                    f.setAccessible(true);
                    return f;
                }
            } catch (Throwable ignored) {
                // try superclass
            }
        }
        return null;
    }

    /** GregTech-style machines/pipes store their MetaTileEntity id as "mID" in tile NBT. -1 if absent. */
    private static int readTileId(TileEntity te) {
        try {
            NBTTagCompound t = new NBTTagCompound();
            te.writeToNBT(t);
            if (t.hasKey("mID")) return t.getShort("mID") & 0xFFFF;
        } catch (Throwable ignored) {
            // unreadable tile
        }
        return -1;
    }

    /** True for GregTech/BartWorks ores and anything registered as an "ore*" dictionary entry. */
    public static boolean isOreBlock(World w, int x, int y, int z) {
        OreKey k = keyAt(w, x, y, z);
        return k != null && (k.isOre || k.kind != NONE);
    }

    private static int safeDamage(Block b, World w, int x, int y, int z, int fallback) {
        try {
            return b.getDamageValue(w, x, y, z);
        } catch (Throwable t) {
            return fallback;
        }
    }

    private static ItemStack safePick(Block b, World w, int x, int y, int z) {
        try {
            MovingObjectPosition mop = new MovingObjectPosition(
                x,
                y,
                z,
                0,
                Vec3.createVectorHelper(x + 0.5D, y + 0.5D, z + 0.5D));
            return b.getPickBlock(mop, w, x, y, z);
        } catch (Throwable t) {
            return null;
        }
    }
}
