package com.veinnh.core;

/** Where the VeinNH status popup is anchored on screen. */
public enum HudAnchor {

    CROSSHAIR("Next to Crosshair"),
    TOP_LEFT("Top Left"),
    TOP_CENTER("Top Center"),
    TOP_RIGHT("Top Right"),
    BOTTOM_LEFT("Bottom Left"),
    BOTTOM_CENTER("Bottom Center"),
    BOTTOM_RIGHT("Bottom Right");

    public final String display;

    HudAnchor(String display) {
        this.display = display;
    }
}
