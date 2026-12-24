package dev.effectmenu.client;

import net.minecraft.client.gui.GuiGraphicsExtractor;

import java.util.List;

/** One-click special tools (God Mode, Super Speed...). Each tool is a list of effects you can change with Edit. */
public class ToolsScreen extends BaseScreen {
    private int x0, w, cols, tileW, tileH = 34, scroll;

    public ToolsScreen() { super("Effect Menu: Tools", 3); }

    @Override
    protected void init() {
        addNav();
        w = Math.min(560, width - 12);
        x0 = (width - w) / 2;
        cols = Math.max(1, w / 170);
        tileW = (w - (cols - 1) * 4) / cols;
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float partial) {
        super.extractRenderState(g, mx, my, partial);
        drawTitle(g);
        List<Preset> tools = Config.get().tools;
        int rowsFit = Math.max(1, (height - 24 - 16) / (tileH + 4));
        int totalRows = (tools.size() + cols - 1) / cols;
        scroll = Math.max(0, Math.min(scroll, Math.max(0, totalRows - rowsFit)));
        for (int k = scroll * cols; k < tools.size() && k < (scroll + rowsFit) * cols; k++) {
            Preset t = tools.get(k);
            int c = k % cols, r = k / cols - scroll;
            int x = x0 + c * (tileW + 4), y = 24 + r * (tileH + 4);
            boolean chaos = t.name.equals(Actions.CHAOS) && t.effects.isEmpty();
            boolean on = !chaos && Actions.presetActive(t);
            panel(g, x, y, x + tileW, y + tileH);
            if (on) g.fill(x, y, x + 3, y + tileH, 0xFF60E060);
            g.text(font, fit(font, t.name, tileW - 60), x + 6, y + 4, on ? 0xFF80FF80 : Theme.text(), false);
            int ix = x + 6;
            for (Spec s : t.effects) {
                if (ix > x + tileW - 70) break;
                icon(g, s.id, ix, y + 16, 14);
                ix += 15;
            }
            if (chaos) g.text(font, "Random every time", x + 6, y + 19, Theme.dim(), false);
            final int idx = k;
            String state = chaos ? "[Roll]" : on ? "[Turn off]" : "[Turn on]";
            link(g, state, x + tileW - font.width(state) - 4, y + 4, on ? 0xFFFF9070 : 0xFF80FF80, () -> {
                if (chaos) Actions.applyPreset(t);
                else if (on) Actions.removePresetEffects(t);
                else Actions.applyPreset(t);
            });
            link(g, "[Edit]", x + tileW - font.width("[Edit]") - 4, y + 19, Theme.link(), () -> minecraft.gui.setScreen(PresetsScreen.editTool(idx)));
        }
        g.text(font, "Tools turn on with the times set in Edit (forever by default). Turning one off removes its effects.",
                x0, height - 12, Theme.dim(), false);
        drawToast(g, width / 2, height - 26);
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double sx, double sy) {
        if (sy != 0) { scroll -= (int) Math.signum(sy); if (scroll < 0) scroll = 0; return true; }
        return super.mouseScrolled(mx, my, sx, sy);
    }
}
