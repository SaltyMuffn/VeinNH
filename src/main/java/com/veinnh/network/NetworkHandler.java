package com.veinnh.network;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.server.MinecraftServer;

import com.veinnh.VeinNH;
import com.veinnh.config.ServerConfig;
import com.veinnh.server.AdminUtil;

import cpw.mods.fml.common.network.NetworkRegistry;
import cpw.mods.fml.common.network.simpleimpl.SimpleNetworkWrapper;
import cpw.mods.fml.relauncher.Side;

public final class NetworkHandler {

    public static SimpleNetworkWrapper CHANNEL;

    private NetworkHandler() {}

    public static void init() {
        CHANNEL = NetworkRegistry.INSTANCE.newSimpleChannel(VeinNH.MODID);
        CHANNEL.registerMessage(PacketServerPolicySync.Handler.class, PacketServerPolicySync.class, 0, Side.CLIENT);
        CHANNEL.registerMessage(PacketPlayerPrefs.Handler.class, PacketPlayerPrefs.class, 1, Side.CLIENT);
        CHANNEL.registerMessage(PacketRequestPolicySync.Handler.class, PacketRequestPolicySync.class, 2, Side.SERVER);
        CHANNEL.registerMessage(PacketClientStateSync.Handler.class, PacketClientStateSync.class, 3, Side.SERVER);
        CHANNEL.registerMessage(PacketServerConfigUpdate.Handler.class, PacketServerConfigUpdate.class, 4, Side.SERVER);
    }

    public static void sendPolicy(EntityPlayerMP p) {
        CHANNEL.sendTo(
            new PacketServerPolicySync(
                AdminUtil.isServerAdmin(p),
                ServerConfig.get()
                    .copy()),
            p);
    }

    public static void broadcastPolicy() {
        MinecraftServer server = MinecraftServer.getServer();
        if (server == null || server.getConfigurationManager() == null) return;
        for (Object o : server.getConfigurationManager().playerEntityList) {
            if (o instanceof EntityPlayerMP) sendPolicy((EntityPlayerMP) o);
        }
    }
}
