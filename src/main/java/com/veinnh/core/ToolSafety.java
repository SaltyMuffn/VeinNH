package com.veinnh.core;

import java.lang.reflect.Method;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import net.minecraft.block.Block;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraftforge.common.ForgeHooks;

import com.veinnh.config.ServerSettings;

/** Tool state checks: vanilla durability, Tinkers' Construct, IC2/GT EU and CoFH RF items (all via reflection/NBT). */
public final class ToolSafety {

    private static final Map<Class<?>, Object> RF_METHOD = new ConcurrentHashMap<Class<?>, Object>();

    private ToolSafety() {}

    /** True if the player may keep veinmining with the currently held item. */
    public static boolean canContinue(EntityPlayer p, ServerSettings s, boolean creative) {
        ItemStack st = p.getHeldItem();
        if (creative) return true;
        if (st == null) return true; // bare hands are always allowed
        if (isTConBroken(st)) return false;
        long reserve = s.preserveToolDurability ? s.durabilityReserve : 0;
        long remaining = remainingDurability(st);
        if (remaining >= 0 && remaining <= reserve) {
            // reserve==0 and remaining==0 means "about to break / broken": stop too.
            if (s.preserveToolDurability || remaining == 0) return false;
        }
        return !isEnergyDepleted(st, reserve);
    }

    /**
     * Can the player's current tool (or bare hand) harvest this block? Combines every check the game and mods
     * expose so Tinkers' Construct and other modded tools are recognised, not just vanilla-style tools.
     */
    public static boolean canHarvest(EntityPlayer p, Block b, int meta) {
        if (p.capabilities.isCreativeMode) return true;
        try {
            if (b.getMaterial()
                .isToolNotRequired()) return true;
            if (ForgeHooks.canHarvestBlock(b, p, meta)) return true;
            ItemStack st = p.getHeldItem();
            if (st == null) return false;
            Item it = st.getItem();
            if (it.canHarvestBlock(b, st)) return true;
            String tool = b.getHarvestTool(meta);
            if (tool == null) return false;
            int need = b.getHarvestLevel(meta);
            if (ForgeHooks.isToolEffective(st, b, meta) && it.getHarvestLevel(st, tool) >= need) return true;
            return tinkerHarvests(st, tool) && tinkerLevel(st) >= need;
        } catch (Throwable t) {
            return false;
        }
    }

    /** Tinkers' tools expose their harvest tier via NBT ("InfiTool"); -1 if not a Tinkers' tool. */
    public static int tinkerLevel(ItemStack st) {
        NBTTagCompound tag = st.getTagCompound();
        if (tag == null || !tag.hasKey("InfiTool", 10)) return -1;
        NBTTagCompound t = tag.getCompoundTag("InfiTool");
        int best = -1;
        for (String k : new String[] { "HarvestLevel", "HarvestLevelTwo", "HarvestLevelThree", "HarvestLevelFour" }) {
            if (t.hasKey(k)) best = Math.max(best, t.getInteger(k));
        }
        return best;
    }

    /** Heuristic by tool class name for Tinkers' tools whose tool classes are not registered with Forge. */
    private static boolean tinkerHarvests(ItemStack st, String tool) {
        if (tinkerLevel(st) < 0) return false;
        String n = st.getItem()
            .getClass()
            .getSimpleName()
            .toLowerCase();
        if ("pickaxe".equals(tool)) return n.contains("pick") || n.contains("hammer");
        if ("shovel".equals(tool)) return n.contains("shovel") || n.contains("excavator") || n.contains("mattock");
        if ("axe".equals(tool)) return n.contains("axe") || n.contains("hatchet") || n.contains("mattock");
        return false;
    }

    public static boolean isTConBroken(ItemStack st) {
        NBTTagCompound tag = st.getTagCompound();
        if (tag == null || !tag.hasKey("InfiTool", 10)) return false;
        NBTTagCompound t = tag.getCompoundTag("InfiTool");
        return t.hasKey("Broken") && t.getByte("Broken") != 0;
    }

    /** @return remaining durability points, or -1 if the item has no durability. */
    public static long remainingDurability(ItemStack st) {
        NBTTagCompound tag = st.getTagCompound();
        if (tag != null) {
            if (tag.hasKey("InfiTool", 10)) {
                NBTTagCompound t = tag.getCompoundTag("InfiTool");
                if (t.hasKey("TotalDurability") && t.hasKey("Damage")) {
                    return (long) t.getInteger("TotalDurability") - t.getInteger("Damage");
                }
            }
            if (tag.hasKey("GT.ToolStats", 10)) { // best effort for GregTech metatools
                NBTTagCompound t = tag.getCompoundTag("GT.ToolStats");
                if (t.hasKey("MaxDamage") && t.hasKey("Damage")) {
                    return t.getLong("MaxDamage") - t.getLong("Damage");
                }
            }
        }
        if (st.isItemStackDamageable()) return (long) st.getMaxDamage() - st.getItemDamage();
        return -1;
    }

    public static boolean isEnergyDepleted(ItemStack st, long reserve) {
        try {
            Class<?> c = st.getItem()
                .getClass();
            if (implementsNamed(c, "ic2.api.item.IElectricItem")) {
                NBTTagCompound tag = st.getTagCompound();
                double charge = tag == null ? 0.0D : tag.getDouble("charge");
                return charge <= (double) reserve;
            }
            if (implementsNamed(c, "cofh.api.energy.IEnergyContainerItem")) {
                Object m = RF_METHOD.get(c);
                if (m == null) {
                    Method found = null;
                    try {
                        found = c.getMethod("getEnergyStored", ItemStack.class);
                    } catch (NoSuchMethodException ignored) {
                        // leave null
                    }
                    m = found == null ? Boolean.FALSE : found;
                    RF_METHOD.put(c, m);
                }
                if (m instanceof Method) {
                    Object r = ((Method) m).invoke(st.getItem(), st);
                    return r instanceof Number && ((Number) r).longValue() <= reserve;
                }
            }
        } catch (Throwable ignored) {
            // API changed: treat as not depleted
        }
        return false;
    }

    private static boolean implementsNamed(Class<?> c, String name) {
        for (Class<?> k = c; k != null && k != Object.class; k = k.getSuperclass()) {
            if (k.getName()
                .equals(name)) return true;
            for (Class<?> i : k.getInterfaces()) {
                if (i.getName()
                    .equals(name) || implementsNamed(i, name)) return true;
            }
        }
        return false;
    }
}
