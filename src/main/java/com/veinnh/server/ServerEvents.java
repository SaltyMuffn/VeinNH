package com.veinnh.server;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.Vec3;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.entity.EntityJoinWorldEvent;
import net.minecraftforge.event.world.BlockEvent;

import com.veinnh.Scheduler;
import com.veinnh.config.ServerConfig;
import com.veinnh.config.ServerSettings;
import com.veinnh.core.BlockCoord;
import com.veinnh.core.ShapeProvider;
import com.veinnh.core.ToolSafety;
import com.veinnh.core.VeinFinder;
import com.veinnh.core.VeinParams;
import com.veinnh.network.NetworkHandler;

import cpw.mods.fml.common.eventhandler.EventPriority;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.PlayerEvent;
import cpw.mods.fml.common.gameevent.TickEvent;

public class ServerEvents {

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void onBreak(BlockEvent.BreakEvent e) {
        if (e.world.isRemote || e.isCanceled()) return;
        EntityPlayer pl = e.getPlayer();
        if (!(pl instanceof EntityPlayerMP) || pl instanceof FakePlayer) return;
        EntityPlayerMP mp = (EntityPlayerMP) pl;
        if (VeinExecutor.isRunning(mp)) return; // our own batch / an AoE tool inside it

        ServerSettings s = ServerConfig.get();
        if (!s.enabled) return;
        PlayerVeinState st = ServerState.peek(mp);
        if (st == null || !st.active) return;

        boolean bypass = s.opBypassLimits && AdminUtil.isServerAdmin(mp);
        if (!ToolSafety.canContinue(mp, s, mp.capabilities.isCreativeMode)) return;

        VeinParams p = VeinParams
            .build(st.blockLimit, st.jumpLimit, st.searchRadius, st.matchMode, st.shapeMode, s, bypass);
        int side = findSide(mp, e.x, e.y, e.z);
        int facing = ShapeProvider.facingFromYaw(mp.rotationYaw);
        List<BlockCoord> found = VeinFinder.find(e.world, mp, e.x, e.y, e.z, side, facing, p);
        if (found.size() <= 1) return;

        List<BlockCoord> rest = new ArrayList<BlockCoord>(found.size() - 1);
        for (BlockCoord c : found) {
            if (c.x == e.x && c.y == e.y && c.z == e.z) continue;
            rest.add(c);
        }
        VeinExecutor.start(mp, e.world, e.x, e.y, e.z, rest, p, bypass);
    }

    /** Which face the player is looking at; falls back to "up" if the ray does not hit the origin. */
    private static int findSide(EntityPlayerMP p, int x, int y, int z) {
        Vec3 start = Vec3.createVectorHelper(p.posX, p.posY + 1.62D - p.yOffset, p.posZ);
        Vec3 look = p.getLookVec();
        Vec3 end = start.addVector(look.xCoord * 7.0D, look.yCoord * 7.0D, look.zCoord * 7.0D);
        MovingObjectPosition m = p.worldObj.rayTraceBlocks(start, end);
        if (m != null && m.typeOfHit == MovingObjectPosition.MovingObjectType.BLOCK
            && m.blockX == x
            && m.blockY == y
            && m.blockZ == z) {
            return m.sideHit;
        }
        return 1;
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public void onEntityJoin(EntityJoinWorldEvent e) {
        DropCapture c = DropCapture.current;
        if (c == null || e.world.isRemote || e.world != c.world) return;
        if (c.capture(e.entity)) e.setCanceled(true);
    }

    @SubscribeEvent
    public void onLogin(PlayerEvent.PlayerLoggedInEvent e) {
        if (e.player instanceof EntityPlayerMP) NetworkHandler.sendPolicy((EntityPlayerMP) e.player);
    }

    @SubscribeEvent
    public void onLogout(PlayerEvent.PlayerLoggedOutEvent e) {
        ServerState.remove(e.player.getUniqueID());
        VeinExecutor.cancel(e.player.getUniqueID());
    }

    @SubscribeEvent
    public void onServerTick(TickEvent.ServerTickEvent e) {
        if (e.phase != TickEvent.Phase.END) return;
        Scheduler.drainServer();
        VeinExecutor.tick();
    }
}
