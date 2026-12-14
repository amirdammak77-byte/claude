package com.amir.trade.client;

import com.amir.trade.ModAttachments;
import com.amir.trade.TradeMod;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.text.NumberFormat;
import java.util.Locale;

/**
 * HUD like in the video: an emerald icon + your emerald count right above the food bar,
 * and a big green "+1754 (emerald)" popup next to the crosshair whenever you earn emeralds.
 */
public class TradeClient implements ClientModInitializer {
    private static final ItemStack EMERALD = new ItemStack(Items.EMERALD);
    private static int lastEp = -1;
    private static int popupAmount = 0;
    private static int popupTicks = 0;
    private static final int POPUP_TIME = 40;

    @Override
    public void onInitializeClient() {
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            if (mc.player == null) { lastEp = -1; return; }
            int ep = ModAttachments.getEp(mc.player);
            if (lastEp >= 0 && ep > lastEp) {
                popupAmount = popupTicks > 0 ? popupAmount + (ep - lastEp) : (ep - lastEp);
                popupTicks = POPUP_TIME;
            }
            lastEp = ep;
            if (popupTicks > 0) popupTicks--;
        });

        HudElementRegistry.attachElementAfter(VanillaHudElements.FOOD_BAR, TradeMod.id("emeralds"), TradeClient::render);
    }

    private static String fmt(long n) { return NumberFormat.getIntegerInstance(Locale.US).format(n); }

    private static void render(GuiGraphics g, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.options.hideGui) return;
        Font font = mc.font;
        int w = g.guiWidth();
        int h = g.guiHeight();
        int ep = ModAttachments.getEp(mc.player);

        // counter above the hunger bar (right side of the hotbar), like the video
        String text = fmt(ep);
        int x = w / 2 + 91 - font.width(text) - 11;
        int y = h - 49;
        g.pose().pushMatrix();
        g.pose().translate(x, y - 1);
        g.pose().scale(0.6f, 0.6f);
        g.renderItem(EMERALD, 0, 0);
        g.pose().popMatrix();
        g.drawString(font, text, x + 11, y, 0xFF55FF55, true);

        // big "+N" popup next to the crosshair
        if (popupTicks > 0) {
            float age = (POPUP_TIME - popupTicks) / (float) POPUP_TIME;
            int alpha = (int) (255 * Math.min(1f, (1f - age) * 2f));
            if (alpha < 8) return;
            String pop = "+" + fmt(popupAmount);
            float scale = 2.0f;
            int px = w / 2 + 20;
            int py = (int) (h / 2 - 10 - age * 20);
            g.pose().pushMatrix();
            g.pose().translate(px, py);
            g.pose().scale(scale, scale);
            g.drawString(font, pop, 0, 0, (alpha << 24) | 0x55FF55, true);
            g.pose().popMatrix();
            g.pose().pushMatrix();
            g.pose().translate(px + font.width(pop) * scale + 2, py - 4);
            g.pose().scale(1.5f, 1.5f);
            g.renderItem(EMERALD, 0, 0);
            g.pose().popMatrix();
        }
    }
}
