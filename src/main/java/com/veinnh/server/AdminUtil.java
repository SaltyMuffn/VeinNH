package com.veinnh.server;

import net.minecraft.command.ICommandSender;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.server.MinecraftServer;

public final class AdminUtil {

    private AdminUtil() {}

    /** OP level 2+, or the host of a singleplayer world (even with cheats off). */
    public static boolean isServerAdmin(EntityPlayerMP player) {
        if (player.canCommandSenderUseCommand(2, "veinnh")) return true;
        MinecraftServer server = MinecraftServer.getServer();
        if (server == null || !server.isSinglePlayer()) return false;
        String owner = server.getServerOwner();
        return owner != null && owner.equalsIgnoreCase(player.getCommandSenderName());
    }

    /** Players use {@link #isServerAdmin}; console / command blocks need permission level 2. */
    public static boolean isAdmin(ICommandSender sender) {
        if (sender instanceof EntityPlayerMP) return isServerAdmin((EntityPlayerMP) sender);
        return sender.canCommandSenderUseCommand(2, "veinnh");
    }
}
