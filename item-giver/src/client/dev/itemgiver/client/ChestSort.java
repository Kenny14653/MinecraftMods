package dev.itemgiver.client;

import com.mojang.blaze3d.platform.InputConstants;
import dev.itemgiver.InvPayload;
import dev.itemgiver.ServerOps;
import dev.itemgiver.Sorter;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenKeyboardEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.minecraft.ChatFormatting;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.client.gui.screens.recipebook.RecipeBookComponent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.inventory.Slot;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;

/** Sort and Stack buttons inside every chest-like screen, plus a key that sorts your inventory, the open chest or the looked-at chest. */
public final class ChestSort {
    private static KeyMapping sortKey;
    private static final Field LEFT = field("leftPos"), TOP = field("topPos"), WIDTH = field("imageWidth"),
            HEIGHT = field("imageHeight"), LABEL_Y = field("inventoryLabelY"), HOVERED = field("hoveredSlot"),
            RECIPE_SEARCH = field(RecipeBookComponent.class, "searchBox");

    private ChestSort() {}

    static void register() {
        sortKey = KeyMappingHelper.registerKeyMapping(new KeyMapping(
                "key.itemgiver.sort", InputConstants.Type.KEYSYM, 82 /* R */, KeyMapping.Category.MISC));

        ScreenEvents.AFTER_INIT.register((mc, screen, width, height) -> {
            if (!(screen instanceof AbstractContainerScreen<?> cs) || mc.player == null) return;
            ClientConfig.load();
            if (ClientConfig.chestButtons && isStorage(cs, mc.player) && ClientPlayNetworking.canSend(InvPayload.TYPE)) addButtons(cs);
            ScreenKeyboardEvents.allowKeyPress(screen).register((s, event) -> {
                if (!sortKey.matches(event) || typing(s)) return true;
                Player player = Minecraft.getInstance().player;
                int action = player == null ? -1 : actionFor((AbstractContainerScreen<?>) s, player);
                if (action < 0) return true;
                send(action);
                return false;
            });
        });

        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            while (sortKey.consumeClick()) {
                if (mc.player != null && mc.gui.screen() == null) send(ServerOps.SORT_LOOK);
            }
        });
    }

    private static final int SORT_W = 30, STACK_W = 34, GAP = 2, TOTAL = SORT_W + GAP + STACK_W, H = 11;

    private static void addButtons(AbstractContainerScreen<?> cs) {
        int w = (Integer) get(WIDTH, cs, 176);
        int h = (Integer) get(HEIGHT, cs, 166);
        int left = (Integer) get(LEFT, cs, (cs.width - w) / 2);
        int top = (Integer) get(TOP, cs, (cs.height - h) / 2);
        int label = (Integer) get(LABEL_Y, cs, h - 94);
        // Everything already on the screen: other mods' buttons (Wurst puts Steal and Store in the title row) and slots.
        List<int[]> taken = new ArrayList<>();
        for (AbstractWidget o : Screens.getWidgets(cs)) {
            if (o.visible) taken.add(new int[]{o.getX(), o.getY(), o.getWidth(), o.getHeight()});
        }
        for (Slot s : cs.getMenu().slots) taken.add(new int[]{left + s.x - 1, top + s.y - 1, 18, 18});
        int[] at = place(left, top, w, h, label, cs.width, cs.height, taken);
        if (at == null) return; // No free room: the sort key still works.
        String key = sortKey.isUnbound() ? "" : " (" + sortKey.getTranslatedKeyMessage().getString() + ")";
        Screens.getWidgets(cs).add(Button.builder(Component.literal("Sort"), b -> send(ServerOps.SORT_OPEN))
                .bounds(at[0], at[1], SORT_W, H)
                .tooltip(Tooltip.create(Component.literal("Merge and sort everything in here" + key
                        + ".\nChange the order on Item Giver's Inventory page."))).build());
        Screens.getWidgets(cs).add(Button.builder(Component.literal("Stack"), b -> send(ServerOps.STACK_OPEN))
                .bounds(at[0] + SORT_W + GAP, at[1], STACK_W, H)
                .tooltip(Tooltip.create(Component.literal("Merge matching items into full stacks without moving things around"))).build());
    }

    /**
     * Picks the first free spot for the buttons: beside the "Inventory" label, in the title row, above the
     * window, below it, or to its right. Null if all of them are taken.
     */
    static int[] place(int left, int top, int w, int h, int label, int screenW, int screenH, List<int[]> taken) {
        int x = left + w - 7 - TOTAL;
        int[][] spots = {{x, top + label - 1}, {x, top + 4}, {x, top - H - 2}, {x, top + h + 2}, {left + w + 3, top + 4}};
        for (int[] s : spots) {
            if (s[0] < 0 || s[1] < 0 || s[0] + TOTAL > screenW || s[1] + H > screenH) continue;
            boolean free = true;
            for (int[] t : taken) {
                if (s[0] < t[0] + t[2] && t[0] < s[0] + TOTAL && s[1] < t[1] + t[3] && t[1] < s[1] + H) { free = false; break; }
            }
            if (free) return s;
        }
        return null;
    }

    private static boolean isStorage(AbstractContainerScreen<?> cs, Player player) {
        return !(cs instanceof CreativeModeInventoryScreen) && !Sorter.storageSlots(cs.getMenu(), player).isEmpty();
    }

    /** What the sort key does in this screen, or -1 for nothing. */
    private static int actionFor(AbstractContainerScreen<?> cs, Player player) {
        // Your own inventory screen: anywhere on it.
        if (cs instanceof CreativeModeInventoryScreen creative) return creative.isInventoryOpen() ? ServerOps.SORT_MAIN : -1;
        if (cs.getMenu() instanceof InventoryMenu) return ServerOps.SORT_MAIN;
        // Over your own items in any other screen it sorts those, and anywhere else in a chest it sorts the chest.
        Slot over = (Slot) get(HOVERED, cs, null);
        if (over != null && over.container instanceof Inventory) return ServerOps.SORT_MAIN;
        return isStorage(cs, player) ? ServerOps.SORT_OPEN : -1;
    }

    /** True while you're typing in a text box: the recipe book search, an anvil's name box, another mod's search... */
    static boolean typing(Screen s) {
        if (s.getFocused() instanceof EditBox box && box.canConsumeInput()) return true;
        for (Class<?> c = s.getClass(); c != null && c != Screen.class; c = c.getSuperclass()) {
            for (Field f : c.getDeclaredFields()) {
                try {
                    if (EditBox.class.isAssignableFrom(f.getType())) {
                        f.setAccessible(true);
                        if (f.get(s) instanceof EditBox box && box.canConsumeInput()) return true;
                    } else if (RecipeBookComponent.class.isAssignableFrom(f.getType())) {
                        f.setAccessible(true);
                        if (RECIPE_SEARCH != null && f.get(s) instanceof RecipeBookComponent<?> book && book.isVisible()
                                && RECIPE_SEARCH.get(book) instanceof EditBox box && box.canConsumeInput()) return true;
                    }
                } catch (Exception ignored) {
                }
            }
        }
        return false;
    }

    private static void send(int action) {
        ClientConfig.load();
        if (ClientPlayNetworking.canSend(InvPayload.TYPE)) {
            ClientPlayNetworking.send(new InvPayload(action + ServerOps.ORDER_STEP * ClientConfig.invOrder));
        } else {
            Minecraft mc = Minecraft.getInstance();
            if (mc.player != null) mc.player.sendOverlayMessage(Component.literal("[Item Giver] This server doesn't have Item Giver").withStyle(ChatFormatting.YELLOW));
        }
    }

    private static Field field(String name) { return field(AbstractContainerScreen.class, name); }

    private static Field field(Class<?> owner, String name) {
        try {
            Field f = owner.getDeclaredField(name);
            f.setAccessible(true);
            return f;
        } catch (Exception e) {
            return null;
        }
    }

    private static Object get(Field f, Object o, Object fallback) {
        try {
            return f == null ? fallback : f.get(o);
        } catch (Exception e) {
            return fallback;
        }
    }
}
