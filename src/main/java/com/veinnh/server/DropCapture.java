package com.veinnh.server;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.entity.Entity;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.item.EntityXPOrb;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;

/** Collects item/XP spawns during a VeinNH batch and re-emits them merged at the origin (or into the inventory). */
public final class DropCapture {

    /** Server-thread only; EntityJoinWorld handler also checks world identity so the client thread is unaffected. */
    public static volatile DropCapture current;

    private static final int[] XP_SPLITS = { 2477, 1237, 617, 307, 149, 73, 37, 17, 7, 3, 1 };

    public final World world;
    private final List<ItemStack> items = new ArrayList<ItemStack>();
    private int xp;

    public DropCapture(World world) {
        this.world = world;
    }

    /** @return true if the entity was swallowed (caller cancels the join). */
    public boolean capture(Entity e) {
        if (e instanceof EntityItem) {
            ItemStack st = ((EntityItem) e).getEntityItem();
            if (st == null) return false;
            items.add(st.copy());
            return true;
        }
        if (e instanceof EntityXPOrb) {
            xp += ((EntityXPOrb) e).getXpValue();
            return true;
        }
        return false;
    }

    public void flush(EntityPlayerMP player, int ox, int oy, int oz, boolean autoPickup) {
        List<ItemStack> merged = new ArrayList<ItemStack>();
        for (ItemStack in : items) {
            ItemStack st = in.copy();
            for (ItemStack m : merged) {
                if (st.stackSize <= 0) break;
                if (m.isItemEqual(st) && ItemStack.areItemStackTagsEqual(m, st) && m.stackSize < m.getMaxStackSize()) {
                    int move = Math.min(st.stackSize, m.getMaxStackSize() - m.stackSize);
                    m.stackSize += move;
                    st.stackSize -= move;
                }
            }
            if (st.stackSize > 0) merged.add(st);
        }
        items.clear();

        double px = ox + 0.5D, py = oy + 0.5D, pz = oz + 0.5D;
        for (ItemStack st : merged) {
            if (autoPickup) player.inventory.addItemStackToInventory(st);
            if (st.stackSize > 0) {
                EntityItem ei = new EntityItem(world, px, py, pz, st);
                ei.motionX = 0.0D;
                ei.motionY = 0.0D;
                ei.motionZ = 0.0D;
                ei.delayBeforeCanPickup = 10;
                world.spawnEntityInWorld(ei);
            }
        }
        if (xp > 0) {
            if (autoPickup) {
                player.addExperience(xp);
            } else {
                int left = xp;
                for (int split : XP_SPLITS) {
                    while (left >= split) {
                        left -= split;
                        world.spawnEntityInWorld(new EntityXPOrb(world, px, py, pz, split));
                    }
                }
            }
            xp = 0;
        }
    }
}
