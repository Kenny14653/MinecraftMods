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

/** Inventory organizer: sort your inventory, chests and shulkers, stack, clear, and save as a kit. Shows your inventory live. */
public class InventoryScreen extends BaseScreen {
    private static final int SORT_MAIN = 0, SORT_ALL = 1, STACK = 2, SORT_ENDER = 3, CLEAR_ALL = 4, CLEAR_HOTBAR = 5, CLEAR_MAIN = 6,
            SORT_LOOK = 9, SORT_CARRIED = 10;
    private static final String[] ORDERS = {"Type", "Name", "Amount"};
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
        int third = (w - 8) / 3, x1 = x0 + third + 4, x2 = x1 + third + 4, y = 26;
        action(x0, y, third, "Sort inventory", "Merge and sort everything except your hotbar", SORT_MAIN, false);
        action(x1, y, third, "Sort everything", "Merge and sort your whole inventory, hotbar included", SORT_ALL, false);
        action(x2, y, third, "Stack duplicates", "Merge matching items into full stacks without moving things around", STACK, false);
        y += 22;
        action(x0, y, third, "Sort looked-at chest", "Sort the chest, barrel, shulker box, hopper, chest minecart or other storage you're looking at, without opening it", SORT_LOOK, false);
        action(x1, y, third, "Sort ender chest", "Merge and sort your ender chest", SORT_ENDER, false);
        action(x2, y, third, "Sort in shulkers", "Sort inside every shulker box and bundle you're carrying", SORT_CARRIED, false);
        y += 22;
        addRenderableWidget(Button.builder(orderLabel(), b -> {
            ClientConfig.invOrder = (ClientConfig.invOrder + 1) % ORDERS.length;
            ClientConfig.save();
            b.setMessage(orderLabel());
        }).bounds(x0, y, third, 18).tooltip(Tooltip.create(Component.literal("How everything here and the Sort buttons in chests put items in order"))).build());
        addRenderableWidget(Button.builder(chestLabel(), b -> {
            ClientConfig.chestButtons = !ClientConfig.chestButtons;
            ClientConfig.save();
            b.setMessage(chestLabel());
        }).bounds(x1, y, third, 18).tooltip(Tooltip.create(Component.literal("Show Sort and Stack buttons when you open a chest or other storage. The sort key works either way."))).build());
        addRenderableWidget(Button.builder(Component.literal("Save as kit"), b -> {
            Kit k = new Kit("My Inventory " + (ClientConfig.kits.size() + 1));
            var inv = minecraft.player.getInventory();
            for (int i = 0; i < inv.getContainerSize(); i++) if (!inv.getItem(i).isEmpty()) k.items.add(inv.getItem(i).copy());
            ClientConfig.kits.add(k);
            ClientConfig.save();
            toast("Saved as kit \"" + k.name + "\" (see the Kits page)");
        }).bounds(x2, y, third, 18).tooltip(Tooltip.create(Component.literal("Save what you're carrying as a kit you can give again later"))).build());
        y += 22;
        action(x0, y, third, "Clear hotbar", "Delete everything in your hotbar", CLEAR_HOTBAR, true);
        action(x1, y, third, "Clear inventory", "Delete everything except your hotbar, armor and offhand", CLEAR_MAIN, true);
        action(x2, y, third, "Clear everything", "Delete everything except armor and offhand", CLEAR_ALL, true);
        invY = y + 30;
    }

    private static Component orderLabel() { return Component.literal("Sort by: " + ORDERS[ClientConfig.invOrder]); }

    private static Component chestLabel() { return Component.literal("Chest buttons: " + (ClientConfig.chestButtons ? "On" : "Off")); }

    private void action(int x, int y, int bw, String label, String tip, int id, boolean dangerous) {
        Component text = dangerous ? Component.literal(label).withStyle(ChatFormatting.RED) : Component.literal(label);
        addRenderableWidget(Button.builder(text, b -> {
            if (!ClientPlayNetworking.canSend(InvPayload.TYPE)) { toast("This server doesn't have Item Giver"); return; }
            if (dangerous && (armed != b || System.currentTimeMillis() > armedUntil)) {
                disarm();
                armed = b;
                armedLabel = text;
                armedUntil = System.currentTimeMillis() + 3000;
                b.setMessage(Component.literal("Click again to confirm").withStyle(ChatFormatting.RED));
                return;
            }
            disarm();
            ClientPlayNetworking.send(new InvPayload(id + 100 * ClientConfig.invOrder));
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
