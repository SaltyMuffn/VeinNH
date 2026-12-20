package com.veinnh.config;

import com.veinnh.core.Blacklist;
import com.veinnh.core.EnumUtil;

import cpw.mods.fml.common.network.ByteBufUtils;
import io.netty.buffer.ByteBuf;

/** Plain data holder for every server-side setting. Also the wire format for policy sync / admin updates. */
public class ServerSettings {

    public static final int ABS_MAX_BLOCKS = 1024, ABS_MAX_JUMP = 4, ABS_MAX_RADIUS = 64;

    public boolean enabled = true;
    public int maxBlockLimit = 256, maxJumpLimit = 3, maxSearchRadius = 32;
    public int defaultBlockLimit = 64, defaultJumpLimit = 0, defaultSearchRadius = 16;
    public boolean consumeHunger = true;
    public double exhaustionPerBlock = 0.025D;
    public int minHungerLevel = 4;
    public boolean opBypassLimits = false;
    public boolean allowOreFamilyMode = true, allowShapeModes = true, allowBareHand = false;
    public boolean consolidateDrops = true, autoPickupDrops = false;
    public boolean preserveToolDurability = true;
    public int durabilityReserve = 2;
    public boolean separateSmallOres = true;
    public String[] blockBlacklist = new String[0];
    public int maxScannedNodes = 16384;
    public int blocksPerTick = 0;

    private transient volatile Blacklist compiled;

    public Blacklist getBlacklist() {
        Blacklist b = compiled;
        if (b == null) {
            b = Blacklist.parse(blockBlacklist);
            compiled = b;
        }
        return b;
    }

    public void setBlacklist(String[] entries) {
        this.blockBlacklist = entries == null ? new String[0] : entries;
        this.compiled = null;
    }

    public ServerSettings copy() {
        ServerSettings s = new ServerSettings();
        s.copyFrom(this);
        return s;
    }

    public void copyFrom(ServerSettings o) {
        enabled = o.enabled;
        maxBlockLimit = o.maxBlockLimit;
        maxJumpLimit = o.maxJumpLimit;
        maxSearchRadius = o.maxSearchRadius;
        defaultBlockLimit = o.defaultBlockLimit;
        defaultJumpLimit = o.defaultJumpLimit;
        defaultSearchRadius = o.defaultSearchRadius;
        consumeHunger = o.consumeHunger;
        exhaustionPerBlock = o.exhaustionPerBlock;
        minHungerLevel = o.minHungerLevel;
        opBypassLimits = o.opBypassLimits;
        allowOreFamilyMode = o.allowOreFamilyMode;
        allowShapeModes = o.allowShapeModes;
        allowBareHand = o.allowBareHand;
        consolidateDrops = o.consolidateDrops;
        autoPickupDrops = o.autoPickupDrops;
        preserveToolDurability = o.preserveToolDurability;
        durabilityReserve = o.durabilityReserve;
        separateSmallOres = o.separateSmallOres;
        setBlacklist(o.blockBlacklist == null ? null : o.blockBlacklist.clone());
        maxScannedNodes = o.maxScannedNodes;
        blocksPerTick = o.blocksPerTick;
    }

    /** Clamps every value into its legal range. Must be called on anything loaded from disk or the network. */
    public void sanitize() {
        maxBlockLimit = EnumUtil.clamp(maxBlockLimit, 1, ABS_MAX_BLOCKS);
        maxJumpLimit = EnumUtil.clamp(maxJumpLimit, 0, ABS_MAX_JUMP);
        maxSearchRadius = EnumUtil.clamp(maxSearchRadius, 1, ABS_MAX_RADIUS);
        defaultBlockLimit = EnumUtil.clamp(defaultBlockLimit, 1, maxBlockLimit);
        defaultJumpLimit = EnumUtil.clamp(defaultJumpLimit, 0, maxJumpLimit);
        defaultSearchRadius = EnumUtil.clamp(defaultSearchRadius, 1, maxSearchRadius);
        if (Double.isNaN(exhaustionPerBlock)) exhaustionPerBlock = 0.025D;
        exhaustionPerBlock = Math.max(0.0D, Math.min(1.0D, Math.round(exhaustionPerBlock * 1000000.0D) / 1000000.0D));
        minHungerLevel = EnumUtil.clamp(minHungerLevel, 0, 20);
        durabilityReserve = EnumUtil.clamp(durabilityReserve, 0, 10000);
        maxScannedNodes = EnumUtil.clamp(maxScannedNodes, 256, 1000000);
        blocksPerTick = EnumUtil.clamp(blocksPerTick, 0, 1024);
        if (blockBlacklist == null) setBlacklist(null);
    }

    public void write(ByteBuf b) {
        b.writeBoolean(enabled);
        b.writeInt(maxBlockLimit);
        b.writeInt(maxJumpLimit);
        b.writeInt(maxSearchRadius);
        b.writeInt(defaultBlockLimit);
        b.writeInt(defaultJumpLimit);
        b.writeInt(defaultSearchRadius);
        b.writeBoolean(consumeHunger);
        b.writeDouble(exhaustionPerBlock);
        b.writeInt(minHungerLevel);
        b.writeBoolean(opBypassLimits);
        b.writeBoolean(allowOreFamilyMode);
        b.writeBoolean(allowShapeModes);
        b.writeBoolean(allowBareHand);
        b.writeBoolean(consolidateDrops);
        b.writeBoolean(autoPickupDrops);
        b.writeBoolean(preserveToolDurability);
        b.writeInt(durabilityReserve);
        b.writeBoolean(separateSmallOres);
        b.writeInt(maxScannedNodes);
        b.writeInt(blocksPerTick);
        String[] bl = blockBlacklist == null ? new String[0] : blockBlacklist;
        b.writeShort(bl.length);
        for (String s : bl) ByteBufUtils.writeUTF8String(b, s);
    }

    public static ServerSettings read(ByteBuf b) {
        ServerSettings s = new ServerSettings();
        s.enabled = b.readBoolean();
        s.maxBlockLimit = b.readInt();
        s.maxJumpLimit = b.readInt();
        s.maxSearchRadius = b.readInt();
        s.defaultBlockLimit = b.readInt();
        s.defaultJumpLimit = b.readInt();
        s.defaultSearchRadius = b.readInt();
        s.consumeHunger = b.readBoolean();
        s.exhaustionPerBlock = b.readDouble();
        s.minHungerLevel = b.readInt();
        s.opBypassLimits = b.readBoolean();
        s.allowOreFamilyMode = b.readBoolean();
        s.allowShapeModes = b.readBoolean();
        s.allowBareHand = b.readBoolean();
        s.consolidateDrops = b.readBoolean();
        s.autoPickupDrops = b.readBoolean();
        s.preserveToolDurability = b.readBoolean();
        s.durabilityReserve = b.readInt();
        s.separateSmallOres = b.readBoolean();
        s.maxScannedNodes = b.readInt();
        s.blocksPerTick = b.readInt();
        int n = Math.min(b.readUnsignedShort(), 512);
        String[] bl = new String[n];
        for (int i = 0; i < n; i++) {
            String e = ByteBufUtils.readUTF8String(b);
            bl[i] = e.length() > 200 ? e.substring(0, 200) : e;
        }
        s.setBlacklist(bl);
        s.sanitize();
        return s;
    }
}
