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
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;

import java.lang.reflect.Field;

/** Sort and Stack buttons inside every chest-like screen, plus a key that sorts the open or looked-at chest. */
public final class ChestSort {
    private static KeyMapping sortKey;
    private static final Field LEFT = field("leftPos"), TOP = field("topPos"), WIDTH = field("imageWidth"), HOVERED = field("hoveredSlot");

    private ChestSort() {}

    static void register() {
        sortKey = KeyMappingHelper.registerKeyMapping(new KeyMapping(
                "key.itemgiver.sort", InputConstants.Type.KEYSYM, 82 /* R */, KeyMapping.Category.MISC));

        ScreenEvents.AFTER_INIT.register((mc, screen, width, height) -> {
            if (!(screen instanceof AbstractContainerScreen<?> cs) || screen instanceof CreativeModeInventoryScreen || mc.player == null) return;
            if (Sorter.storageSlots(cs.getMenu(), mc.player).isEmpty()) return;
            ClientConfig.load();
            if (ClientConfig.chestButtons && ClientPlayNetworking.canSend(InvPayload.TYPE)) addButtons(cs);
            ScreenKeyboardEvents.allowKeyPress(screen).register((s, event) -> {
                if (!sortKey.matches(event) || typing(s)) return true;
                // Over your own inventory it sorts that, anywhere else it sorts the chest.
                Slot over = (Slot) get(HOVERED, s, null);
                send(over != null && over.container instanceof Inventory ? ServerOps.SORT_MAIN : ServerOps.SORT_OPEN);
                return false;
            });
        });

        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            while (sortKey.consumeClick()) {
                if (mc.player != null && mc.gui.screen() == null) send(ServerOps.SORT_LOOK);
            }
        });
    }

    private static void addButtons(AbstractContainerScreen<?> cs) {
        int w = (Integer) get(WIDTH, cs, 176);
        int left = (Integer) get(LEFT, cs, (cs.width - w) / 2);
        int top = (Integer) get(TOP, cs, 20);
        int right = left + w - 7;
        String key = sortKey.isUnbound() ? "" : " (" + sortKey.getTranslatedKeyMessage().getString() + ")";
        Screens.getWidgets(cs).add(Button.builder(Component.literal("Stack"), b -> send(ServerOps.STACK_OPEN))
                .bounds(right - 34, top + 4, 34, 12)
                .tooltip(Tooltip.create(Component.literal("Merge matching items into full stacks without moving things around"))).build());
        Screens.getWidgets(cs).add(Button.builder(Component.literal("Sort"), b -> send(ServerOps.SORT_OPEN))
                .bounds(right - 34 - 2 - 30, top + 4, 30, 12)
                .tooltip(Tooltip.create(Component.literal("Merge and sort everything in here" + key
                        + ".\nChange the order on Item Giver's Inventory page."))).build());
    }

    private static boolean typing(Screen s) {
        return s.getFocused() instanceof EditBox box && box.canConsumeInput();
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

    private static Field field(String name) {
        try {
            Field f = AbstractContainerScreen.class.getDeclaredField(name);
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
