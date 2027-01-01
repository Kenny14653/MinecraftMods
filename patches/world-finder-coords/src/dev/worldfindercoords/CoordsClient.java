package dev.worldfindercoords;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.ClientCommands;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.client.message.v1.ClientSendMessageEvents;
import net.minecraft.client.gui.components.Button;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Checkbox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.resources.Identifier;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Adds a "Show coords" checkbox to the World Finder screen, an on-screen coordinates display,
 * and a tracked target (from /locate or /track) with its distance and direction.
 */
public final class CoordsClient implements ClientModInitializer {
    private static final String WORLD_FINDER_SCREEN = "fr.asashiin.worldfinder.client.WorldFinderScreen";
    /** Matches World Finder's "Chat" share: [Trial Chambers] -487 / -28 / 3273 @ minecraft:overworld */
    private static final Pattern SHARE = Pattern.compile(
            "(?:\\[([^\\]]+)\\]\\s*)?(-?\\d+)\\s*/\\s*(-?\\d+)\\s*/\\s*(-?\\d+)(?:\\s*@\\s*([a-z0-9_.-]+:[a-z0-9_./-]+))?");
    private static final Pattern NUMBER = Pattern.compile("-?\\d+");
    private static final String[] ARROWS = {"\u2191", "\u2197", "\u2192", "\u2198", "\u2193", "\u2199", "\u2190", "\u2196"};
    private static final String[] COMPASS = {"N", "NE", "E", "SE", "S", "SW", "W", "NW"};

    private static boolean enabled;
    private static String targetName;
    private static int targetX, targetZ;
    private static boolean hasTarget;
    private static String targetDim = "";
    /** Draw the saved waypoints on World Finder's map. */
    static boolean showPoints = true;

    @Override
    public void onInitializeClient() {
        load();
        MapPoints.register();

        ScreenEvents.AFTER_INIT.register((mc, screen, width, height) -> {
            if (!screen.getClass().getName().equals(WORLD_FINDER_SCREEN)) return;
            Font font = Screens.getFont(screen);
            Component label = Component.literal("Show coords");
            int w = Checkbox.getBoxSize(font) + 4 + font.width(label);
            int margin = width < 400 ? 8 : 12;
            Checkbox box = Checkbox.builder(label, font)
                    .pos(width - margin - w, 2)
                    .selected(enabled)
                    .tooltip(Tooltip.create(Component.literal(
                            "Show your coordinates on screen without pressing F3.\n"
                            + "Click Chat on a structure in World Finder to show it under your coordinates.")))
                    .onValueChange((cb, value) -> {
                        enabled = value;
                        save();
                    })
                    .build();
            Screens.getWidgets(screen).add(box);
            if (hasTarget) {
                int bw = font.width("Clear target") + 10;
                Button clear = Button.builder(Component.literal("Clear target"), b -> {
                            hasTarget = false;
                            save();
                            b.visible = false;
                        })
                        .bounds(width - margin - w - 6 - bw, 2, bw, 16)
                        .tooltip(Tooltip.create(Component.literal("Stop showing " + targetName + " under your coordinates")))
                        .build();
                Screens.getWidgets(screen).add(clear);
            }
            MapPoints.attach(screen, width);
        });

        // When you share a location in chat (World Finder's "Chat" button, or typing "[Name] x / y / z"), track it.
        ClientSendMessageEvents.CHAT.register(CoordsClient::tryTrackShared);

        // Automatically track the result of /locate structure|biome|poi.
        ClientReceiveMessageEvents.GAME.register((message, overlay) -> {
            if (!overlay) tryTrackLocate(message);
        });

        ClientCommandRegistrationCallback.EVENT.register((dispatcher, ctx) -> dispatcher.register(
                ClientCommands.literal("track")
                        .then(ClientCommands.literal("clear").executes(c -> {
                            hasTarget = false;
                            save();
                            c.getSource().sendFeedback(Component.literal("Stopped tracking.").withStyle(ChatFormatting.GRAY));
                            return 1;
                        }))
                        .then(ClientCommands.argument("x", IntegerArgumentType.integer())
                                .then(ClientCommands.argument("z", IntegerArgumentType.integer())
                                        .executes(c -> trackCommand(c, "Target"))
                                        .then(ClientCommands.argument("name", StringArgumentType.greedyString())
                                                .executes(c -> trackCommand(c, StringArgumentType.getString(c, "name"))))))));

        HudElementRegistry.addLast(Identifier.fromNamespaceAndPath("worldfinder", "coords_hud"), (g, delta) -> {
            Minecraft mc = Minecraft.getInstance();
            LocalPlayer p = mc.player;
            if (p == null || (!enabled && !hasTarget)) return;
            boolean f3 = mc.debugEntries.isOverlayVisible();

            List<String> lines = new ArrayList<>();
            List<Integer> colors = new ArrayList<>();
            if (enabled && !f3) {
                lines.add("XYZ: " + p.getBlockX() + " / " + p.getBlockY() + " / " + p.getBlockZ());
                colors.add(0xFFFFFFFF);
                String dir = p.getDirection().getName();
                lines.add("Facing: " + cap(dir) + switch (dir) {
                    case "north" -> " (-Z)";
                    case "south" -> " (+Z)";
                    case "east" -> " (+X)";
                    case "west" -> " (-X)";
                    default -> "";
                });
                colors.add(0xFFE0E0E0);
            }
            if (hasTarget) {
                double dx = targetX + 0.5 - p.getX();
                double dz = targetZ + 0.5 - p.getZ();
                long dist = Math.round(Math.sqrt(dx * dx + dz * dz));
                // Bearing measured clockwise from north (-Z).
                double bearing = Math.toDegrees(Math.atan2(dx, -dz));
                double relative = bearing - (p.getYRot() + 180.0);
                lines.add(targetName + ": " + targetX + " / " + targetZ);
                colors.add(0xFFFFD866);
                String here = mc.level == null ? "" : mc.level.dimension().identifier().toString();
                if (!targetDim.isEmpty() && !targetDim.equals(here)) {
                    lines.add("In the " + prettify(targetDim).replaceFirst("^The ", ""));
                    colors.add(0xFFFFE9A8);
                } else if (dist <= 2) {
                    lines.add("You're here!");
                    colors.add(0xFF7CFF7C);
                } else {
                    lines.add(dist + " blocks " + COMPASS[octant(bearing)] + " " + ARROWS[octant(relative)]);
                    colors.add(0xFFFFE9A8);
                }
            }
            if (!lines.isEmpty()) draw(g, mc.font, p.getActiveEffects().isEmpty() ? 4 : 54, lines, colors);
        });
    }

    private static int trackCommand(CommandContext<FabricClientCommandSource> c, String name) {
        setTarget(name, IntegerArgumentType.getInteger(c, "x"), IntegerArgumentType.getInteger(c, "z"));
        c.getSource().sendFeedback(Component.literal("Tracking " + targetName + " at " + targetX + ", " + targetZ
                + ". Use /track clear to stop.").withStyle(ChatFormatting.GREEN));
        return 1;
    }

    private static void tryTrackShared(String text) {
        Matcher m = SHARE.matcher(text.strip());
        if (!m.matches()) return;
        String name = m.group(1) != null ? m.group(1) : "Target";
        setTarget(name, Integer.parseInt(m.group(2)), Integer.parseInt(m.group(4)));
        targetDim = m.group(5) != null ? m.group(5) : "";
        save();
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null) {
            mc.player.sendSystemMessage(Component.literal("Now tracking " + targetName
                    + " under your coordinates. Clear it from the World Finder screen.").withStyle(ChatFormatting.GRAY));
        }
    }

    private static void tryTrackLocate(Component message) {
        if (!(message.getContents() instanceof TranslatableContents tc)) return;
        String key = tc.getKey();
        if (!key.startsWith("commands.locate.") || !key.endsWith(".success")) return;
        Object[] args = tc.getArgs();
        if (args.length < 2) return;
        String name = args[0] instanceof Component nc ? nc.getString() : String.valueOf(args[0]);
        String coords = args[1] instanceof Component cc ? cc.getString() : String.valueOf(args[1]);
        List<Integer> nums = new ArrayList<>();
        Matcher m = NUMBER.matcher(coords);
        while (m.find()) nums.add(Integer.parseInt(m.group()));
        // Locate gives [x, ~, z] (structures) or [x, y, z] (biomes/POI): first and last numbers are x and z.
        if (nums.size() < 2) return;
        setTarget(prettify(name), nums.get(0), nums.get(nums.size() - 1));
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null) {
            mc.player.sendSystemMessage(Component.literal("Now tracking " + targetName + " on screen. Use /track clear to stop.")
                    .withStyle(ChatFormatting.GRAY));
        }
    }

    static void track(Point p) {
        setTarget(p.name, p.x, p.z);
        targetDim = p.dimension;
        save();
    }

    static boolean isTracking(Point p) {
        return hasTarget && targetX == p.x && targetZ == p.z && p.name.equals(targetName) && p.dimension.equals(targetDim);
    }

    static void untrack() {
        hasTarget = false;
        save();
    }

    private static void setTarget(String name, int x, int z) {
        targetName = name.isBlank() ? "Target" : name.strip();
        targetX = x;
        targetZ = z;
        targetDim = "";
        hasTarget = true;
        save();
    }

    static String prettify(String id) {
        String s = id.startsWith("#") ? id.substring(1) : id;
        int colon = s.indexOf(':');
        if (colon >= 0) s = s.substring(colon + 1);
        int slash = s.lastIndexOf('/');
        if (slash >= 0) s = s.substring(slash + 1);
        StringBuilder out = new StringBuilder();
        for (String part : s.split("_")) {
            if (part.isEmpty()) continue;
            if (!out.isEmpty()) out.append(' ');
            out.append(cap(part));
        }
        return out.isEmpty() ? "Target" : out.toString();
    }

    private static int octant(double degrees) {
        double d = ((degrees % 360) + 360) % 360;
        return (int) Math.round(d / 45.0) % 8;
    }

    private static String cap(String s) {
        return s.isEmpty() ? s : Character.toUpperCase(s.charAt(0)) + s.substring(1);
    }

    private static void draw(GuiGraphicsExtractor g, Font font, int y, List<String> lines, List<Integer> colors) {
        int w = 0;
        for (String l : lines) w = Math.max(w, font.width(l));
        int lh = font.lineHeight + 1;
        int x = g.guiWidth() - w - 4;
        g.fill(x - 2, y - 2, x + w + 2, y + lh * lines.size(), 0x80000000);
        for (int i = 0; i < lines.size(); i++) g.text(font, lines.get(i), x, y + i * lh, colors.get(i), true);
    }

    private static Path file() {
        return FabricLoader.getInstance().getConfigDir().resolve("worldfinder-coords.txt");
    }

    private static void load() {
        try {
            if (!Files.exists(file())) return;
            List<String> l = Files.readAllLines(file());
            enabled = !l.isEmpty() && l.get(0).trim().toLowerCase(Locale.ROOT).equals("true");
            showPoints = l.size() < 6 || !l.get(5).trim().equals("false");
            if (l.size() >= 4 && !l.get(1).isBlank()) {
                targetX = Integer.parseInt(l.get(1).trim());
                targetZ = Integer.parseInt(l.get(2).trim());
                targetName = l.get(3);
                targetDim = l.size() >= 5 ? l.get(4).trim() : "";
                hasTarget = true;
            }
        } catch (Exception e) {
            hasTarget = false;
        }
    }

    static void save() {
        try {
            String t = hasTarget ? targetX + "\n" + targetZ + "\n" + targetName + "\n" + targetDim : "\n\n\n";
            Files.writeString(file(), enabled + "\n" + t + "\n" + showPoints + "\n");
        } catch (Exception ignored) {
        }
    }
}
