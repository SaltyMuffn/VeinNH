package com.veinnh.config;

import java.io.File;
import java.util.Locale;

import net.minecraftforge.common.config.Configuration;
import net.minecraftforge.common.config.Property;

/** Owns config/veinnh-server.cfg and the live {@link ServerSettings} instance. */
public final class ServerConfig {

    private static final String CAT = "general";
    private static final ServerSettings S = new ServerSettings();
    private static File file;
    private static Configuration cfg;

    public static final String[] KEYS = { "enabled", "maxBlockLimit", "maxJumpLimit", "maxSearchRadius",
        "consumeHunger", "exhaustionPerBlock", "minHungerLevel", "allowOreFamilyMode", "allowShapeModes",
        "allowBareHand", "consolidateDrops", "autoPickupDrops", "preserveToolDurability", "durabilityReserve",
        "separateSmallOres", "maxScannedNodes", "blocksPerTick", "opBypassLimits" };

    private ServerConfig() {}

    /** Live settings. Mutate only through {@link #apply} / {@link #setByName} so values are clamped and persisted. */
    public static ServerSettings get() {
        return S;
    }

    public static synchronized void init(File f) {
        file = f;
        reload();
    }

    public static synchronized void reload() {
        cfg = new Configuration(file);
        cfg.load();
        S.copyFrom(new ServerSettings());
        sync(false);
        S.sanitize();
        sync(true);
        cfg.save();
    }

    public static synchronized void save() {
        if (cfg == null) return;
        sync(true);
        cfg.save();
    }

    public static synchronized void apply(ServerSettings in) {
        ServerSettings c = in.copy();
        c.sanitize();
        S.copyFrom(c);
        save();
    }

    /** @return null on success, otherwise an error message. Persists on success. */
    public static synchronized String setByName(String key, String value) {
        ServerSettings c = S.copy();
        try {
            switch (key.toLowerCase(Locale.ROOT)) {
                case "enabled":
                    c.enabled = bool(value);
                    break;
                case "maxblocklimit":
                    c.maxBlockLimit = Integer.parseInt(value);
                    break;
                case "maxjumplimit":
                    c.maxJumpLimit = Integer.parseInt(value);
                    break;
                case "maxsearchradius":
                    c.maxSearchRadius = Integer.parseInt(value);
                    break;
                case "consumehunger":
                    c.consumeHunger = bool(value);
                    break;
                case "exhaustionperblock":
                    c.exhaustionPerBlock = Double.parseDouble(value);
                    break;
                case "minhungerlevel":
                    c.minHungerLevel = Integer.parseInt(value);
                    break;
                case "alloworefamilymode":
                    c.allowOreFamilyMode = bool(value);
                    break;
                case "allowshapemodes":
                    c.allowShapeModes = bool(value);
                    break;
                case "allowbarehand":
                    c.allowBareHand = bool(value);
                    break;
                case "consolidatedrops":
                    c.consolidateDrops = bool(value);
                    break;
                case "autopickupdrops":
                    c.autoPickupDrops = bool(value);
                    break;
                case "preservetooldurability":
                    c.preserveToolDurability = bool(value);
                    break;
                case "durabilityreserve":
                    c.durabilityReserve = Integer.parseInt(value);
                    break;
                case "separatesmallores":
                    c.separateSmallOres = bool(value);
                    break;
                case "maxscannednodes":
                    c.maxScannedNodes = Integer.parseInt(value);
                    break;
                case "blockspertick":
                    c.blocksPerTick = Integer.parseInt(value);
                    break;
                case "opbypasslimits":
                    c.opBypassLimits = bool(value);
                    break;
                case "defaultblocklimit":
                    c.defaultBlockLimit = Integer.parseInt(value);
                    break;
                case "defaultjumplimit":
                    c.defaultJumpLimit = Integer.parseInt(value);
                    break;
                case "defaultsearchradius":
                    c.defaultSearchRadius = Integer.parseInt(value);
                    break;
                default:
                    return "Unknown setting: " + key;
            }
        } catch (NumberFormatException e) {
            return "Invalid number: " + value;
        } catch (IllegalArgumentException e) {
            return e.getMessage();
        }
        apply(c);
        return null;
    }

    private static boolean bool(String v) {
        if ("true".equalsIgnoreCase(v) || "on".equalsIgnoreCase(v)) return true;
        if ("false".equalsIgnoreCase(v) || "off".equalsIgnoreCase(v)) return false;
        throw new IllegalArgumentException("Expected true/false, got: " + v);
    }

    // ---- read/write in one place so keys, defaults and comments cannot drift apart ----

    private static void sync(boolean w) {
        S.enabled = b("enabled", S.enabled, w, "Master switch for VeinNH.");
        S.maxBlockLimit = i("maxBlockLimit", S.maxBlockLimit, w, "Hard cap for blocks per task (1-1024).");
        S.maxJumpLimit = i("maxJumpLimit", S.maxJumpLimit, w, "Hard cap for jump limit (0-4).");
        S.maxSearchRadius = i("maxSearchRadius", S.maxSearchRadius, w, "Hard cap for search radius (1-64).");
        S.defaultBlockLimit = i("defaultBlockLimit", S.defaultBlockLimit, w, "Default block limit for new players.");
        S.defaultJumpLimit = i("defaultJumpLimit", S.defaultJumpLimit, w, "Default jump limit for new players.");
        S.defaultSearchRadius = i(
            "defaultSearchRadius",
            S.defaultSearchRadius,
            w,
            "Default search radius for new players.");
        S.consumeHunger = b(
            "consumeHunger",
            S.consumeHunger,
            w,
            "true = veinmining costs hunger; false = no hunger cost and no hunger floor.");
        S.exhaustionPerBlock = d(
            "exhaustionPerBlock",
            S.exhaustionPerBlock,
            w,
            "Food exhaustion added per extra block mined (0.0-1.0).");
        S.minHungerLevel = i(
            "minHungerLevel",
            S.minHungerLevel,
            w,
            "Stop veinmining at/below this food level (0-20, 2 = one drumstick).");
        S.opBypassLimits = b(
            "opBypassLimits",
            S.opBypassLimits,
            w,
            "Server admins are not clamped by the hard caps and skip hunger cost.");
        S.allowOreFamilyMode = b("allowOreFamilyMode", S.allowOreFamilyMode, w, "Allow ORE_FAMILY match mode.");
        S.allowShapeModes = b("allowShapeModes", S.allowShapeModes, w, "Allow tunnel/staircase/column shapes.");
        S.allowBareHand = b("allowBareHand", S.allowBareHand, w, "Allow veinmining with an empty hand.");
        S.consolidateDrops = b(
            "consolidateDrops",
            S.consolidateDrops,
            w,
            "Merge drops and XP and spawn them at the origin block.");
        S.autoPickupDrops = b(
            "autoPickupDrops",
            S.autoPickupDrops,
            w,
            "Put drops straight into the player's inventory (overflow drops at origin).");
        S.preserveToolDurability = b(
            "preserveToolDurability",
            S.preserveToolDurability,
            w,
            "Stop before the tool drops to durabilityReserve.");
        S.durabilityReserve = i(
            "durabilityReserve",
            S.durabilityReserve,
            w,
            "Durability points left on the tool when veinmining stops.");
        S.separateSmallOres = b(
            "separateSmallOres",
            S.separateSmallOres,
            w,
            "GregTech small ores do not match normal ores of the same material.");
        S.maxScannedNodes = i("maxScannedNodes", S.maxScannedNodes, w, "Safety cap on positions inspected per search.");
        S.blocksPerTick = i(
            "blocksPerTick",
            S.blocksPerTick,
            w,
            "0 = break everything instantly; >0 = spread over ticks.");
        S.setBlacklist(
            sa(
                "blockBlacklist",
                S.blockBlacklist,
                w,
                "Entries: modid:blockname, modid:blockname@meta, ore:oreDictName"));
    }

    private static boolean b(String n, boolean cur, boolean w, String c) {
        Property p = cfg.get(CAT, n, cur, c);
        if (w) {
            p.set(cur);
            return cur;
        }
        return p.getBoolean(cur);
    }

    private static int i(String n, int cur, boolean w, String c) {
        Property p = cfg.get(CAT, n, cur, c);
        if (w) {
            p.set(cur);
            return cur;
        }
        return p.getInt(cur);
    }

    private static double d(String n, double cur, boolean w, String c) {
        Property p = cfg.get(CAT, n, cur, c);
        if (w) {
            p.set(cur);
            return cur;
        }
        return p.getDouble(cur);
    }

    private static String[] sa(String n, String[] cur, boolean w, String c) {
        Property p = cfg.get(CAT, n, cur, c);
        if (w) {
            p.set(cur);
            return cur;
        }
        return p.getStringList();
    }
}
