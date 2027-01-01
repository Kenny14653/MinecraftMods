package dev.worldfindercoords;

import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

/** Name, position, color and icon of a new or saved waypoint. Enter saves, Esc goes back. */
public final class PointEditScreen extends Screen {
    private static final String[] DIMENSIONS = {"minecraft:overworld", "minecraft:the_nether", "minecraft:the_end"};
    private static final int W = 240;
    private final Screen parent;
    /** The saved waypoint being edited, or null for a new one. */
    private final Point saved;
    private final Point draft;
    private EditBox name, bx, by, bz;
    private Button delete;
    private String tx, ty, tz;
    private String error = "";
    private int left, top;
    private long deleteUntil;

    public PointEditScreen(Screen parent, Point saved, Point draft) {
        super(Component.literal(saved == null ? "New waypoint" : "Edit waypoint"));
        this.parent = parent;
        this.saved = saved;
        this.draft = draft;
        tx = String.valueOf(draft.x);
        ty = String.valueOf(draft.y);
        tz = String.valueOf(draft.z);
    }

    @Override
    protected void init() {
        left = (width - W) / 2;
        top = Math.max(4, height / 2 - 98);
        name = box(left, top + 28, W, 48, draft.name);
        name.setResponder(s -> draft.name = s);
        bx = box(left, top + 64, 76, 11, tx);
        bx.setResponder(s -> tx = s);
        by = box(left + 82, top + 64, 76, 11, ty);
        by.setResponder(s -> ty = s);
        bz = box(left + 164, top + 64, 76, 11, tz);
        bz.setResponder(s -> tz = s);
        addRenderableWidget(Button.builder(dimensionLabel(), b -> {
            int i = 0;
            while (i < DIMENSIONS.length && !DIMENSIONS[i].equals(draft.dimension)) i++;
            draft.dimension = DIMENSIONS[(i + 1) % DIMENSIONS.length];
            b.setMessage(dimensionLabel());
        }).bounds(left, top + 88, W, 18).build());

        int y = top + 176;
        int n = saved == null ? 3 : 4, bw = (W - 4 * (n - 1)) / n, x = left;
        addRenderableWidget(Button.builder(Component.literal("Save").withStyle(ChatFormatting.GREEN), b -> save(false)).bounds(x, y, bw, 18).build());
        x += bw + 4;
        addRenderableWidget(Button.builder(Component.literal(n == 3 ? "Save + track" : "Track"), b -> save(true)).bounds(x, y, bw, 18).build());
        x += bw + 4;
        if (saved != null) {
            delete = addRenderableWidget(Button.builder(Component.literal("Delete").withStyle(ChatFormatting.RED), b -> {
                if (System.currentTimeMillis() > deleteUntil) {
                    deleteUntil = System.currentTimeMillis() + 3000;
                    b.setMessage(Component.literal("Sure?").withStyle(ChatFormatting.RED));
                    return;
                }
                MapPoints.delete(saved);
                onClose();
            }).bounds(x, y, bw, 18).build());
            x += bw + 4;
        }
        addRenderableWidget(Button.builder(Component.literal("Cancel"), b -> onClose()).bounds(x, y, bw, 18).build());
    }

    /** Start in the name box with the suggested name selected, so typing replaces it. */
    @Override
    protected void setInitialFocus() {
        setInitialFocus(name);
        name.moveCursorToEnd(false);
        name.setHighlightPos(0);
    }

    private EditBox box(int x, int y, int w, int max, String value) {
        EditBox b = new EditBox(font, x, y, w, 18, Component.empty());
        b.setMaxLength(max);
        b.setValue(value);
        return addRenderableWidget(b);
    }

    private Component dimensionLabel() { return Component.literal("Dimension: " + CoordsClient.prettify(draft.dimension)); }

    private void save(boolean track) {
        try {
            draft.x = Integer.parseInt(tx.strip());
            draft.y = Integer.parseInt(ty.strip());
            draft.z = Integer.parseInt(tz.strip());
        } catch (NumberFormatException e) {
            error = "X, Y and Z need to be whole numbers.";
            return;
        }
        draft.name = draft.name.strip();
        if (draft.name.isEmpty()) {
            error = "Give it a name first.";
            return;
        }
        if (!MapPoints.put(saved, draft, track)) {
            error = "Couldn't save the waypoint file (see the log).";
            return;
        }
        onClose();
    }

    @Override
    public void onClose() { minecraft.gui.setScreen(parent); }

    @Override
    public boolean isPauseScreen() { return false; }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if ((event.key() == 257 || event.key() == 335) && getFocused() instanceof EditBox) {
            save(false);
            return true;
        }
        return super.keyPressed(event);
    }

    private int colorX(int i) { return left + 40 + i * 20; }
    private int iconX(int i) { return left + 9 + i * 18 + i / 2; }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        double mx = event.x(), my = event.y();
        for (int i = 0; i < Points.COLORS.length; i++) {
            if (Math.abs(mx - colorX(i) - 7) <= 8 && Math.abs(my - (top + 119)) <= 8) { draft.color = Points.COLORS[i]; return true; }
        }
        for (int i = 0; i < PointIcon.CHOICES.length; i++) {
            if (Math.abs(mx - iconX(i)) <= 9 && Math.abs(my - (top + 152)) <= 10) { draft.icon = PointIcon.CHOICES[i]; return true; }
        }
        return super.mouseClicked(event, doubleClick);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float partial) {
        if (delete != null && deleteUntil != 0 && System.currentTimeMillis() > deleteUntil) {
            deleteUntil = 0;
            delete.setMessage(Component.literal("Delete").withStyle(ChatFormatting.RED));
        }
        g.fill(left - 10, top, left + W + 10, top + 200, 0xE0181C24);
        g.outline(left - 10, top, W + 20, 200, 0xFF6D6D95);
        super.extractRenderState(g, mx, my, partial);
        g.centeredText(font, title, width / 2, top + 6, 0xFFFFFFFF);
        g.text(font, "Name", left, top + 18, 0xFFAAAAAA);
        g.text(font, "X", left, top + 54, 0xFFAAAAAA);
        g.text(font, "Y", left + 82, top + 54, 0xFFAAAAAA);
        g.text(font, "Z", left + 164, top + 54, 0xFFAAAAAA);
        g.text(font, "Color", left, top + 115, 0xFFAAAAAA);
        for (int i = 0; i < Points.COLORS.length; i++) {
            int x = colorX(i), y = top + 112;
            g.fill(x - 1, y - 1, x + 15, y + 15, draft.color == Points.COLORS[i] ? 0xFFFFFFFF : 0xFF000000);
            g.fill(x + 1, y + 1, x + 13, y + 13, 0xFF000000 | Points.COLORS[i]);
        }
        g.text(font, error.isEmpty() ? "Icon" : error, left, top + 131, error.isEmpty() ? 0xFFAAAAAA : 0xFFFF6060);
        for (int i = 0; i < PointIcon.CHOICES.length; i++) {
            String icon = PointIcon.CHOICES[i];
            boolean on = icon.equals(draft.icon);
            int x = iconX(i), y = top + 152;
            g.fill(x - 9, y - 9, x + 9, y + 9, on ? 0xFFFFFFFF : 0xFF30343E);
            g.fill(x - 8, y - 8, x + 8, y + 8, 0xFF20242C);
            if (icon.isEmpty()) PointIcon.draw(g, font, draft.name, "", draft.color, x, y, false);
            else g.item(PointIcon.stackFor(icon), x - 8, y - 8);
        }
    }
}
