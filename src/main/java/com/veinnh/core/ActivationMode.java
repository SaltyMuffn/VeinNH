package com.veinnh.core;

public enum ActivationMode {

    HOLD("Hold"),
    TOGGLE("Toggle");

    public final String display;

    ActivationMode(String display) {
        this.display = display;
    }
}
