package net.anas.maxenchantmod.client;

import net.anas.maxenchantmod.EnchantRules;
import net.anas.maxenchantmod.network.QuickPayload;
import net.anas.maxenchantmod.network.RulesEditPayload;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;
import java.util.function.Supplier;

/** Server rules (operators can change them) and your own auto max setting. */
public class RulesScreen extends Base {
    private static EnchantRules draft;
    private static String filter = "";
    private static int scroll;
    private final List<AbstractWidget> editors = new ArrayList<>();
    private int x0, w, listY, rows, leftW;

    public RulesScreen() { super("Max Enchant: Rules", 2); }

    public static void received() {
        draft = null;
        if (Minecraft.getInstance().gui.screen() instanceof RulesScreen s) s.rebuildWidgets();
    }

    @Override
    protected void init() {
        addNav();
        editors.clear();
        if (ClientPlayNetworking.canSend(RulesEditPayload.TYPE) && draft == null) ClientPlayNetworking.send(new RulesEditPayload(""));
        if (draft == null) draft = Rules.rules != null ? EnchantRules.fromJson(Rules.rules.toJson()) : null;
        x0 = 6;
        w = width - 12;
        leftW = Math.min(260, w / 2);
        int y = 22;
        button("Auto max my held item: " + (Rules.autoMax ? "On" : "Off"), x0, y, leftW,
                "Every second, enchantable items in your hand that have no enchantments get every allowed enchantment at max", () -> {
                    if (ClientPlayNetworking.canSend(QuickPayload.TYPE))
                        ClientPlayNetworking.send(new QuickPayload(Rules.autoMax ? QuickPayload.AUTO_OFF : QuickPayload.AUTO_ON, 0, 0));
                });
        if (draft == null) return;
        y += 26;
        int half = (leftW - 3) / 2;
        toggle(x0, y, leftW, () -> "Who can use it: " + switch (draft.whoCanUse) {
            case "creative" -> "Creative mode only"; case "operators" -> "Operators only"; default -> "Everyone";
        }, () -> draft.whoCanUse = switch (draft.whoCanUse) { case "everyone" -> "creative"; case "creative" -> "operators"; default -> "everyone"; },
                "Operators and the singleplayer world owner can always use it");
        y += 20;
        toggle(x0, y, half, () -> "Clashing: " + (draft.allowIncompatible ? "Allowed" : "Blocked"), () -> draft.allowIncompatible = !draft.allowIncompatible,
                "Allow enchantments that normally clash together, like Sharpness and Smite");
        toggle(x0 + half + 3, y, half, () -> "Any item: " + (draft.allowAnyItem ? "Allowed" : "Blocked"), () -> draft.allowAnyItem = !draft.allowAnyItem,
                "Allow enchantments on items that normally can't have them");
        y += 20;
        toggle(x0, y, half, () -> "Curses: " + (draft.allowCurses ? "Allowed" : "Blocked"), () -> draft.allowCurses = !draft.allowCurses,
                "Allow Curse of Binding and Curse of Vanishing");
        toggle(x0 + half + 3, y, half, () -> "Log actions: " + (draft.logActions ? "On" : "Off"), () -> draft.logActions = !draft.logActions,
                "Write every change to the server log");
        y += 32;
        EditBox cap = new EditBox(font, x0, y, 50, 18, Component.literal("Level cap"));
        cap.setMaxLength(3);
        cap.setValue(String.valueOf(draft.levelCap));
        cap.setResponder(s -> draft.levelCap = parseInt(s, draft.levelCap, 1, 255));
        editors.add(addRenderableWidget(cap));
        y += 32;
        list(x0, y, leftW, draft.whitelist, l -> draft.whitelist = l,
                "Enchantments the mod may add, comma separated. Empty = all of them");
        y += 32;
        list(x0, y, leftW, draft.blacklist, l -> draft.blacklist = l, "Enchantments nobody can add, comma separated (somemod:* for a whole mod)");
        y += 26;
        Button save = button("Save rules", x0, Math.min(y, height - 34), leftW, "Send these rules to the server", () -> {
            ClientPlayNetworking.send(new RulesEditPayload(draft.toJson()));
            toast("Sent to the server");
        });
        save.active = Rules.canEdit;
        for (AbstractWidget e : editors) e.active = Rules.canEdit;

        int lx = x0 + leftW + 12, lw = w - leftW - 12;
        EditBox f = new EditBox(font, lx, 34, lw, 16, Component.literal("Filter"));
        f.setHint(Component.literal("Filter..."));
        f.setValue(filter);
        f.setResponder(s -> { filter = s; scroll = 0; });
        addRenderableWidget(f);
        listY = 54;
        rows = Math.max(1, (height - listY - 16) / 13);
    }

    private void toggle(int x, int y, int bw, Supplier<String> label, Runnable flip, String tip) {
        Button[] b = new Button[1];
        b[0] = button(label.get(), x, y, bw, tip, () -> { flip.run(); b[0].setMessage(Component.literal(label.get())); });
        editors.add(b[0]);
    }

    private void list(int x, int y, int bw, List<String> value, Consumer<List<String>> set, String tip) {
        EditBox b = new EditBox(font, x, y + 10, bw, 18, Component.literal("List"));
        b.setMaxLength(4000);
        b.setValue(String.join(", ", value));
        b.setTooltip(Tooltip.create(Component.literal(tip)));
        b.setResponder(s -> set.accept(new ArrayList<>(Arrays.stream(s.split(",")).map(String::trim).filter(t -> !t.isEmpty()).toList())));
        editors.add(addRenderableWidget(b));
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float partial) {
        super.extractRenderState(g, mx, my, partial);
        if (draft == null) {
            g.centeredText(font, Rules.installed() ? "Loading the rules..." : "", width / 2, height / 2, 0xFFAAAAAA);
            return;
        }
        int y = 22 + 26 + 20 + 20 + 22;
        g.text(font, "Highest level anyone can set (1-255)", x0, y, 0xFFAAAAAA, false);
        y += 32;
        g.text(font, "Allowed list (empty = all)", x0, y, 0xFFAAAAAA, false);
        y += 32;
        g.text(font, "Blocked list", x0, y, 0xFFAAAAAA, false);
        if (!Rules.canEdit) g.text(font, "Only operators can change these rules.", x0, height - 22, 0xFFFFC080, false);

        int lx = x0 + leftW + 12, lw = w - leftW - 12;
        g.text(font, "Level cap per enchantment (- = use the cap on the left)", lx, 23, 0xFFE0E0E0, false);
        g.fill(lx - 2, listY - 2, lx + lw + 2, listY + rows * 13 + 2, 0xC0101010);
        List<Catalog.Info> list = new ArrayList<>();
        String q = filter.trim().toLowerCase(Locale.ROOT);
        for (Catalog.Info i : Catalog.all()) if (q.isEmpty() || i.search().contains(q)) list.add(i);
        scroll = Math.max(0, Math.min(scroll, Math.max(0, list.size() - rows)));
        for (int k = 0; k < rows && scroll + k < list.size(); k++) {
            Catalog.Info i = list.get(scroll + k);
            int ry = listY + k * 13;
            Integer own = draft.perEnchantCap.get(i.id());
            g.text(font, fit(font, i.name(), lw - 110), lx + 3, ry + 2, 0xFFE0E0E0, false);
            int bx = lx + lw - 100;
            String id = i.id();
            if (Rules.canEdit) {
                link(g, "[-]", bx, ry + 2, 0xFF80C0FF, () -> {
                    int cur = own == null ? draft.levelCap : own;
                    int next = cur - (minecraft.hasShiftDown() ? 10 : 1);
                    if (next < 1) draft.perEnchantCap.remove(id); else draft.perEnchantCap.put(id, next);
                });
                link(g, "[+]", bx + 56, ry + 2, 0xFF80C0FF, () -> {
                    int cur = own == null ? Math.min(i.normalMax(), draft.levelCap) - 1 : own;
                    int next = cur + (minecraft.hasShiftDown() ? 10 : 1);
                    if (next >= draft.levelCap) draft.perEnchantCap.remove(id); else draft.perEnchantCap.put(id, next);
                });
                link(g, "[x]", bx + 80, ry + 2, 0xFFFF7070, () -> draft.perEnchantCap.remove(id));
            }
            g.centeredText(font, own == null ? "-" : String.valueOf(own), bx + 37, ry + 2, own == null ? 0xFF777777 : 0xFF80FF80);
        }
        drawToast(g, x0 + leftW / 2, height - 46);
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double sx, double sy) {
        if (sy != 0) { scroll -= (int) Math.signum(sy) * 3; if (scroll < 0) scroll = 0; return true; }
        return super.mouseScrolled(mx, my, sx, sy);
    }
}
