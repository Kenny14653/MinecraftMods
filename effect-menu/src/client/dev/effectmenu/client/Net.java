package dev.effectmenu.client;

import dev.effectmenu.AdminPayload;
import dev.effectmenu.ApplyPayload;
import dev.effectmenu.EffectSpec;
import dev.effectmenu.RemovePayload;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/** Sends requests to the server and keeps the session history. */
public final class Net {
    /** Who effects are for: "" = yourself. Not saved between sessions. */
    public static String target = "";
    /** False after the server says this player can't use Effect Menu (automation pauses). */
    public static boolean allowed = true;
    public static final List<String> history = new ArrayList<>();
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm:ss");

    private Net() {}

    public static boolean available() {
        return ClientPlayNetworking.canSend(ApplyPayload.TYPE);
    }

    private static boolean check() {
        if (available()) return true;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null) mc.player.sendSystemMessage(Component.literal(
                "[Effect Menu] This server doesn't have Effect Menu 2.0 installed.").withStyle(ChatFormatting.RED));
        return false;
    }

    private static void log(String s) {
        history.add(0, LocalTime.now().format(TIME) + "  " + s + (target.isEmpty() ? "" : " (for " + target + ")"));
        while (history.size() > 200) history.remove(history.size() - 1);
    }

    public static void apply(List<Spec> specs, String why) { apply(specs, why, target, true); }

    public static void apply(List<Spec> specs, String why, String forWho, boolean record) {
        if (specs.isEmpty() || !check()) return;
        List<EffectSpec> out = new ArrayList<>();
        for (Spec s : specs) if (s.id != null) out.add(s.toNet());
        ClientPlayNetworking.send(new ApplyPayload(forWho == null ? "" : forWho, out));
        if (record) {
            for (Spec s : specs) Config.addRecent(s);
            Config.save();
        }
        StringBuilder sb = new StringBuilder(why).append(": ");
        for (int i = 0; i < specs.size() && i < 4; i++) {
            Spec s = specs.get(i);
            sb.append(i > 0 ? ", " : "").append(Catalog.name(s.id)).append(' ').append(Spec.roman(s.level))
                    .append(" (").append(Spec.durationText(s.seconds)).append(')');
        }
        if (specs.size() > 4) sb.append(" +").append(specs.size() - 4).append(" more");
        log(sb.toString());
    }

    public static void remove(int mode, List<String> ids, String why) { remove(mode, ids, why, target); }

    public static void remove(int mode, List<String> ids, String why, String forWho) {
        if (!check()) return;
        ClientPlayNetworking.send(new RemovePayload(forWho == null ? "" : forWho, mode, ids == null ? List.of() : ids));
        log(why);
    }

    public static void requestStatus() {
        if (ClientPlayNetworking.canSend(AdminPayload.TYPE)) ClientPlayNetworking.send(new AdminPayload(""));
    }

    public static String command(Spec s) {
        String dur = s.seconds < 0 ? "infinite" : String.valueOf(Math.max(1, s.seconds));
        String who = target.isEmpty() ? "@s" : target;
        return "/effect give " + who + " " + s.id + " " + dur + " " + Math.max(0, s.level - 1) + " " + (!s.particles);
    }
}
