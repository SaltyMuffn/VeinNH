package com.veinnh.network;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.util.ChatComponentText;

import com.veinnh.Scheduler;
import com.veinnh.VeinNH;
import com.veinnh.config.ServerConfig;
import com.veinnh.config.ServerSettings;
import com.veinnh.server.AdminUtil;

import cpw.mods.fml.common.network.simpleimpl.IMessage;
import cpw.mods.fml.common.network.simpleimpl.IMessageHandler;
import cpw.mods.fml.common.network.simpleimpl.MessageContext;
import io.netty.buffer.ByteBuf;

/** Client -> Server, OP only: replace the server settings from the in-game admin GUI. */
public class PacketServerConfigUpdate implements IMessage {

    public ServerSettings settings;

    public PacketServerConfigUpdate() {}

    public PacketServerConfigUpdate(ServerSettings settings) {
        this.settings = settings;
    }

    @Override
    public void fromBytes(ByteBuf buf) {
        settings = ServerSettings.read(buf);
    }

    @Override
    public void toBytes(ByteBuf buf) {
        settings.write(buf);
    }

    public static class Handler implements IMessageHandler<PacketServerConfigUpdate, IMessage> {

        @Override
        public IMessage onMessage(final PacketServerConfigUpdate msg, MessageContext ctx) {
            final EntityPlayerMP p = ctx.getServerHandler().playerEntity;
            Scheduler.server(new Runnable() {

                @Override
                public void run() {
                    // SECURITY: authorise on the server, on the main thread, at the moment of application.
                    if (!AdminUtil.isServerAdmin(p)) {
                        VeinNH.LOG
                            .warn("Rejected VeinNH server config update from non-admin {}", p.getCommandSenderName());
                        p.addChatMessage(
                            new ChatComponentText(
                                "\u00a7c[VeinNH] You must be an operator to change server settings."));
                        return;
                    }
                    ServerConfig.apply(msg.settings);
                    VeinNH.LOG.info("{} updated VeinNH server settings", p.getCommandSenderName());
                    p.addChatMessage(
                        new ChatComponentText("\u00a7a[VeinNH] Server settings saved to veinnh-server.cfg."));
                    NetworkHandler.broadcastPolicy();
                }
            });
            return null;
        }
    }
}
