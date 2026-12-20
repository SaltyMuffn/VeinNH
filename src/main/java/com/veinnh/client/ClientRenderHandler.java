package com.veinnh.client;

import java.util.List;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraftforge.client.event.MouseEvent;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.client.event.RenderWorldLastEvent;

import org.lwjgl.opengl.GL11;

import com.veinnh.config.ClientConfig;
import com.veinnh.config.ClientPolicy;
import com.veinnh.config.ServerSettings;
import com.veinnh.core.BlockCoord;
import com.veinnh.core.VeinParams;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;

/** Forge-bus client rendering: wireframe preview, HUD, Shift+wheel shape cycling. */
public class ClientRenderHandler {

    private static final double EXPAND = 0.003D;

    @SubscribeEvent
    public void onMouse(MouseEvent e) {
        if (e.dwheel == 0 || !ClientState.active) return;
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.thePlayer == null || mc.currentScreen != null || !mc.thePlayer.isSneaking()) return;
        if (!ClientPolicy.settings().allowShapeModes) return;
        ClientHandler.cycleShape(e.dwheel > 0 ? -1 : 1);
        e.setCanceled(true); // do not scroll the hotbar
    }

    @SubscribeEvent
    public void onRenderWorld(RenderWorldLastEvent e) {
        List<BlockCoord> blocks = ClientState.preview;
        if (!ClientState.active || !ClientConfig.showPreviewOutline || blocks.isEmpty()) return;

        int rgb = ClientConfig.outlineColor();
        int r = (rgb >> 16) & 255, g = (rgb >> 8) & 255, b = rgb & 255;
        int alpha = (int) (ClientConfig.outlineAlpha * 255.0D);

        GL11.glPushAttrib(GL11.GL_ENABLE_BIT | GL11.GL_LINE_BIT | GL11.GL_COLOR_BUFFER_BIT | GL11.GL_DEPTH_BUFFER_BIT);
        GL11.glPushMatrix();
        try {
            GL11.glTranslated(-RenderManager.renderPosX, -RenderManager.renderPosY, -RenderManager.renderPosZ);
            GL11.glDisable(GL11.GL_TEXTURE_2D);
            GL11.glDisable(GL11.GL_LIGHTING);
            GL11.glDisable(GL11.GL_FOG);
            GL11.glDisable(GL11.GL_CULL_FACE);
            GL11.glEnable(GL11.GL_BLEND);
            GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
            GL11.glLineWidth(2.0F);
            GL11.glDepthMask(false);

            // pass 1: normal depth-tested lines; pass 2: faint see-through lines
            GL11.glEnable(GL11.GL_DEPTH_TEST);
            drawLines(blocks, r, g, b, alpha);
            GL11.glDisable(GL11.GL_DEPTH_TEST);
            drawLines(blocks, r, g, b, Math.max(20, alpha / 4));
        } finally {
            GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
            GL11.glPopMatrix();
            GL11.glPopAttrib();
        }
    }

    private static void drawLines(List<BlockCoord> blocks, int r, int g, int b, int a) {
        Tessellator t = Tessellator.instance;
        t.startDrawing(GL11.GL_LINES);
        t.setColorRGBA(r, g, b, a);
        for (BlockCoord c : blocks) {
            double x0 = c.x - EXPAND, y0 = c.y - EXPAND, z0 = c.z - EXPAND;
            double x1 = c.x + 1 + EXPAND, y1 = c.y + 1 + EXPAND, z1 = c.z + 1 + EXPAND;
            line(t, x0, y0, z0, x1, y0, z0);
            line(t, x0, y0, z1, x1, y0, z1);
            line(t, x0, y1, z0, x1, y1, z0);
            line(t, x0, y1, z1, x1, y1, z1);
            line(t, x0, y0, z0, x0, y0, z1);
            line(t, x1, y0, z0, x1, y0, z1);
            line(t, x0, y1, z0, x0, y1, z1);
            line(t, x1, y1, z0, x1, y1, z1);
            line(t, x0, y0, z0, x0, y1, z0);
            line(t, x1, y0, z0, x1, y1, z0);
            line(t, x0, y0, z1, x0, y1, z1);
            line(t, x1, y0, z1, x1, y1, z1);
        }
        t.draw();
    }

    private static void line(Tessellator t, double x0, double y0, double z0, double x1, double y1, double z1) {
        t.addVertex(x0, y0, z0);
        t.addVertex(x1, y1, z1);
    }

    @SubscribeEvent
    public void onOverlay(RenderGameOverlayEvent.Post e) {
        if (e.type != RenderGameOverlayEvent.ElementType.ALL) return;
        if (!ClientState.active || !ClientConfig.showHud) return;
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.gameSettings.showDebugInfo || mc.thePlayer == null) return;

        ServerSettings s = ClientPolicy.settings();
        VeinParams p = ClientState.previewParams != null ? ClientState.previewParams : ClientState.effectiveParams();
        int selected = ClientState.preview.size();
        FontRenderer fr = mc.fontRenderer;
        ScaledResolution res = e.resolution;

        String l1 = "\u00a7bVeinNH \u00a7a[ON]\u00a7r  " + p.shape.display + " | " + p.match.display;
        String l2 = "Selected: " + selected
            + " / "
            + p.blockLimit
            + "  (Jump: "
            + p.jumpLimit
            + " | Rad: "
            + p.searchRadius
            + ")";
        String l3 = !ClientPolicy.received() ? "\u00a7cNo server data"
            : !s.enabled ? "\u00a7cDisabled by server"
                : s.consumeHunger ? "\u00a76Hunger: " + s.exhaustionPerBlock + "/block" : "\u00a7aNo Hunger";

        float scale = (float) ClientConfig.hudScale;
        int textW = Math.max(fr.getStringWidth(l1), Math.max(fr.getStringWidth(l2), fr.getStringWidth(l3)));
        int boxW = Math.round(textW * scale), boxH = Math.round(30 * scale);
        int sw = res.getScaledWidth(), sh = res.getScaledHeight();
        int margin = 4, bottomMargin = 42; // keep clear of hotbar / status bars
        int x, y;
        switch (ClientConfig.hudAnchor) {
            case TOP_LEFT:
                x = margin;
                y = margin;
                break;
            case TOP_CENTER:
                x = (sw - boxW) / 2;
                y = margin;
                break;
            case TOP_RIGHT:
                x = sw - boxW - margin;
                y = margin;
                break;
            case BOTTOM_LEFT:
                x = margin;
                y = sh - boxH - bottomMargin;
                break;
            case BOTTOM_CENTER:
                x = (sw - boxW) / 2;
                y = sh - boxH - bottomMargin;
                break;
            case BOTTOM_RIGHT:
                x = sw - boxW - margin;
                y = sh - boxH - bottomMargin;
                break;
            case CROSSHAIR:
            default:
                x = sw / 2 + 12;
                y = sh / 2 - Math.round(14 * scale);
                break;
        }
        x += ClientConfig.hudOffsetX;
        y += ClientConfig.hudOffsetY;

        GL11.glPushMatrix();
        try {
            GL11.glTranslatef(x, y, 0.0F);
            GL11.glScalef(scale, scale, 1.0F);
            fr.drawStringWithShadow(l1, 0, 0, 0xFFFFFF);
            fr.drawStringWithShadow(l2, 0, 10, 0xDDDDDD);
            fr.drawStringWithShadow(l3, 0, 20, 0xFFFFFF);
        } finally {
            GL11.glPopMatrix();
        }
        GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
    }
}
