package com.veinnh.core;

public enum MatchMode {

    SAME_ORE_MATERIAL("Same Ore"),
    STRICT("Strict"),
    ORE_FAMILY("Ore Family");

    public final String display;

    MatchMode(String display) {
        this.display = display;
    }
}
