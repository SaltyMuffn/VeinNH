package com.veinnh.client.gui;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.GuiTextField;

import org.lwjgl.input.Keyboard;

import com.veinnh.client.ClientState;
import com.veinnh.config.ClientConfig;
import com.veinnh.config.ClientPolicy;
import com.veinnh.config.ServerSettings;
import com.veinnh.core.ActivationMode;
import com.veinnh.core.EnumUtil;
import com.veinnh.core.HudAnchor;
import com.veinnh.core.MatchMode;
import com.veinnh.core.ShapeMode;
import com.veinnh.network.NetworkHandler;
import com.veinnh.network.PacketRequestPolicySync;
import com.veinnh.network.PacketServerConfigUpdate;

/**
 * Tabbed settings screen. Tab 0: player settings (everyone). Tab 1: server admin settings (OP / host only);
 * the server re-validates OP status on every update, this screen only hides the controls.
 */
public class GuiVeinNHConfig extends GuiScreen {

    private static final String[] COLORS = { "FFFFFF", "FFAA00", "55FF55", "55FFFF", "FF5555", "FF55FF", "5555FF",
        "FFFF55" };
    private static final int ID_TAB_PLAYER = 900, ID_TAB_ADMIN = 901, ID_TAB_VISUAL = 902, ID_APPLY = 800,
        ID_DONE = 801;

    private final GuiScreen parent;
    private int tab;
    private final List<Row> rows = new ArrayList<Row>();
    private ServerSettings edit;
    private boolean dirty;
    private int seenPolicyVersion;
    private boolean requested;
    private String status = "";
    private int colW = 200;
    private final List<GuiTextField> fields = new ArrayList<GuiTextField>();

    public GuiVeinNHConfig(GuiScreen parent) {
        this.parent = parent;
        this.edit = ClientPolicy.settings()
            .copy();
        this.seenPolicyVersion = ClientPolicy.version();
    }

    // ---------- row model ----------

    private abstract static class Row {

        final String label;
        int x, y;

        Row(String label) {
            this.label = label;
        }

        abstract String value();

        boolean stepper() {
            return false;
        }

        void step(int dir, boolean big) {}

        void click() {}

        /** Text shown left of the number field (steppers only). */
        String caption() {
            return label;
        }

        /** Current number as text (steppers only). */
        String num() {
            return "";
        }

        /** Apply typed text (clamped); ignores unparsable input. */
        void entered(String text) {}
    }

    private interface IntGet {

        int get();
    }

    private interface IntSet {

        void set(int v);
    }

    private interface BoolGet {

        boolean get();
    }

    private interface BoolSet {

        void set(boolean v);
    }

    private Row intRow(final String label, final int min, final int max, final int step, final int bigStep,
        final IntGet g, final IntSet s, final String suffix) {
        return new Row(label) {

            @Override
            String value() {
                return label + ": " + g.get() + (suffix == null ? "" : " " + suffix);
            }

            @Override
            String caption() {
                return suffix == null ? label : label + " " + suffix;
            }

            @Override
            String num() {
                return Integer.toString(g.get());
            }

            @Override
            void entered(String text) {
                try {
                    long v = Long.parseLong(text.trim());
                    s.set(
                        EnumUtil.clamp(
                            (int) Math.max(Integer.MIN_VALUE, Math.min(Integer.MAX_VALUE, v)),
                            min,
                            Math.max(min, max)));
                } catch (NumberFormatException ignored) {
                    // keep old value
                }
            }

            @Override
            boolean stepper() {
                return true;
            }

            @Override
            void step(int dir, boolean big) {
                s.set(EnumUtil.clamp(g.get() + dir * (big ? bigStep : step), min, Math.max(min, max)));
            }
        };
    }

    private Row boolRow(final String label, final BoolGet g, final BoolSet s) {
        return new Row(label) {

            @Override
            String value() {
                return label + ": " + (g.get() ? "\u00a7aON" : "\u00a7cOFF");
            }

            @Override
            void click() {
                s.set(!g.get());
            }
        };
    }

    private Row doubleRow(final String label, final double min, final double max, final double step, final DblGet g,
        final DblSet s) {
        return new Row(label) {

            @Override
            String value() {
                return label + ": " + String.format(Locale.ROOT, "%.3f", g.get());
            }

            @Override
            String num() {
                return String.format(Locale.ROOT, "%.3f", g.get());
            }

            @Override
            void entered(String text) {
                try {
                    double v = Double.parseDouble(text.trim());
                    if (!Double.isNaN(v)) s.set(Math.max(min, Math.min(max, Math.round(v * 1000.0D) / 1000.0D)));
                } catch (NumberFormatException ignored) {
                    // keep old value
                }
            }

            @Override
            boolean stepper() {
                return true;
            }

            @Override
            void step(int dir, boolean big) {
                double v = g.get() + dir * step * (big ? 10 : 1);
                s.set(Math.max(min, Math.min(max, Math.round(v * 1000.0D) / 1000.0D)));
            }
        };
    }

    private interface DblGet {

        double get();
    }

    private interface DblSet {

        void set(double v);
    }

    private Row enumRow(final String label, final ObjGet g, final ObjSet s) {
        return new Row(label) {

            @Override
            String value() {
                return label + ": " + g.get();
            }

            @Override
            void click() {
                s.next();
            }
        };
    }

    private interface ObjGet {

        String get();
    }

    private interface ObjSet {

        void next();
    }

    // ---------- layout ----------

    @Override
    public void initGui() {
        if (!requested) {
            requested = true;
            if (mc.theWorld != null && mc.thePlayer != null && NetworkHandler.CHANNEL != null) {
                NetworkHandler.CHANNEL.sendToServer(new PacketRequestPolicySync());
            }
        }
        Keyboard.enableRepeatEvents(true);
        rebuild();
    }

    private boolean isOp() {
        return ClientPolicy.isOp();
    }

    private void rebuild() {
        buttonList.clear();
        rows.clear();
        fields.clear();
        if (tab == 1 && !isOp()) tab = 0;
        if (tab == 0) buildPlayerRows();
        else if (tab == 1) buildAdminRows();
        else buildVisualRows();

        colW = Math.max(120, Math.min(200, (width - 30) / 2));
        int perCol = (rows.size() + 1) / 2;
        int top = 52;
        int spacing = Math.max(20, Math.min(22, (height - 100) / Math.max(1, perCol)));
        int left = width / 2 - colW - 5;
        for (int i = 0; i < rows.size(); i++) {
            Row r = rows.get(i);
            int col = i / perCol, rowIdx = i % perCol;
            r.x = left + col * (colW + 10);
            r.y = top + rowIdx * spacing;
            if (r.stepper()) {
                buttonList.add(new GuiButton(2 * i, r.x, r.y, 20, 20, "-"));
                buttonList.add(new GuiButton(2 * i + 1, r.x + colW - 20, r.y, 20, 20, "+"));
                GuiTextField tf = new GuiTextField(fontRendererObj, r.x + colW - 20 - 44, r.y + 1, 42, 18);
                tf.setMaxStringLength(8);
                tf.setText(r.num());
                fields.add(tf);
            } else {
                fields.add(null);
                buttonList.add(new GuiButton(2 * i, r.x, r.y, colW, 20, r.value()));
            }
        }

        int tw = Math.min(110, (width - 20) / 3);
        int tx = width / 2 - (tw * 3 + 8) / 2;
        GuiButton tPlayer = new GuiButton(ID_TAB_PLAYER, tx, 22, tw, 20, "Player");
        tPlayer.enabled = tab != 0;
        GuiButton tVisual = new GuiButton(ID_TAB_VISUAL, tx + tw + 4, 22, tw, 20, "Visual");
        tVisual.enabled = tab != 2;
        GuiButton tAdmin = new GuiButton(
            ID_TAB_ADMIN,
            tx + 2 * (tw + 4),
            22,
            tw,
            20,
            isOp() ? "Server Admin" : "Admin (OP Required)");
        tAdmin.enabled = isOp() && tab != 1;
        buttonList.add(tPlayer);
        buttonList.add(tVisual);
        buttonList.add(tAdmin);

        int by = height - 28;
        if (tab == 1) {
            buttonList.add(new GuiButton(ID_APPLY, width / 2 - 155, by, 150, 20, "Apply / Save Server Config"));
            buttonList.add(new GuiButton(ID_DONE, width / 2 + 5, by, 150, 20, "Done"));
        } else {
            buttonList.add(new GuiButton(ID_DONE, width / 2 - 75, by, 150, 20, "Done"));
        }
    }

    private void buildPlayerRows() {
        final ServerSettings s = ClientPolicy.settings();
        final boolean bypass = ClientPolicy.isOp() && s.opBypassLimits;
        final int maxB = bypass ? 1024 : s.maxBlockLimit, maxJ = bypass ? 4 : s.maxJumpLimit,
            maxR = bypass ? 64 : s.maxSearchRadius;
        rows.add(intRow("Block Limit", 1, maxB, 1, 16, new IntGet() {

            public int get() {
                return ClientConfig.blockLimit;
            }
        }, new IntSet() {

            public void set(int v) {
                ClientConfig.blockLimit = v;
                changed();
            }
        }, "(max " + maxB + ")"));
        rows.add(intRow("Jump Limit", 0, maxJ, 1, 1, new IntGet() {

            public int get() {
                return ClientConfig.jumpLimit;
            }
        }, new IntSet() {

            public void set(int v) {
                ClientConfig.jumpLimit = v;
                changed();
            }
        }, "(max " + maxJ + ")"));
        rows.add(intRow("Search Radius", 1, maxR, 1, 8, new IntGet() {

            public int get() {
                return ClientConfig.searchRadius;
            }
        }, new IntSet() {

            public void set(int v) {
                ClientConfig.searchRadius = v;
                changed();
            }
        }, "(max " + maxR + ")"));
        rows.add(enumRow("Match Mode", new ObjGet() {

            public String get() {
                return ClientConfig.matchMode.display;
            }
        }, new ObjSet() {

            public void next() {
                ClientConfig.matchMode = EnumUtil.cycle(MatchMode.values(), ClientConfig.matchMode, 1);
                if (ClientConfig.matchMode == MatchMode.ORE_FAMILY && !s.allowOreFamilyMode) {
                    ClientConfig.matchMode = MatchMode.SAME_ORE_MATERIAL; // server forbids it
                }
                changed();
            }
        }));
        rows.add(enumRow("Shape Mode", new ObjGet() {

            public String get() {
                return ClientConfig.shapeMode.display + (s.allowShapeModes ? "" : " (server: off)");
            }
        }, new ObjSet() {

            public void next() {
                ClientConfig.shapeMode = EnumUtil.cycle(ShapeMode.values(), ClientConfig.shapeMode, 1);
                changed();
            }
        }));
        rows.add(enumRow("Activation", new ObjGet() {

            public String get() {
                return ClientConfig.activationMode.display;
            }
        }, new ObjSet() {

            public void next() {
                ClientConfig.activationMode = EnumUtil.cycle(ActivationMode.values(), ClientConfig.activationMode, 1);
                changed();
            }
        }));
    }

    private void buildVisualRows() {
        rows.add(enumRow("HUD Position", new ObjGet() {

            public String get() {
                return ClientConfig.hudAnchor.display;
            }
        }, new ObjSet() {

            public void next() {
                ClientConfig.hudAnchor = EnumUtil.cycle(HudAnchor.values(), ClientConfig.hudAnchor, 1);
            }
        }));
        rows.add(intRow("HUD Offset X", -2000, 2000, 1, 10, new IntGet() {

            public int get() {
                return ClientConfig.hudOffsetX;
            }
        }, new IntSet() {

            public void set(int v) {
                ClientConfig.hudOffsetX = v;
            }
        }, null));
        rows.add(intRow("HUD Offset Y", -2000, 2000, 1, 10, new IntGet() {

            public int get() {
                return ClientConfig.hudOffsetY;
            }
        }, new IntSet() {

            public void set(int v) {
                ClientConfig.hudOffsetY = v;
            }
        }, null));
        rows.add(doubleRow("HUD Size", 0.5D, 3.0D, 0.1D, new DblGet() {

            public double get() {
                return ClientConfig.hudScale;
            }
        }, new DblSet() {

            public void set(double v) {
                ClientConfig.hudScale = v;
            }
        }));
        rows.add(boolRow("Preview Outline", new BoolGet() {

            public boolean get() {
                return ClientConfig.showPreviewOutline;
            }
        }, new BoolSet() {

            public void set(boolean v) {
                ClientConfig.showPreviewOutline = v;
            }
        }));
        rows.add(boolRow("HUD", new BoolGet() {

            public boolean get() {
                return ClientConfig.showHud;
            }
        }, new BoolSet() {

            public void set(boolean v) {
                ClientConfig.showHud = v;
            }
        }));
        rows.add(enumRow("Outline Color", new ObjGet() {

            public String get() {
                return "#" + ClientConfig.outlineColorHex.toUpperCase(Locale.ROOT);
            }
        }, new ObjSet() {

            public void next() {
                int idx = 0;
                for (int i = 0; i < COLORS.length; i++) {
                    if (COLORS[i].equalsIgnoreCase(ClientConfig.outlineColorHex)) idx = i;
                }
                ClientConfig.outlineColorHex = COLORS[(idx + 1) % COLORS.length];
            }
        }));
        rows.add(doubleRow("Outline Alpha", 0.1D, 1.0D, 0.05D, new DblGet() {

            public double get() {
                return ClientConfig.outlineAlpha;
            }
        }, new DblSet() {

            public void set(double v) {
                ClientConfig.outlineAlpha = v;
            }
        }));
    }

    private void buildAdminRows() {
        final ServerSettings e = edit;
        rows.add(boolRow("Mod Enabled", new BoolGet() {

            public boolean get() {
                return e.enabled;
            }
        }, new BoolSet() {

            public void set(boolean v) {
                e.enabled = v;
                dirty = true;
            }
        }));
        rows.add(intRow("Max Block Limit", 1, 1024, 1, 16, new IntGet() {

            public int get() {
                return e.maxBlockLimit;
            }
        }, new IntSet() {

            public void set(int v) {
                e.maxBlockLimit = v;
                dirty = true;
            }
        }, null));
        rows.add(intRow("Max Jump Limit", 0, 4, 1, 1, new IntGet() {

            public int get() {
                return e.maxJumpLimit;
            }
        }, new IntSet() {

            public void set(int v) {
                e.maxJumpLimit = v;
                dirty = true;
            }
        }, null));
        rows.add(intRow("Max Search Radius", 1, 64, 1, 8, new IntGet() {

            public int get() {
                return e.maxSearchRadius;
            }
        }, new IntSet() {

            public void set(int v) {
                e.maxSearchRadius = v;
                dirty = true;
            }
        }, null));
        rows.add(new Row("Consume Hunger") {

            @Override
            String value() {
                return "Hunger: " + (e.consumeHunger ? "\u00a76Consuming" : "\u00a7aNo Hunger");
            }

            @Override
            void click() {
                e.consumeHunger = !e.consumeHunger;
                dirty = true;
            }
        });
        rows.add(doubleRow("Exhaustion/Block", 0.0D, 1.0D, 0.005D, new DblGet() {

            public double get() {
                return e.exhaustionPerBlock;
            }
        }, new DblSet() {

            public void set(double v) {
                e.exhaustionPerBlock = v;
                dirty = true;
            }
        }));
        rows.add(intRow("Min Hunger (0-20)", 0, 20, 1, 2, new IntGet() {

            public int get() {
                return e.minHungerLevel;
            }
        }, new IntSet() {

            public void set(int v) {
                e.minHungerLevel = v;
                dirty = true;
            }
        }, null));
        rows.add(boolRow("Allow Ore Family", new BoolGet() {

            public boolean get() {
                return e.allowOreFamilyMode;
            }
        }, new BoolSet() {

            public void set(boolean v) {
                e.allowOreFamilyMode = v;
                dirty = true;
            }
        }));
        rows.add(boolRow("Allow Shape Modes", new BoolGet() {

            public boolean get() {
                return e.allowShapeModes;
            }
        }, new BoolSet() {

            public void set(boolean v) {
                e.allowShapeModes = v;
                dirty = true;
            }
        }));
        rows.add(boolRow("Separate Small Ores", new BoolGet() {

            public boolean get() {
                return e.separateSmallOres;
            }
        }, new BoolSet() {

            public void set(boolean v) {
                e.separateSmallOres = v;
                dirty = true;
            }
        }));
        rows.add(boolRow("Consolidate Drops", new BoolGet() {

            public boolean get() {
                return e.consolidateDrops;
            }
        }, new BoolSet() {

            public void set(boolean v) {
                e.consolidateDrops = v;
                dirty = true;
            }
        }));
        rows.add(boolRow("Auto Pickup Drops", new BoolGet() {

            public boolean get() {
                return e.autoPickupDrops;
            }
        }, new BoolSet() {

            public void set(boolean v) {
                e.autoPickupDrops = v;
                dirty = true;
            }
        }));
        rows.add(boolRow("Preserve Durability", new BoolGet() {

            public boolean get() {
                return e.preserveToolDurability;
            }
        }, new BoolSet() {

            public void set(boolean v) {
                e.preserveToolDurability = v;
                dirty = true;
            }
        }));
        rows.add(intRow("Durability Reserve", 0, 1000, 1, 10, new IntGet() {

            public int get() {
                return e.durabilityReserve;
            }
        }, new IntSet() {

            public void set(int v) {
                e.durabilityReserve = v;
                dirty = true;
            }
        }, null));
        rows.add(intRow("Blocks/Tick (0=Instant)", 0, 1024, 1, 16, new IntGet() {

            public int get() {
                return e.blocksPerTick;
            }
        }, new IntSet() {

            public void set(int v) {
                e.blocksPerTick = v;
                dirty = true;
            }
        }, null));
        rows.add(boolRow("OP Bypass Limits", new BoolGet() {

            public boolean get() {
                return e.opBypassLimits;
            }
        }, new BoolSet() {

            public void set(boolean v) {
                e.opBypassLimits = v;
                dirty = true;
            }
        }));
    }

    private static void changed() {
        ClientState.settingsChanged();
    }

    // ---------- interaction ----------

    @Override
    protected void actionPerformed(GuiButton b) {
        switch (b.id) {
            case ID_TAB_PLAYER:
                tab = 0;
                rebuild();
                return;
            case ID_TAB_VISUAL:
                tab = 2;
                rebuild();
                return;
            case ID_TAB_ADMIN:
                if (isOp()) {
                    tab = 1;
                    rebuild();
                }
                return;
            case ID_DONE:
                commitAll();
                mc.displayGuiScreen(parent);
                return;
            case ID_APPLY:
                commitAll();
                if (isOp() && NetworkHandler.CHANNEL != null) {
                    edit.sanitize();
                    NetworkHandler.CHANNEL.sendToServer(new PacketServerConfigUpdate(edit.copy()));
                    dirty = false;
                    status = "Sent to server...";
                }
                return;
            default:
                break;
        }
        int i = b.id / 2;
        if (i < 0 || i >= rows.size()) return;
        Row r = rows.get(i);
        boolean big = isShiftKeyDown();
        if (r.stepper()) r.step(b.id % 2 == 0 ? -1 : 1, big);
        else r.click();
        if (tab != 1) ClientConfig.save();
        refreshButtonText();
    }

    private void refreshButtonText() {
        for (int i = 0; i < rows.size(); i++) {
            Row r = rows.get(i);
            if (r.stepper()) {
                GuiTextField tf = fields.get(i);
                if (tf != null && !tf.isFocused()) tf.setText(r.num());
                continue;
            }
            for (Object o : buttonList) {
                GuiButton gb = (GuiButton) o;
                if (gb.id == 2 * i) gb.displayString = r.value();
            }
        }
    }

    @Override
    protected void keyTyped(char c, int key) {
        int f = focusedField();
        if (f >= 0) {
            if (key == Keyboard.KEY_RETURN || key == Keyboard.KEY_NUMPADENTER || key == Keyboard.KEY_ESCAPE) {
                commit(f);
                fields.get(f)
                    .setFocused(false);
                return;
            }
            boolean ok = (c >= '0' && c <= '9') || c == '.' || c == '-' || c < 32 || c == 127;
            if (ok) {
                GuiTextField tf = fields.get(f);
                tf.textboxKeyTyped(c, key);
                rows.get(f)
                    .entered(tf.getText()); // live apply; text is normalised on commit
                if (tab != 1) ClientState.settingsChanged();
            }
            return;
        }
        if (key == Keyboard.KEY_ESCAPE) {
            mc.displayGuiScreen(parent);
        }
    }

    @Override
    protected void mouseClicked(int mx, int my, int btn) {
        int before = focusedField();
        super.mouseClicked(mx, my, btn);
        for (GuiTextField tf : fields) {
            if (tf != null) tf.mouseClicked(mx, my, btn);
        }
        int after = focusedField();
        if (before >= 0 && before != after) commit(before);
    }

    private int focusedField() {
        for (int i = 0; i < fields.size(); i++) {
            GuiTextField tf = fields.get(i);
            if (tf != null && tf.isFocused()) return i;
        }
        return -1;
    }

    private void commit(int i) {
        rows.get(i)
            .entered(
                fields.get(i)
                    .getText());
        fields.get(i)
            .setText(
                rows.get(i)
                    .num());
        if (tab != 1) {
            ClientConfig.save();
            ClientState.settingsChanged();
        }
    }

    private void commitAll() {
        int f = focusedField();
        if (f >= 0) {
            commit(f);
            fields.get(f)
                .setFocused(false);
        }
    }

    @Override
    public void updateScreen() {
        for (GuiTextField tf : fields) if (tf != null) tf.updateCursorCounter();
        if (ClientPolicy.version() != seenPolicyVersion) {
            seenPolicyVersion = ClientPolicy.version();
            if (!dirty) {
                edit = ClientPolicy.settings()
                    .copy();
                if (status.startsWith("Sent")) status = "Saved.";
            } else {
                status = "Server settings changed remotely";
            }
            rebuild();
        }
    }

    @Override
    public void onGuiClosed() {
        commitAll();
        Keyboard.enableRepeatEvents(false);
        ClientConfig.save();
        ClientState.settingsChanged(); // re-syncs to the server on the next client tick
    }

    @Override
    public boolean doesGuiPauseGame() {
        return false;
    }

    @Override
    public void drawScreen(int mx, int my, float pt) {
        drawDefaultBackground();
        drawCenteredString(fontRendererObj, "VeinNH Settings", width / 2, 8, 0xFFFFFF);
        for (int i = 0; i < rows.size(); i++) {
            Row r = rows.get(i);
            if (!r.stepper()) continue;
            String text = fontRendererObj.trimStringToWidth(r.caption(), colW - 20 - 44 - 26);
            drawString(fontRendererObj, text, r.x + 24, r.y + 6, 0xFFFFFF);
            GuiTextField tf = fields.get(i);
            if (tf != null) tf.drawTextBox();
        }
        ServerSettings s = ClientPolicy.settings();
        String foot = tab == 2 ? "Position is relative to the chosen anchor. Click a number to type it."
            : tab == 0
                ? "Click a number to type it (Enter to confirm). Server caps apply. Hunger: "
                    + (s.consumeHunger ? "Consuming" : "No Hunger")
                : (dirty ? "Unsaved changes - press Apply" : status);
        drawCenteredString(fontRendererObj, foot, width / 2, height - 42, 0xAAAAAA);
        if (!ClientPolicy.received()) {
            drawCenteredString(
                fontRendererObj,
                "\u00a7cNo server data (is VeinNH installed on the server?)",
                width / 2,
                44,
                0xFFFFFF);
        }
        super.drawScreen(mx, my, pt);
    }
}
