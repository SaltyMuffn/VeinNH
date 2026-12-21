package com.veinnh.command;

import java.util.Arrays;
import java.util.List;

import net.minecraft.block.Block;
import net.minecraft.command.CommandBase;
import net.minecraft.command.CommandException;
import net.minecraft.command.ICommandSender;
import net.minecraft.command.WrongUsageException;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;
import net.minecraftforge.common.ForgeHooks;

import com.veinnh.config.ServerConfig;
import com.veinnh.config.ServerSettings;
import com.veinnh.core.BreakRules;
import com.veinnh.core.EnumUtil;
import com.veinnh.core.MatchMode;
import com.veinnh.core.OreMatcher;
import com.veinnh.core.ShapeMode;
import com.veinnh.core.ShapeProvider;
import com.veinnh.core.ToolSafety;
import com.veinnh.core.VeinFinder;
import com.veinnh.core.VeinParams;
import com.veinnh.network.NetworkHandler;
import com.veinnh.network.PacketPlayerPrefs;
import com.veinnh.server.AdminUtil;
import com.veinnh.server.PlayerVeinState;
import com.veinnh.server.ServerState;

public class CommandVeinNH extends CommandBase {

    private static final String[] SET_KEYS = { "blockLimit", "jumpLimit", "searchRadius" };
    private static final String[] BOOL_KEYS = { "enabled", "consumeHunger", "allowOreFamilyMode", "allowShapeModes",
        "consolidateDrops", "autoPickupDrops", "preserveToolDurability", "opBypassLimits", "separateSmallOres" };

    @Override
    public String getCommandName() {
        return "veinnh";
    }

    @Override
    public String getCommandUsage(ICommandSender sender) {
        return "/veinnh <status | set <blockLimit|jumpLimit|searchRadius> <value> | server <setting> <value> | reload | debug>";
    }

    @Override
    public int getRequiredPermissionLevel() {
        return 0; // status/set are for everyone; server/reload check admin status themselves
    }

    @Override
    public void processCommand(ICommandSender sender, String[] args) {
        if (args.length == 0) throw new WrongUsageException(getCommandUsage(sender));
        switch (args[0].toLowerCase()) {
            case "status":
                status(sender);
                break;
            case "set":
                set(sender, args);
                break;
            case "server":
                server(sender, args);
                break;
            case "debug":
                debug(sender);
                break;
            case "reload":
                reload(sender);
                break;
            default:
                throw new WrongUsageException(getCommandUsage(sender));
        }
    }

    private static void msg(ICommandSender s, String text) {
        s.addChatMessage(new ChatComponentText(text));
    }

    private void status(ICommandSender sender) {
        ServerSettings s = ServerConfig.get();
        msg(sender, "\u00a76[VeinNH] \u00a7f" + (s.enabled ? "enabled" : "\u00a7cdisabled"));
        if (sender instanceof EntityPlayerMP) {
            EntityPlayerMP p = (EntityPlayerMP) sender;
            PlayerVeinState st = ServerState.get(p);
            boolean admin = AdminUtil.isServerAdmin(p);
            boolean bypass = s.opBypassLimits && admin;
            VeinParams e = VeinParams
                .build(st.blockLimit, st.jumpLimit, st.searchRadius, st.matchMode, st.shapeMode, s, bypass);
            msg(
                sender,
                "Effective: blockLimit=" + e.blockLimit
                    + " jumpLimit="
                    + e.jumpLimit
                    + " searchRadius="
                    + e.searchRadius
                    + " | match="
                    + e.match.display
                    + " shape="
                    + e.shape.display);
            msg(sender, "OP: " + (admin ? "yes" : "no") + (bypass ? " (limits bypassed)" : ""));
        }
        msg(
            sender,
            "Server caps: blocks<=" + s.maxBlockLimit + " jump<=" + s.maxJumpLimit + " radius<=" + s.maxSearchRadius);
        msg(
            sender,
            "Hunger: " + (s.consumeHunger
                ? "Consuming (" + s.exhaustionPerBlock + "/block, stops at food " + s.minHungerLevel + ")"
                : "No Hunger"));
    }

    private void set(ICommandSender sender, String[] args) {
        if (args.length < 3) throw new WrongUsageException("/veinnh set <blockLimit|jumpLimit|searchRadius> <value>");
        int v;
        try {
            v = Integer.parseInt(args[2]);
        } catch (NumberFormatException e) {
            throw new CommandException("Not a number: " + args[2]);
        }
        String key = args[1].toLowerCase();
        if (!key.equals("blocklimit") && !key.equals("jumplimit") && !key.equals("searchradius")) {
            throw new WrongUsageException("/veinnh set <blockLimit|jumpLimit|searchRadius> <value>");
        }
        if (sender instanceof EntityPlayerMP) {
            EntityPlayerMP p = (EntityPlayerMP) sender;
            PlayerVeinState st = ServerState.get(p);
            if (key.equals("blocklimit")) st.blockLimit = EnumUtil.clamp(v, 1, 1024);
            else if (key.equals("jumplimit")) st.jumpLimit = EnumUtil.clamp(v, 0, 4);
            else st.searchRadius = EnumUtil.clamp(v, 1, 64);
            NetworkHandler.CHANNEL.sendTo(new PacketPlayerPrefs(st.blockLimit, st.jumpLimit, st.searchRadius), p);
            ServerSettings s = ServerConfig.get();
            VeinParams e = VeinParams.build(
                st.blockLimit,
                st.jumpLimit,
                st.searchRadius,
                st.matchMode,
                st.shapeMode,
                s,
                s.opBypassLimits && AdminUtil.isServerAdmin(p));
            msg(
                sender,
                "\u00a7a[VeinNH] Preference updated. Effective: blockLimit=" + e.blockLimit
                    + " jumpLimit="
                    + e.jumpLimit
                    + " searchRadius="
                    + e.searchRadius);
        } else {
            if (!AdminUtil.isAdmin(sender)) throw new CommandException("You need to be an operator.");
            String err = ServerConfig.setByName(
                "default" + (key.equals("blocklimit") ? "BlockLimit"
                    : key.equals("jumplimit") ? "JumpLimit" : "SearchRadius"),
                String.valueOf(v));
            if (err != null) throw new CommandException(err);
            NetworkHandler.broadcastPolicy();
            msg(sender, "\u00a7a[VeinNH] Server default " + args[1] + " set.");
        }
    }

    private void server(ICommandSender sender, String[] args) {
        requireAdmin(sender);
        if (args.length < 3) throw new WrongUsageException("/veinnh server <setting> <value>");
        String err = ServerConfig.setByName(args[1], args[2]);
        if (err != null) throw new CommandException(err);
        NetworkHandler.broadcastPolicy();
        msg(sender, "\u00a7a[VeinNH] " + args[1] + " = " + args[2] + " (saved)");
    }

    /** Explains how VeinNH sees the block the admin is looking at (name, tile, match key, rules, vein sizes). */
    private void debug(ICommandSender sender) {
        requireAdmin(sender);
        if (!(sender instanceof EntityPlayerMP)) throw new CommandException("Players only.");
        EntityPlayerMP p = (EntityPlayerMP) sender;
        World w = p.worldObj;
        Vec3 start = Vec3.createVectorHelper(p.posX, p.posY + 1.62D - p.yOffset, p.posZ);
        Vec3 look = p.getLookVec();
        Vec3 end = start.addVector(look.xCoord * 7.0D, look.yCoord * 7.0D, look.zCoord * 7.0D);
        MovingObjectPosition m = w.rayTraceBlocks(start, end);
        if (m == null || m.typeOfHit != MovingObjectPosition.MovingObjectType.BLOCK) {
            throw new CommandException("Look at a block within 7 blocks.");
        }
        int x = m.blockX, y = m.blockY, z = m.blockZ;
        Block b = w.getBlock(x, y, z);
        int meta = w.getBlockMetadata(x, y, z);
        TileEntity te = w.getTileEntity(x, y, z);
        ServerSettings s = ServerConfig.get();
        PlayerVeinState st = ServerState.get(p);
        boolean bypass = s.opBypassLimits && AdminUtil.isServerAdmin(p);
        msg(
            sender,
            "\u00a76[VeinNH debug] \u00a7f" + Block.blockRegistry.getNameForObject(b)
                + " meta="
                + meta
                + " class="
                + b.getClass()
                    .getName());
        msg(
            sender,
            "Tile: " + (te == null ? "none"
                : te.getClass()
                    .getName()));
        msg(
            sender,
            "Tree block (shapes skip it): " + com.veinnh.core.TreeBlocks.isTree(w, x, y, z)
                + " | material="
                + b.getMaterial()
                    .getClass()
                    .getSimpleName()
                + " isWood="
                + b.isWood(w, x, y, z)
                + " isLeaves="
                + b.isLeaves(w, x, y, z));
        OreMatcher.OreKey k = OreMatcher.keyAt(w, x, y, z);
        if (k != null) {
            msg(
                sender,
                "Key: kind=" + k.kind
                    + " material="
                    + k.material
                    + " small="
                    + k.small
                    + " isOre="
                    + k.isOre
                    + " pickId="
                    + k.pickId
                    + " tileId="
                    + k.tileId
                    + " identity="
                    + k.identity
                    + " dict="
                    + k.dict.length);
        }
        VeinParams base = VeinParams
            .build(st.blockLimit, st.jumpLimit, st.searchRadius, st.matchMode, ShapeMode.SHAPELESS, s, bypass);
        msg(
            sender,
            "hardness=" + b.getBlockHardness(w, x, y, z)
                + " blacklisted="
                + (base.blacklist != null && base.blacklist.contains(b, meta))
                + " forgeHarvest="
                + ForgeHooks.canHarvestBlock(b, p, meta)
                + " canMine(selection)="
                + BreakRules.canMine(w, p, x, y, z, base)
                + " canHarvest(tool)="
                + ToolSafety.canHarvest(p, b, meta));
        msg(
            sender,
            "Tool OK: " + ToolSafety.canContinue(p, s, p.capabilities.isCreativeMode)
                + " (durabilityLeft="
                + (p.getHeldItem() == null ? "hand" : String.valueOf(ToolSafety.remainingDurability(p.getHeldItem())))
                + ", tinkerLevel="
                + (p.getHeldItem() == null ? -1 : ToolSafety.tinkerLevel(p.getHeldItem()))
                + ")"
                + " | enabled="
                + s.enabled
                + " | your state active="
                + st.active);
        int facing = ShapeProvider.facingFromYaw(p.rotationYaw);
        StringBuilder sb = new StringBuilder(
            "Vein size (limit " + base.blockLimit + ", jump " + base.jumpLimit + ", rad " + base.searchRadius + "): ");
        for (MatchMode mm : MatchMode.values()) {
            VeinParams vp = VeinParams
                .build(st.blockLimit, st.jumpLimit, st.searchRadius, mm, ShapeMode.SHAPELESS, s, bypass);
            sb.append(mm.display)
                .append('=')
                .append(
                    VeinFinder.find(w, p, x, y, z, m.sideHit, facing, vp)
                        .size())
                .append("  ");
        }
        msg(sender, sb.toString());
    }

    private void reload(ICommandSender sender) {
        requireAdmin(sender);
        ServerConfig.reload();
        NetworkHandler.broadcastPolicy();
        msg(sender, "\u00a7a[VeinNH] veinnh-server.cfg reloaded.");
    }

    private static void requireAdmin(ICommandSender sender) {
        if (!AdminUtil.isAdmin(sender)) throw new CommandException("You need to be an operator (level 2) to do that.");
    }

    @Override
    @SuppressWarnings("rawtypes")
    public List addTabCompletionOptions(ICommandSender sender, String[] args) {
        boolean admin = AdminUtil.isAdmin(sender);
        if (args.length == 1) {
            return admin ? getListOfStringsMatchingLastWord(args, "status", "set", "server", "reload", "debug")
                : getListOfStringsMatchingLastWord(args, "status", "set");
        }
        if (args.length == 2 && args[0].equalsIgnoreCase("set"))
            return getListOfStringsMatchingLastWord(args, SET_KEYS);
        if (args.length == 2 && args[0].equalsIgnoreCase("server") && admin) {
            return getListOfStringsMatchingLastWord(args, ServerConfig.KEYS);
        }
        if (args.length == 3 && args[0].equalsIgnoreCase("server")
            && admin
            && Arrays.asList(BOOL_KEYS)
                .contains(args[1])) {
            return getListOfStringsMatchingLastWord(args, "true", "false");
        }
        return null;
    }
}
