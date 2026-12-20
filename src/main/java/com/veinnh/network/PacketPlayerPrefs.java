package com.veinnh.network;

import com.veinnh.Scheduler;
import com.veinnh.config.ClientConfig;
import com.veinnh.core.EnumUtil;

import cpw.mods.fml.common.network.simpleimpl.IMessage;
import cpw.mods.fml.common.network.simpleimpl.IMessageHandler;
import cpw.mods.fml.common.network.simpleimpl.MessageContext;
import io.netty.buffer.ByteBuf;

/** Server -> Client: a /veinnh set changed this player's preferences; mirror them into the client config. */
public class PacketPlayerPrefs implements IMessage {

    public int blockLimit, jumpLimit, searchRadius;

    public PacketPlayerPrefs() {}

    public PacketPlayerPrefs(int blockLimit, int jumpLimit, int searchRadius) {
        this.blockLimit = blockLimit;
        this.jumpLimit = jumpLimit;
        this.searchRadius = searchRadius;
    }

    @Override
    public void fromBytes(ByteBuf buf) {
        blockLimit = buf.readInt();
        jumpLimit = buf.readInt();
        searchRadius = buf.readInt();
    }

    @Override
    public void toBytes(ByteBuf buf) {
        buf.writeInt(blockLimit);
        buf.writeInt(jumpLimit);
        buf.writeInt(searchRadius);
    }

    public static class Handler implements IMessageHandler<PacketPlayerPrefs, IMessage> {

        @Override
        public IMessage onMessage(final PacketPlayerPrefs msg, MessageContext ctx) {
            Scheduler.client(new Runnable() {

                @Override
                public void run() {
                    ClientConfig.blockLimit = EnumUtil.clamp(msg.blockLimit, 1, 1024);
                    ClientConfig.jumpLimit = EnumUtil.clamp(msg.jumpLimit, 0, 4);
                    ClientConfig.searchRadius = EnumUtil.clamp(msg.searchRadius, 1, 64);
                    ClientConfig.save();
                    com.veinnh.client.ClientState.settingsChanged();
                }
            });
            return null;
        }
    }
}
