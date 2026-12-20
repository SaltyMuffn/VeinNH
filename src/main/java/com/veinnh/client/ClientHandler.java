package com.veinnh.client;

import java.util.Collections;
import java.util.List;

import net.minecraft.client.Minecraft;
import net.minecraft.util.MovingObjectPosition;

import com.veinnh.Scheduler;
import com.veinnh.client.gui.GuiVeinNHConfig;
import com.veinnh.config.ClientConfig;
import com.veinnh.config.ClientPolicy;
import com.veinnh.config.ServerSettings;
import com.veinnh.core.ActivationMode;
import com.veinnh.core.BlockCoord;
import com.veinnh.core.EnumUtil;
import com.veinnh.core.ShapeMode;
import com.veinnh.core.ShapeProvider;
import com.veinnh.core.ToolSafety;
import com.veinnh.core.VeinFinder;
import com.veinnh.core.VeinParams;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import cpw.mods.fml.common.network.FMLNetworkEvent;

/** FML-bus client logic: key handling, handshake, cached preview computation. */
public class ClientHandler {

    private static final int REFRESH_TICKS = 5;

    private int tick;
    private int lastCompute = -1000;
    private int lastX, lastY, lastZ, lastSide = -1, lastFacing, lastSettingsVersion = -1, lastPolicyVersion = -1;
    private boolean lastTargetValid;

    @SubscribeEvent
    public void onConnect(FMLNetworkEvent.ClientConnectedToServerEvent e) {
        ClientState.needHandshake = true;
    }

    @SubscribeEvent
    public void onDisconnect(FMLNetworkEvent.ClientDisconnectionFromServerEvent e) {
        ClientPolicy.reset();
        ClientState.active = false;
        ClientState.preview = Collections.emptyList();
        ClientState.needHandshake = false;
    }

    @SubscribeEvent
    public void onClientTick(TickEvent.ClientTickEvent e) {
        if (e.phase != TickEvent.Phase.END) return;
        Scheduler.drainClient();
        tick++;
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.thePlayer == null || mc.theWorld == null) {
            ClientState.active = false;
            return;
        }

        if (ClientState.needHandshake) {
            ClientState.needHandshake = false;
            ClientState.sendSync();
        }

        while (KeyBindings.SETTINGS.isPressed()) {
            if (mc.currentScreen == null) mc.displayGuiScreen(new GuiVeinNHConfig(null));
        }
        while (KeyBindings.CYCLE_SHAPE.isPressed()) {
            if (mc.currentScreen == null && ClientPolicy.settings().allowShapeModes) cycleShape(1);
        }

        boolean wasActive = ClientState.active;
        boolean now = wasActive;
        if (ClientConfig.activationMode == ActivationMode.HOLD) {
            while (KeyBindings.ACTIVATE.isPressed()) { /* drain */ }
            now = mc.currentScreen == null && KeyBindings.ACTIVATE.getIsKeyPressed();
        } else {
            while (KeyBindings.ACTIVATE.isPressed()) {
                if (mc.currentScreen == null) now = !now;
            }
            if (mc.currentScreen != null) now = false;
        }
        ClientState.active = now;
        if (now != wasActive) ClientState.needSync = true;
        if (ClientState.needSync) ClientState.sendSync();

        updatePreview(mc);
    }

    public static void cycleShape(int dir) {
        ClientConfig.shapeMode = EnumUtil.cycle(ShapeMode.values(), ClientConfig.shapeMode, dir);
        ClientConfig.save();
        ClientState.settingsChanged();
    }

    private void updatePreview(Minecraft mc) {
        ServerSettings s = ClientPolicy.settings();
        boolean wanted = ClientState.active && ClientPolicy.received()
            && s.enabled
            && (mc.thePlayer.capabilities.isCreativeMode || mc.thePlayer.getHeldItem() != null || s.allowBareHand);
        MovingObjectPosition mop = mc.objectMouseOver;
        boolean hasTarget = wanted && mop != null && mop.typeOfHit == MovingObjectPosition.MovingObjectType.BLOCK;
        if (!hasTarget || !ToolSafety.canContinue(mc.thePlayer, s, mc.thePlayer.capabilities.isCreativeMode)) {
            if (!ClientState.preview.isEmpty()) ClientState.preview = Collections.emptyList();
            lastTargetValid = false;
            return;
        }

        int facing = ShapeProvider.facingFromYaw(mc.thePlayer.rotationYaw);
        boolean changed = !lastTargetValid || mop.blockX != lastX
            || mop.blockY != lastY
            || mop.blockZ != lastZ
            || mop.sideHit != lastSide
            || facing != lastFacing
            || lastSettingsVersion != ClientState.settingsVersion
            || lastPolicyVersion != ClientPolicy.version();
        if (!changed && tick - lastCompute < REFRESH_TICKS) return;

        lastX = mop.blockX;
        lastY = mop.blockY;
        lastZ = mop.blockZ;
        lastSide = mop.sideHit;
        lastFacing = facing;
        lastSettingsVersion = ClientState.settingsVersion;
        lastPolicyVersion = ClientPolicy.version();
        lastCompute = tick;
        lastTargetValid = true;

        VeinParams p = ClientState.effectiveParams();
        List<BlockCoord> found = VeinFinder
            .find(mc.theWorld, mc.thePlayer, mop.blockX, mop.blockY, mop.blockZ, mop.sideHit, facing, p);
        ClientState.previewParams = p;
        ClientState.preview = found;
    }
}
