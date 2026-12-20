package com.veinnh.network;

import net.minecraft.entity.player.EntityPlayerMP;

import com.veinnh.Scheduler;

import cpw.mods.fml.common.network.simpleimpl.IMessage;
import cpw.mods.fml.common.network.simpleimpl.IMessageHandler;
import cpw.mods.fml.common.network.simpleimpl.MessageContext;
import io.netty.buffer.ByteBuf;

/** Client -> Server: "send me fresh policy / OP status" (e.g. when the config GUI opens). */
public class PacketRequestPolicySync implements IMessage {

    public PacketRequestPolicySync() {}

    @Override
    public void fromBytes(ByteBuf buf) {}

    @Override
    public void toBytes(ByteBuf buf) {}

    public static class Handler implements IMessageHandler<PacketRequestPolicySync, IMessage> {

        @Override
        public IMessage onMessage(PacketRequestPolicySync msg, MessageContext ctx) {
            final EntityPlayerMP p = ctx.getServerHandler().playerEntity;
            Scheduler.server(new Runnable() {

                @Override
                public void run() {
                    NetworkHandler.sendPolicy(p);
                }
            });
            return null;
        }
    }
}
