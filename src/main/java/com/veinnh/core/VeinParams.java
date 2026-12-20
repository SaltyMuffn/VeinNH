package com.veinnh.core;

import com.veinnh.config.ServerSettings;

/** Fully resolved (clamped) search parameters shared by client preview and server execution. */
public final class VeinParams {

    public int blockLimit, jumpLimit, searchRadius, maxScannedNodes;
    public MatchMode match;
    public ShapeMode shape;
    public boolean separateSmallOres;
    public Blacklist blacklist;

    public static VeinParams build(int blockLimit, int jumpLimit, int searchRadius, MatchMode mm, ShapeMode sm,
        ServerSettings s, boolean bypass) {
        VeinParams p = new VeinParams();
        int capB = bypass ? ServerSettings.ABS_MAX_BLOCKS : Math.min(ServerSettings.ABS_MAX_BLOCKS, s.maxBlockLimit);
        int capJ = bypass ? ServerSettings.ABS_MAX_JUMP : Math.min(ServerSettings.ABS_MAX_JUMP, s.maxJumpLimit);
        int capR = bypass ? ServerSettings.ABS_MAX_RADIUS : Math.min(ServerSettings.ABS_MAX_RADIUS, s.maxSearchRadius);
        p.blockLimit = EnumUtil.clamp(blockLimit, 1, capB);
        p.jumpLimit = EnumUtil.clamp(jumpLimit, 0, capJ);
        p.searchRadius = EnumUtil.clamp(searchRadius, 1, capR);
        p.shape = (sm == null || !s.allowShapeModes) ? ShapeMode.SHAPELESS : sm;
        p.match = (mm == null) ? MatchMode.SAME_ORE_MATERIAL
            : (mm == MatchMode.ORE_FAMILY && !s.allowOreFamilyMode ? MatchMode.SAME_ORE_MATERIAL : mm);
        p.separateSmallOres = s.separateSmallOres;
        p.maxScannedNodes = s.maxScannedNodes;
        p.blacklist = s.getBlacklist();
        return p;
    }
}
