package com.veinnh.network;

import net.minecraft.entity.player.EntityPlayerMP;

import com.veinnh.Scheduler;
import com.veinnh.core.EnumUtil;
import com.veinnh.core.MatchMode;
import com.veinnh.core.ShapeMode;
import com.veinnh.server.PlayerVeinState;
import com.veinnh.server.ServerState;

import cpw.mods.fml.common.network.simpleimpl.IMessage;
import cpw.mods.fml.common.network.simpleimpl.IMessageHandler;
import cpw.mods.fml.common.network.simpleimpl.MessageContext;
import io.netty.buffer.ByteBuf;

/** Client -> Server: activation state and player preferences. Values are clamped again when used. */
public class PacketClientStateSync implements IMessage {

    public boolean active;
    public int blockLimit, jumpLimit, searchRadius;
    public int matchMode, shapeMode;

    public PacketClientStateSync() {}

    public PacketClientStateSync(boolean active, int blockLimit, int jumpLimit, int searchRadius, MatchMode mm,
        ShapeMode sm) {
        this.active = active;
        this.blockLimit = blockLimit;
        this.jumpLimit = jumpLimit;
        this.searchRadius = searchRadius;
        this.matchMode = mm.ordinal();
        this.shapeMode = sm.ordinal();
    }

    @Override
    public void fromBytes(ByteBuf buf) {
        active = buf.readBoolean();
        blockLimit = buf.readInt();
        jumpLimit = buf.readInt();
        searchRadius = buf.readInt();
        matchMode = buf.readByte();
        shapeMode = buf.readByte();
    }

    @Override
    public void toBytes(ByteBuf buf) {
        buf.writeBoolean(active);
        buf.writeInt(blockLimit);
        buf.writeInt(jumpLimit);
        buf.writeInt(searchRadius);
        buf.writeByte(matchMode);
        buf.writeByte(shapeMode);
    }

    public static class Handler implements IMessageHandler<PacketClientStateSync, IMessage> {

        @Override
        public IMessage onMessage(final PacketClientStateSync m, MessageContext ctx) {
            final EntityPlayerMP p = ctx.getServerHandler().playerEntity;
            Scheduler.server(new Runnable() {

                @Override
                public void run() {
                    PlayerVeinState st = ServerState.get(p);
                    st.active = m.active;
                    // absolute sanity bounds here; the server's configured caps are applied in VeinParams.build
                    st.blockLimit = EnumUtil.clamp(m.blockLimit, 1, 1024);
                    st.jumpLimit = EnumUtil.clamp(m.jumpLimit, 0, 4);
                    st.searchRadius = EnumUtil.clamp(m.searchRadius, 1, 64);
                    st.matchMode = EnumUtil.fromOrdinal(MatchMode.values(), m.matchMode, MatchMode.SAME_ORE_MATERIAL);
                    st.shapeMode = EnumUtil.fromOrdinal(ShapeMode.values(), m.shapeMode, ShapeMode.SHAPELESS);
                }
            });
            return null;
        }
    }
}
