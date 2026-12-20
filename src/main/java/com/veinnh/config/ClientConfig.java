package com.veinnh.config;

import java.io.File;

import net.minecraftforge.common.config.Configuration;
import net.minecraftforge.common.config.Property;

import com.veinnh.core.ActivationMode;
import com.veinnh.core.EnumUtil;
import com.veinnh.core.HudAnchor;
import com.veinnh.core.MatchMode;
import com.veinnh.core.ShapeMode;

/** config/veinnh-client.cfg */
public final class ClientConfig {

    private static final String CAT = "client";
    private static Configuration cfg;

    public static int blockLimit = 64, jumpLimit = 0, searchRadius = 16;
    public static ActivationMode activationMode = ActivationMode.HOLD;
    public static MatchMode matchMode = MatchMode.SAME_ORE_MATERIAL;
    public static ShapeMode shapeMode = ShapeMode.SHAPELESS;
    public static boolean showPreviewOutline = true;
    public static String outlineColorHex = "FFFFFF";
    public static double outlineAlpha = 0.8D;
    public static boolean showHud = true;
    public static HudAnchor hudAnchor = HudAnchor.CROSSHAIR;
    public static int hudOffsetX = 0, hudOffsetY = 0;
    public static double hudScale = 1.0D;

    private ClientConfig() {}

    public static synchronized void init(File f) {
        cfg = new Configuration(f);
        cfg.load();
        sync(false);
        sync(true);
        cfg.save();
    }

    public static synchronized void save() {
        if (cfg == null) return;
        sync(true);
        cfg.save();
    }

    public static int outlineColor() {
        try {
            return Integer.parseInt(
                outlineColorHex.replace("#", "")
                    .trim(),
                16) & 0xFFFFFF;
        } catch (NumberFormatException e) {
            return 0xFFFFFF;
        }
    }

    private static void sync(boolean w) {
        blockLimit = EnumUtil
            .clamp(i("blockLimit", blockLimit, w, "Max blocks per task (1-1024, clamped by the server)."), 1, 1024);
        jumpLimit = EnumUtil
            .clamp(i("jumpLimit", jumpLimit, w, "Gap jump distance (0-4, clamped by the server)."), 0, 4);
        searchRadius = EnumUtil.clamp(
            i("searchRadius", searchRadius, w, "Max Chebyshev radius from origin (1-64, clamped by the server)."),
            1,
            64);
        activationMode = EnumUtil.parse(
            ActivationMode.values(),
            s("activationMode", activationMode.name(), w, "HOLD or TOGGLE"),
            ActivationMode.HOLD);
        matchMode = EnumUtil.parse(
            MatchMode.values(),
            s("matchMode", matchMode.name(), w, "SAME_ORE_MATERIAL, STRICT or ORE_FAMILY"),
            MatchMode.SAME_ORE_MATERIAL);
        shapeMode = EnumUtil.parse(
            ShapeMode.values(),
            s(
                "shapeMode",
                shapeMode.name(),
                w,
                "SHAPELESS, SMALL_TUNNEL, TUNNEL_3X3, STAIRCASE_UP, STAIRCASE_DOWN, MINING_COLUMN"),
            ShapeMode.SHAPELESS);
        showPreviewOutline = b(
            "showPreviewOutline",
            showPreviewOutline,
            w,
            "Draw wireframe preview of the selected blocks.");
        outlineColorHex = s("outlineColorHex", outlineColorHex, w, "Outline colour as RRGGBB hex.");
        outlineAlpha = Math
            .max(0.05D, Math.min(1.0D, d("outlineAlpha", outlineAlpha, w, "Outline opacity (0.05-1.0).")));
        showHud = b("showHud", showHud, w, "Show the VeinNH status HUD while active.");
        hudAnchor = EnumUtil.parse(
            HudAnchor.values(),
            s(
                "hudAnchor",
                hudAnchor.name(),
                w,
                "HUD position: CROSSHAIR, TOP_LEFT, TOP_CENTER, TOP_RIGHT, BOTTOM_LEFT, BOTTOM_CENTER, BOTTOM_RIGHT"),
            HudAnchor.CROSSHAIR);
        hudOffsetX = EnumUtil
            .clamp(i("hudOffsetX", hudOffsetX, w, "HUD horizontal offset in pixels from the anchor."), -2000, 2000);
        hudOffsetY = EnumUtil
            .clamp(i("hudOffsetY", hudOffsetY, w, "HUD vertical offset in pixels from the anchor."), -2000, 2000);
        hudScale = Math.max(0.5D, Math.min(3.0D, d("hudScale", hudScale, w, "HUD size multiplier (0.5-3.0).")));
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

    private static String s(String n, String cur, boolean w, String c) {
        Property p = cfg.get(CAT, n, cur, c);
        if (w) {
            p.set(cur);
            return cur;
        }
        return p.getString();
    }
}
