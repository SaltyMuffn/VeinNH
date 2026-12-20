package com.veinnh.client;

import java.util.Collections;
import java.util.List;

import com.veinnh.config.ClientConfig;
import com.veinnh.config.ClientPolicy;
import com.veinnh.config.ServerSettings;
import com.veinnh.core.BlockCoord;
import com.veinnh.core.VeinParams;
import com.veinnh.network.NetworkHandler;
import com.veinnh.network.PacketClientStateSync;

/** Shared client runtime state: activation, cached preview and sync flags. */
public final class ClientState {

    public static volatile boolean active;
    public static volatile List<BlockCoord> preview = Collections.emptyList();
    public static volatile VeinParams previewParams;
    public static int settingsVersion;
    public static boolean needSync;
    public static boolean needHandshake;

    private ClientState() {}

    /** Call whenever any player setting (limits, modes) changed; refreshes preview and re-syncs to the server. */
    public static void settingsChanged() {
        settingsVersion++;
        needSync = true;
    }

    public static boolean isOpBypass() {
        return ClientPolicy.isOp() && ClientPolicy.settings().opBypassLimits;
    }

    public static VeinParams effectiveParams() {
        ServerSettings s = ClientPolicy.settings();
        return VeinParams.build(
            ClientConfig.blockLimit,
            ClientConfig.jumpLimit,
            ClientConfig.searchRadius,
            ClientConfig.matchMode,
            ClientConfig.shapeMode,
            s,
            isOpBypass());
    }

    public static void sendSync() {
        needSync = false;
        if (NetworkHandler.CHANNEL == null) return;
        NetworkHandler.CHANNEL.sendToServer(
            new PacketClientStateSync(
                active,
                ClientConfig.blockLimit,
                ClientConfig.jumpLimit,
                ClientConfig.searchRadius,
                ClientConfig.matchMode,
                ClientConfig.shapeMode));
    }
}
