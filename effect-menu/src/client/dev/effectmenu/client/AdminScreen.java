package dev.effectmenu.client;

import dev.effectmenu.AdminPayload;
import dev.effectmenu.ServerConfig;
import dev.effectmenu.StatusPayload;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Supplier;

/** Server rules. Anyone can view them; only operators (or the singleplayer owner) can save. */
public class AdminScreen extends BaseScreen {
    private static ServerConfig cfg;
    private static boolean canEdit;
    private static long requested;
    private final List<AbstractWidget> editors = new ArrayList<>();
    private int x0, w;

    public AdminScreen() { super("Effect Menu: Server rules", 7); }

    public static void receive(StatusPayload p) {
        try { cfg = ServerConfig.fromJson(p.json()); } catch (Exception e) { cfg = null; }
        canEdit = p.canEdit();
        Net.allowed = p.canUse();
        if (Minecraft.getInstance().gui.screen() instanceof AdminScreen s) s.rebuildWidgets();
    }

    @Override
    protected void init() {
        addNav();
        editors.clear();
        if (System.currentTimeMillis() - requested > 2000 && ClientPlayNetworking.canSend(AdminPayload.TYPE)) {
            requested = System.currentTimeMillis();
            ClientPlayNetworking.send(new AdminPayload(""));
        }
        if (cfg == null) return;
        w = Math.min(400, width - 20);
        x0 = (width - w) / 2;
        int half = (w - 4) / 2, y = 24;
        toggle(x0, y, w, () -> "Who can use it: " + switch (cfg.whoCanUse) {
            case "everyone" -> "Everyone";
            case "operators" -> "Operators only";
            default -> "Players in creative mode";
        }, () -> cfg.whoCanUse = switch (cfg.whoCanUse) { case "creative" -> "everyone"; case "everyone" -> "operators"; default -> "creative"; },
                "Operators and the singleplayer world owner can always use everything");
        y += 22;
        toggle(x0, y, half, () -> "Bad effects: " + (cfg.allowHarmful ? "Allowed" : "Blocked"), () -> cfg.allowHarmful = !cfg.allowHarmful,
                "Let non-operators give themselves harmful effects");
        toggle(x0 + half + 4, y, half, () -> "Forever effects: " + (cfg.allowInfinite ? "Allowed" : "Blocked"), () -> cfg.allowInfinite = !cfg.allowInfinite,
                "Let non-operators use infinite durations");
        y += 22;
        toggle(x0, y, half, () -> "Log actions: " + (cfg.logActions ? "On" : "Off"), () -> cfg.logActions = !cfg.logActions,
                "Write every change to the server log");
        y += 34;
        number(x0, y, half, "Max seconds (0 = no limit)", cfg.maxSeconds, v -> cfg.maxSeconds = v, 0, 100_000_000);
        number(x0 + half + 4, y, half, "Max level (1-255)", cfg.maxLevel, v -> cfg.maxLevel = v, 1, 255);
        y += 34;
        list(x0, y, w, cfg.blacklist, l -> cfg.blacklist = l);
        y += 34;
        list(x0, y, w, cfg.whitelist, l -> cfg.whitelist = l);
        y += 28;
        Button save = button("Save rules", x0, Math.min(y, height - 22), w, () -> {
            ClientPlayNetworking.send(new AdminPayload(cfg.toJson()));
            toast("Sent to the server");
        });
        save.active = canEdit;
        for (AbstractWidget e : editors) e.active = canEdit;
    }

    private void toggle(int x, int y, int bw, Supplier<String> label, Runnable flip, String tip) {
        Button[] b = new Button[1];
        b[0] = button(label.get(), x, y, bw, tip, () -> { flip.run(); b[0].setMessage(Component.literal(label.get())); });
        editors.add(b[0]);
    }

    private void number(int x, int y, int bw, String label, int value, Consumer<Integer> set, int min, int max) {
        EditBox b = new EditBox(font, x, y + 10, bw, 18, Component.literal(label));
        b.setMaxLength(10);
        b.setValue(String.valueOf(value));
        b.setResponder(s -> set.accept(parseInt(s, value, min, max)));
        editors.add(addRenderableWidget(b));
    }

    private void list(int x, int y, int bw, List<String> value, Consumer<List<String>> set) {
        EditBox b = new EditBox(font, x, y + 10, bw, 18, Component.literal("List"));
        b.setMaxLength(2000);
        b.setValue(String.join(", ", value));
        b.setResponder(s -> set.accept(new ArrayList<>(Arrays.stream(s.split(",")).map(String::trim).filter(t -> !t.isEmpty()).toList())));
        editors.add(addRenderableWidget(b));
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float partial) {
        super.extractRenderState(g, mx, my, partial);
        drawTitle(g);
        if (!ClientPlayNetworking.canSend(AdminPayload.TYPE)) {
            g.centeredText(font, "This server doesn't have Effect Menu 2.0 installed.", width / 2, height / 2, 0xFFFF8080);
            return;
        }
        if (cfg == null) {
            g.centeredText(font, "Loading server rules...", width / 2, height / 2, Theme.dim());
            return;
        }
        int half = (w - 4) / 2;
        int y = 102;
        g.text(font, "Max seconds (0 = no limit)", x0, y, Theme.dim(), false);
        y += 34;
        g.text(font, "Blocked effects, comma separated (minecraft:levitation, somemod:*)", x0, y, Theme.dim(), false);
        y += 34;
        g.text(font, "Allowed effects only (empty = all allowed)", x0, y, Theme.dim(), false);
        g.text(font, "Highest level (1-255)", x0 + half + 4, 102, Theme.dim(), false);
        g.centeredText(font, canEdit ? "Rules apply to non-operators. Operators can always use everything and target other players."
                : "Only operators can change these rules.", width / 2, height - 36 < y + 60 ? height - 10 : height - 36, canEdit ? Theme.dim() : 0xFFFFC080);
        drawToast(g, width / 2, height - 48);
    }
}
