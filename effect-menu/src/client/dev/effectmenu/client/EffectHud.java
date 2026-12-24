package dev.effectmenu.client;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.Hud;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.effect.MobEffectInstance;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Optional on-screen list of your active effects, set up on the Look page. Separate from Minecraft's own icons. */
public final class EffectHud {
    public static final String[] CORNERS = {"Top left", "Top right", "Bottom left", "Bottom right"};
    public static final String[] SIZES = {"Small", "Normal", "Large"};
    public static final String[] COLORS = {"White", "Yellow", "Aqua", "Green", "Gray", "By type"};
    private static final int[] COLOR_VALUES = {0xFFFFFFFF, 0xFFFFFF55, 0xFF55FFFF, 0xFF55FF55, 0xFFAAAAAA, 0};

    private EffectHud() {}

    public static int iconPx() { return new int[]{10, 18, 24}[Math.floorMod(Config.get().hudIconSize, 3)]; }

    public static void render(GuiGraphicsExtractor g, DeltaTracker delta) {
        Config c = Config.get();
        Minecraft mc = Minecraft.getInstance();
        if (!c.hudEnabled || mc.player == null) return;
        List<MobEffectInstance> list = new ArrayList<>();
        for (MobEffectInstance i : mc.player.getActiveEffects()) {
            String id = BuiltInRegistries.MOB_EFFECT.getKey(i.getEffect().value()).toString();
            if (!c.hudHidden.contains(id)) list.add(i);
        }
        if (list.isEmpty()) return;
        list.sort(Comparator.comparingInt((MobEffectInstance i) -> i.isInfiniteDuration() ? Integer.MAX_VALUE : i.getDuration()));
        draw(g, list, mc.font, g.guiWidth(), g.guiHeight());
    }

    static String label(MobEffectInstance i) {
        Config c = Config.get();
        StringBuilder sb = new StringBuilder(i.getEffect().value().getDisplayName().getString());
        if (c.hudShowLevel && i.getAmplifier() > 0) sb.append(' ').append(Spec.roman(i.getAmplifier() + 1));
        if (c.hudShowTime) sb.append(' ').append(time(i));
        return sb.toString();
    }

    public static String time(MobEffectInstance i) {
        if (i.isInfiniteDuration()) return "\u221e";
        int s = i.getDuration() / 20;
        return s >= 3600 ? (s / 3600) + ":" + String.format("%02d:%02d", s % 3600 / 60, s % 60) : (s / 60) + ":" + String.format("%02d", s % 60);
    }

    static void draw(GuiGraphicsExtractor g, List<MobEffectInstance> list, net.minecraft.client.gui.Font font, int sw, int sh) {
        Config c = Config.get();
        int icon = iconPx();
        int gap = 2;
        int lineH = Math.max(icon, 9) + gap;
        int[] widths = new int[list.size()];
        int totalW = 0, maxW = 0;
        for (int k = 0; k < list.size(); k++) {
            widths[k] = icon + 3 + font.width(label(list.get(k)));
            totalW += widths[k] + 6;
            maxW = Math.max(maxW, widths[k]);
        }
        int boxW = c.hudVertical ? maxW : totalW, boxH = c.hudVertical ? list.size() * lineH : lineH;
        int corner = Math.floorMod(c.hudCorner, 4);
        int x0 = (corner == 0 || corner == 2) ? c.hudX : sw - c.hudX - boxW;
        int y0 = (corner == 0 || corner == 1) ? c.hudY : sh - c.hudY - boxH;
        drawAt(g, list, font, x0, y0);
    }

    static void drawAt(GuiGraphicsExtractor g, List<MobEffectInstance> list, net.minecraft.client.gui.Font font, int x0, int y0) {
        Config c = Config.get();
        int icon = iconPx();
        int lineH = Math.max(icon, 9) + 2;
        int[] widths = new int[list.size()];
        for (int k = 0; k < list.size(); k++) widths[k] = icon + 3 + font.width(label(list.get(k)));
        int x = x0, y = y0;
        for (int k = 0; k < list.size(); k++) {
            MobEffectInstance i = list.get(k);
            g.fill(x - 1, y - 1, x + widths[k] + 2, y + Math.max(icon, 9) + 1, 0x60000000);
            g.blitSprite(RenderPipelines.GUI_TEXTURED, Hud.getMobEffectSprite(i.getEffect()), x, y, icon, icon);
            int color = COLOR_VALUES[Math.floorMod(c.hudTextColor, COLOR_VALUES.length)];
            if (color == 0) color = Catalog.categoryColor(i.getEffect().value().getCategory());
            if (!i.isInfiniteDuration() && i.getDuration() < 200 && (i.getDuration() / 10) % 2 == 0) color = 0xFFFF5555;
            g.text(font, label(i), x + icon + 3, y + (icon - 8) / 2, color, true);
            if (c.hudVertical) y += lineH; else x += widths[k] + 6;
        }
    }
}
