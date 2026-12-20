package com.veinnh.server;

import com.veinnh.core.MatchMode;
import com.veinnh.core.ShapeMode;

public final class PlayerVeinState {

    public volatile boolean active;
    public volatile int blockLimit, jumpLimit, searchRadius;
    public volatile MatchMode matchMode = MatchMode.SAME_ORE_MATERIAL;
    public volatile ShapeMode shapeMode = ShapeMode.SHAPELESS;
}
