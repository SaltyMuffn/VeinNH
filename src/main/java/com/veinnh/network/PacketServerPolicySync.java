package com.veinnh.network;

import com.veinnh.Scheduler;
import com.veinnh.config.ClientPolicy;
import com.veinnh.config.ServerSettings;

import cpw.mods.fml.common.network.simpleimpl.IMessage;
import cpw.mods.fml.common.network.simpleimpl.IMessageHandler;
import cpw.mods.fml.common.network.simpleimpl.MessageContext;
import io.netty.buffer.ByteBuf;

/** Server -> Client: OP status + full server rules. */
public class PacketServerPolicySync implements IMessage {

    public boolean isOp;
    public ServerSettings settings;

    public PacketServerPolicySync() {}

    public PacketServerPolicySync(boolean isOp, ServerSettings settings) {
        this.isOp = isOp;
        this.settings = settings;
    }

    @Override
    public void fromBytes(ByteBuf buf) {
        isOp = buf.readBoolean();
        settings = ServerSettings.read(buf);
    }

    @Override
    public void toBytes(ByteBuf buf) {
        buf.writeBoolean(isOp);
        settings.write(buf);
    }

    public static class Handler implements IMessageHandler<PacketServerPolicySync, IMessage> {

        @Override
        public IMessage onMessage(final PacketServerPolicySync msg, MessageContext ctx) {
            Scheduler.client(new Runnable() {

                @Override
                public void run() {
                    ClientPolicy.update(msg.isOp, msg.settings);
                }
            });
            return null;
        }
    }
}
