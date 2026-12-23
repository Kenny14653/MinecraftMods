package dev.itemgiver.client;

import dev.itemgiver.InvPayload;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/** Inventory organizer: sort, stack, clear, and save the inventory as a kit. Shows your inventory live. */
public class InventoryScreen extends BaseScreen {
    private static final int SORT_MAIN = 0, SORT_ALL = 1, STACK = 2, SORT_ENDER = 3, CLEAR_ALL = 4, CLEAR_HOTBAR = 5, CLEAR_MAIN = 6;
    private Button armed;
    private Component armedLabel;
    private long armedUntil;
    private int x0, w, invY;

    public InventoryScreen() { super("Item Giver: Inventory"); }

    @Override
    protected void init() {
        ClientConfig.load();
        ClientConfig.decodeItems();
        addNav(5);
        w = Math.min(360, width - 20);
        x0 = (width - w) / 2;
        int half = (w - 4) / 2, y = 26;
        action(x0, y, half, "Sort inventory", "Merge and sort everything except your hotbar", SORT_MAIN, false);
        action(x0 + half + 4, y, half, "Sort everything", "Merge and sort your whole inventory, hotbar included", SORT_ALL, false);
        y += 22;
        action(x0, y, half, "Stack duplicates", "Merge matching items into full stacks without moving things around", STACK, false);
        action(x0 + half + 4, y, half, "Sort ender chest", "Merge and sort your ender chest", SORT_ENDER, false);
        y += 22;
        action(x0, y, half, "Clear hotbar", "Delete everything in your hotbar", CLEAR_HOTBAR, true);
        action(x0 + half + 4, y, half, "Clear inventory", "Delete everything except your hotbar, armor and offhand", CLEAR_MAIN, true);
        y += 22;
        action(x0, y, half, "Clear everything", "Delete everything except armor and offhand", CLEAR_ALL, true);
        addRenderableWidget(Button.builder(Component.literal("Save as kit"), b -> {
            Kit k = new Kit("My Inventory " + (ClientConfig.kits.size() + 1));
            var inv = minecraft.player.getInventory();
            for (int i = 0; i < inv.getContainerSize(); i++) if (!inv.getItem(i).isEmpty()) k.items.add(inv.getItem(i).copy());
            ClientConfig.kits.add(k);
            ClientConfig.save();
            toast("Saved as kit \"" + k.name + "\" (see the Kits page)");
        }).bounds(x0 + half + 4, y, half, 18).tooltip(Tooltip.create(Component.literal("Save what you're carrying as a kit you can give again later"))).build());
        invY = y + 30;
    }

    private void action(int x, int y, int bw, String label, String tip, int id, boolean dangerous) {
        Component text = dangerous ? Component.literal(label).withStyle(ChatFormatting.RED) : Component.literal(label);
        addRenderableWidget(Button.builder(text, b -> {
            if (!ClientPlayNetworking.canSend(InvPayload.TYPE)) { toast("This server doesn't have Item Giver 2.1"); return; }
            if (dangerous && (armed != b || System.currentTimeMillis() > armedUntil)) {
                disarm();
                armed = b;
                armedLabel = text;
                armedUntil = System.currentTimeMillis() + 3000;
                b.setMessage(Component.literal("Click again to confirm").withStyle(ChatFormatting.RED));
                return;
            }
            disarm();
            ClientPlayNetworking.send(new InvPayload(id));
        }).bounds(x, y, bw, 18).tooltip(Tooltip.create(Component.literal(tip))).build());
    }

    private void disarm() {
        if (armed != null) armed.setMessage(armedLabel);
        armed = null;
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float partial) {
        super.extractRenderState(g, mx, my, partial);
        drawTitle(g);
        if (armed != null && System.currentTimeMillis() > armedUntil) disarm();
        var inv = minecraft.player.getInventory();
        int gx = (width - 9 * 18) / 2;
        g.text(font, "Your inventory", gx, invY - 11, 0xFFAAAAAA);
        ItemStack hovered = null;
        for (int i = 0; i < 36; i++) {
            int row = i < 9 ? 3 : (i - 9) / 9;
            int x = gx + (i % 9) * 18, y = invY + row * 18 + (i < 9 ? 4 : 0);
            g.fill(x, y, x + 17, y + 17, 0x40FFFFFF);
            ItemStack s = inv.getItem(i);
            g.item(s, x + 1, y + 1);
            g.itemDecorations(font, s, x + 1, y + 1);
            if (!s.isEmpty() && mx >= x && mx < x + 18 && my >= y && my < y + 18) hovered = s;
        }
        drawToast(g, width / 2, height - 14);
        if (hovered != null) g.setComponentTooltipForNextFrame(font, Screen.getTooltipFromItem(minecraft, hovered), mx, my);
    }
}
