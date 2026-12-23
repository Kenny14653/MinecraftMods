package dev.itemgiver.client;

import dev.itemgiver.AdminPayload;
import dev.itemgiver.ServerConfig;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Supplier;

/** Server rules for Item Giver. Anyone can view them; only operators (or the singleplayer owner) can save. */
public class AdminScreen extends BaseScreen {
    private static ServerConfig cfg;
    private static boolean canEdit;
    private static long requestedAt;
    private final List<net.minecraft.client.gui.components.AbstractWidget> editors = new ArrayList<>();
    private int x0, w;

    public AdminScreen() { super("Item Giver: Server settings"); }

    /** Called when the server sends its settings. */
    public static void receive(String json, boolean edit) {
        try {
            cfg = ServerConfig.fromJson(json);
            canEdit = edit;
        } catch (Exception e) {
            cfg = null;
        }
        var mc = net.minecraft.client.Minecraft.getInstance();
        if (mc.gui.screen() instanceof AdminScreen s) s.rebuildWidgets();
    }

    @Override
    protected void init() {
        addNav(6);
        editors.clear();
        if (cfg == null || System.currentTimeMillis() - requestedAt > 2000) {
            if (ClientPlayNetworking.canSend(AdminPayload.TYPE)) {
                requestedAt = System.currentTimeMillis();
                ClientPlayNetworking.send(new AdminPayload(""));
            }
        }
        if (cfg == null) return;
        w = Math.min(380, width - 20);
        x0 = (width - w) / 2;
        int half = (w - 4) / 2, y = 26;
        toggle(x0, y, half, () -> "Who can use it: " + (cfg.whoCanUse.equals("everyone") ? "Everyone" : "Operators"),
                () -> cfg.whoCanUse = cfg.whoCanUse.equals("everyone") ? "operators" : "everyone",
                "Operators and the singleplayer world owner can always use everything");
        toggle(x0 + half + 4, y, half, () -> onOff("Hidden blocks", cfg.allowHiddenBlocks), () -> cfg.allowHiddenBlocks = !cfg.allowHiddenBlocks,
                "Let non-operators get blocks like end portals, lava and fire");
        y += 22;
        toggle(x0, y, half, () -> onOff("Mob spawning", cfg.allowMobSpawning), () -> cfg.allowMobSpawning = !cfg.allowMobSpawning,
                "Let non-operators use the Mobs page");
        toggle(x0 + half + 4, y, half, () -> onOff("Build tools", cfg.allowBuildTools), () -> cfg.allowBuildTools = !cfg.allowBuildTools,
                "Let non-operators use the Build page");
        y += 22;
        toggle(x0, y, half, () -> onOff("Inventory tools", cfg.allowInventoryTools), () -> cfg.allowInventoryTools = !cfg.allowInventoryTools,
                "Let non-operators use the Inventory page");
        toggle(x0 + half + 4, y, half, () -> onOff("Give to others", cfg.allowGiveToOthers), () -> cfg.allowGiveToOthers = !cfg.allowGiveToOthers,
                "Let non-operators give items to other players");
        y += 22;
        toggle(x0, y, half, () -> onOff("Log actions", cfg.logActions), () -> cfg.logActions = !cfg.logActions,
                "Write every give, spawn and build to the server log");
        y += 26;
        int third = (w - 8) / 3;
        number(x0, y, third, "Max amount", cfg.maxAmount, v -> cfg.maxAmount = v, 1, 2304);
        number(x0 + third + 4, y, third, "Max mobs", cfg.maxSpawnCount, v -> cfg.maxSpawnCount = v, 1, 1000);
        number(x0 + 2 * (third + 4), y, third, "Max build", cfg.maxBuildVolume, v -> cfg.maxBuildVolume = v, 1, 10_000_000);
        y += 34;
        list(x0, y, w, "Blocked items, comma separated (minecraft:tnt, somemod:*)", cfg.blacklist, l -> cfg.blacklist = l);
        y += 34;
        list(x0, y, w, "Allowed items only (leave empty to allow everything)", cfg.whitelist, l -> cfg.whitelist = l);
        y += 26;
        Button save = addRenderableWidget(Button.builder(Component.literal("Save settings").withStyle(ChatFormatting.GREEN), b -> {
            ClientPlayNetworking.send(new AdminPayload(cfg.toJson()));
            toast("Sent to server");
        }).bounds(x0, Math.min(y, height - 24), w, 20).build());
        save.active = canEdit;
        for (var e : editors) e.active = canEdit;
    }

    private static String onOff(String label, boolean on) { return label + ": " + (on ? "On" : "Off"); }

    private void toggle(int x, int y, int bw, Supplier<String> label, Runnable flip, String tip) {
        editors.add(addRenderableWidget(Button.builder(Component.literal(label.get()), b -> {
            flip.run();
            b.setMessage(Component.literal(label.get()));
        }).bounds(x, y, bw, 18).tooltip(Tooltip.create(Component.literal(tip))).build()));
    }

    private void number(int x, int y, int bw, String label, int value, Consumer<Integer> set, int min, int max) {
        EditBox b = new EditBox(font, x, y + 10, bw, 18, Component.literal(label));
        b.setMaxLength(8);
        b.setValue(String.valueOf(value));
        b.setResponder(s -> set.accept(parseInt(s, value, min, max)));
        b.setTooltip(Tooltip.create(Component.literal(label + " (" + min + " to " + max + ")")));
        editors.add(addRenderableWidget(b));
    }

    private void list(int x, int y, int bw, String label, List<String> value, Consumer<List<String>> set) {
        EditBox b = new EditBox(font, x, y + 10, bw, 18, Component.literal(label));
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
            g.centeredText(font, "This server doesn't have Item Giver 2.1 installed.", width / 2, height / 2, 0xFFFF8080);
            return;
        }
        if (cfg == null) {
            g.centeredText(font, "Loading server settings...", width / 2, height / 2, 0xFFAAAAAA);
            return;
        }
        int third = (w - 8) / 3;
        int y = 26 + 22 * 4 + 4;
        g.text(font, "Max amount per give", x0, y, 0xFFAAAAAA);
        g.text(font, "Max mobs per spawn", x0 + third + 4, y, 0xFFAAAAAA);
        g.text(font, "Max blocks per build", x0 + 2 * (third + 4), y, 0xFFAAAAAA);
        y += 34;
        g.text(font, "Blocked items, comma separated (minecraft:tnt, somemod:*)", x0, y, 0xFFAAAAAA);
        y += 34;
        g.text(font, "Allowed items only (leave empty to allow everything)", x0, y, 0xFFAAAAAA);
        String note = canEdit ? "Limits and switches apply to non-operators. Operators can always use everything."
                : "Only operators can change these settings.";
        g.centeredText(font, note, width / 2, height - 36 < y + 40 ? height - 8 : height - 36, canEdit ? 0xFF777777 : 0xFFFFC080);
        drawToast(g, width / 2, height - 48);
    }
}
