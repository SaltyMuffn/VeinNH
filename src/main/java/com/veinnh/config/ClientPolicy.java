package com.veinnh.config;

/** Client-side mirror of the server's rules, filled by PacketServerPolicySync. No Minecraft client classes here. */
public final class ClientPolicy {

    private static volatile ServerSettings settings = new ServerSettings();
    private static volatile boolean op;
    private static volatile boolean received;
    private static volatile int version;

    private ClientPolicy() {}

    public static ServerSettings settings() {
        return settings;
    }

    public static boolean isOp() {
        return op;
    }

    public static boolean received() {
        return received;
    }

    public static int version() {
        return version;
    }

    public static void update(boolean isOp, ServerSettings s) {
        settings = s;
        op = isOp;
        received = true;
        version++;
    }

    public static void reset() {
        settings = new ServerSettings();
        op = false;
        received = false;
        version++;
    }
}
