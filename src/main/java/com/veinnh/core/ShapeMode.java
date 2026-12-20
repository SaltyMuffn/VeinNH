package com.veinnh.core;

public enum ShapeMode {

    SHAPELESS("Shapeless"),
    SMALL_TUNNEL("Small Tunnel"),
    TUNNEL_3X3("Tunnel 3x3"),
    STAIRCASE_DOWN("Staircase Down"),
    STAIRCASE_UP("Staircase Up"),
    MINING_COLUMN("Mining Column");

    public final String display;

    ShapeMode(String display) {
        this.display = display;
    }
}
