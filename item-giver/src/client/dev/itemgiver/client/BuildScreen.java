package dev.itemgiver.client;

import dev.itemgiver.BlockPlacerItem;
import dev.itemgiver.BuildPayload;
import dev.itemgiver.BuildShape;
import dev.itemgiver.ItemGiver;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.commands.arguments.blocks.BlockStateParser;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

/** Build tools: fill, walls, spheres, cylinders, lines and replace, with block states and undo. */
public class BuildScreen extends BaseScreen {
    private EditBox blockBox, replaceBox, radiusBox, heightBox;
    private Button buildButton;
    private long confirmUntil;
    private int x0, w;

    public BuildScreen() { super("Item Giver: Build tools"); }

    private BuildShape shape() { return BuildShape.byId(ClientConfig.buildShape); }

    /** The block the crosshair is on, or null. */
    public static BlockPos lookedAt() {
        Minecraft mc = Minecraft.getInstance();
        HitResult h = mc.hitResult;
        if (h instanceof BlockHitResult b && h.getType() == HitResult.Type.BLOCK) return b.getBlockPos().immutable();
        return null;
    }

    @Override
    protected void init() {
        ClientConfig.load();
        addNav(3);
        w = Math.min(420, width - 20);
        x0 = (width - w) / 2;
        int y = 24;
        int half = (w - 4) / 2;
        addRenderableWidget(Button.builder(Component.literal("Shape: " + shape().label), b -> {
            ClientConfig.buildShape = shape().next().ordinal();
            ClientConfig.save();
            rebuildWidgets();
        }).bounds(x0, y, half, 18).build());
        addRenderableWidget(Button.builder(Component.literal("Undo last build"), b -> send(new BuildPayload(-1, BlockPos.ZERO, BlockPos.ZERO, 0, 0, "", "")))
                .bounds(x0 + half + 4, y, half, 18).tooltip(Tooltip.create(Component.literal("Puts back what your last build changed (up to 5 steps)"))).build());
        y += 30;

        int bw = 74;
        String p1 = shape().usesBox ? "Pos 1" : "Center";
        posButtons(y, p1, true, bw);
        y += 22;
        if (shape().usesBox) {
            posButtons(y, "Pos 2", false, bw);
        } else {
            radiusBox = num(x0 + 50, y, "Radius", ClientConfig.buildRadius, s -> ClientConfig.buildRadius = parseInt(s, 5, 0, 200));
            if (shape() == BuildShape.CYLINDER || shape() == BuildShape.HOLLOW_CYLINDER) {
                heightBox = num(x0 + 160, y, "Height", ClientConfig.buildHeight, s -> ClientConfig.buildHeight = parseInt(s, 5, 1, 400));
            }
        }
        y += 30;

        if (shape() != BuildShape.CLEAR) {
            blockBox = new EditBox(font, x0 + 50, y, w - 50 - 2 * (bw + 3), 18, Component.literal("Block"));
            blockBox.setMaxLength(256);
            blockBox.setValue(ClientConfig.buildBlock);
            blockBox.setResponder(s -> ClientConfig.buildBlock = s);
            blockBox.setTooltip(Tooltip.create(Component.literal(
                    "Block ID, with optional states, like minecraft:oak_stairs[facing=east,half=top]")));
            addRenderableWidget(blockBox);
            addRenderableWidget(Button.builder(Component.literal("Held block"), b -> {
                String held = heldBlock();
                if (held == null) toast("You're not holding a block");
                else blockBox.setValue(held);
            }).bounds(x0 + w - 2 * bw - 3, y, bw, 18).tooltip(Tooltip.create(Component.literal("Use the block in your main hand"))).build());
            addRenderableWidget(Button.builder(Component.literal("Copy looked"), b -> {
                String s = lookedState();
                if (s == null) toast("Look at a block first");
                else blockBox.setValue(s);
            }).bounds(x0 + w - bw, y, bw, 18).tooltip(Tooltip.create(Component.literal(
                    "Copy the block you're looking at, including its rotation and other states"))).build());
            y += 24;
        }
        if (shape() == BuildShape.REPLACE) {
            replaceBox = new EditBox(font, x0 + 50, y, w - 50 - bw - 3, 18, Component.literal("Replace"));
            replaceBox.setMaxLength(256);
            replaceBox.setHint(Component.literal("Only replace this block (empty = anything solid)").withStyle(ChatFormatting.DARK_GRAY));
            replaceBox.setValue(ClientConfig.replaceBlock);
            replaceBox.setResponder(s -> ClientConfig.replaceBlock = s);
            addRenderableWidget(replaceBox);
            addRenderableWidget(Button.builder(Component.literal("Copy looked"), b -> {
                String s = lookedState();
                if (s == null) toast("Look at a block first");
                else replaceBox.setValue(s.contains("[") ? s.substring(0, s.indexOf('[')) : s);
            }).bounds(x0 + w - bw, y, bw, 18).build());
            y += 24;
        }
        y += 18;
        buildButton = addRenderableWidget(Button.builder(Component.literal("Build").withStyle(ChatFormatting.GREEN), b -> build())
                .bounds(x0, y, w, 20).build());
    }

    private void posButtons(int y, String label, boolean first, int bw) {
        addRenderableWidget(Button.builder(Component.literal("Looked-at"), b -> {
            BlockPos p = lookedAt();
            if (p == null) { toast("Look at a block first"); return; }
            set(first, p);
        }).bounds(x0 + w - 2 * bw - 3, y, bw, 18).build());
        addRenderableWidget(Button.builder(Component.literal("My feet"), b -> set(first, minecraft.player.blockPosition()))
                .bounds(x0 + w - bw, y, bw, 18).build());
    }

    private void set(boolean first, BlockPos p) {
        if (first) ClientConfig.pos1 = p; else ClientConfig.pos2 = p;
    }

    private EditBox num(int x, int y, String hint, int value, java.util.function.Consumer<String> r) {
        EditBox b = new EditBox(font, x, y, 50, 18, Component.literal(hint));
        b.setMaxLength(4);
        b.setValue(String.valueOf(value));
        b.setResponder(r);
        return addRenderableWidget(b);
    }

    private String heldBlock() {
        ItemStack s = minecraft.player.getMainHandItem();
        Block b = null;
        if (s.getItem() instanceof BlockItem bi) b = bi.getBlock();
        else if (s.getItem() == ItemGiver.BLOCK_PLACER) b = BlockPlacerItem.blockOf(s);
        return b == null ? null : BuiltInRegistries.BLOCK.getKey(b).toString();
    }

    private String lookedState() {
        BlockPos p = lookedAt();
        return p == null ? null : BlockStateParser.serialize(minecraft.level.getBlockState(p));
    }

    private String blockError(String s, boolean allowEmpty) {
        if (s == null || s.isBlank()) return allowEmpty ? null : "Type a block";
        try {
            BlockStateParser.parseForBlock(minecraft.level.registryAccess().lookupOrThrow(Registries.BLOCK), s.trim(), false);
            return null;
        } catch (Exception e) {
            return "Unknown block or state";
        }
    }

    private BlockPos second() {
        return shape().usesBox ? ClientConfig.pos2 : ClientConfig.pos1;
    }

    private long estimate() {
        if (ClientConfig.pos1 == null || second() == null) return -1;
        return shape().estimate(ClientConfig.pos1, second(), ClientConfig.buildRadius, ClientConfig.buildHeight);
    }

    private void build() {
        if (ClientConfig.pos1 == null || second() == null) { toast("Set the positions first"); return; }
        String err = shape() == BuildShape.CLEAR ? null : blockError(ClientConfig.buildBlock, false);
        if (err == null && shape() == BuildShape.REPLACE) err = blockError(ClientConfig.replaceBlock, true);
        if (err != null) { toast(err); return; }
        long est = estimate();
        if (est > 50000 && System.currentTimeMillis() > confirmUntil) {
            confirmUntil = System.currentTimeMillis() + 4000;
            buildButton.setMessage(Component.literal("About " + est + " blocks. Click again to confirm").withStyle(ChatFormatting.RED));
            return;
        }
        confirmUntil = 0;
        buildButton.setMessage(Component.literal("Build").withStyle(ChatFormatting.GREEN));
        ClientConfig.save();
        send(new BuildPayload(shape().ordinal(), ClientConfig.pos1, second(), ClientConfig.buildRadius, ClientConfig.buildHeight,
                ClientConfig.buildBlock, ClientConfig.replaceBlock));
    }

    private void send(BuildPayload p) {
        if (!ClientPlayNetworking.canSend(BuildPayload.TYPE)) { toast("This server doesn't have Item Giver 2.1"); return; }
        ClientPlayNetworking.send(p);
    }

    private static String fmt(BlockPos p) { return p == null ? "not set" : p.getX() + ", " + p.getY() + ", " + p.getZ(); }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float partial) {
        super.extractRenderState(g, mx, my, partial);
        drawTitle(g);
        if (confirmUntil > 0 && System.currentTimeMillis() > confirmUntil) {
            confirmUntil = 0;
            buildButton.setMessage(Component.literal("Build").withStyle(ChatFormatting.GREEN));
        }
        int y = 54;
        g.text(font, (shape().usesBox ? "Pos 1: " : "Center: ") + fmt(ClientConfig.pos1), x0, y + 5, ClientConfig.pos1 == null ? 0xFFFF8080 : 0xFFFFFFFF);
        y += 22;
        if (shape().usesBox) {
            g.text(font, "Pos 2: " + fmt(ClientConfig.pos2), x0, y + 5, ClientConfig.pos2 == null ? 0xFFFF8080 : 0xFFFFFFFF);
        } else {
            g.text(font, "Radius", x0, y + 5, 0xFFAAAAAA);
            if (heightBox != null) g.text(font, "Height", x0 + 112, y + 5, 0xFFAAAAAA);
        }
        y += 30;
        if (blockBox != null) {
            g.text(font, "Block", x0, y + 5, 0xFFAAAAAA);
            String err = blockError(blockBox.getValue(), false);
            if (err != null) g.text(font, err, x0 + 50, y + 20, 0xFFFF8080);
            y += 24;
        }
        if (replaceBox != null) {
            g.text(font, "Replace", x0, y + 5, 0xFFAAAAAA);
            String err = blockError(replaceBox.getValue(), true);
            if (err != null) g.text(font, err, x0 + 50, y + 20, 0xFFFF8080);
            y += 24;
        }
        long est = estimate();
        String info;
        if (est < 0) info = "Set the positions to see the size.";
        else if (shape().usesBox) {
            BlockPos a = ClientConfig.pos1, b = ClientConfig.pos2;
            info = "Size " + (Math.abs(a.getX() - b.getX()) + 1) + " x " + (Math.abs(a.getY() - b.getY()) + 1) + " x "
                    + (Math.abs(a.getZ() - b.getZ()) + 1) + "  (about " + est + " blocks)";
        } else info = "About " + est + " blocks";
        g.text(font, info, x0, y + 4, 0xFFAAAAAA);

        int hy = height - 34;
        g.text(font, "Tip: press [ or ] in game to set Pos 1 / Pos 2 to the block you're looking at.", x0, hy, 0xFF777777);
        g.text(font, "Builds replace blocks without dropping them. Undo keeps your last 5 builds.", x0, hy + 11, 0xFF777777);
        drawToast(g, width / 2, height - 52);
    }
}
