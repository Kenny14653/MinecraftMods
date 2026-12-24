package dev.effectmenu.client;

import dev.effectmenu.RemovePayload;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.level.Level;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

/** Runs automation every second: keep effects, auto-remove harmful ones, rotation, conditions, join and respawn. */
public final class AutoRunner {
    public static final class Timer {
        public final String label;
        public int ticksLeft;
        final Runnable action;

        Timer(String label, int ticks, Runnable action) { this.label = label; this.ticksLeft = ticks; this.action = action; }
    }

    public static final List<Timer> timers = new ArrayList<>();
    private static int tick, joinDelay = -1, respawnDelay = -1, rotationIndex, rotationTimer;
    private static String rotationLast;
    private static LocalPlayer lastPlayer;
    private static boolean wasDead;
    private static List<Spec> deathSnapshot = new ArrayList<>();
    private static final Map<String, Integer> conditionCooldown = new HashMap<>();
    private static final Map<String, Boolean> warned = new HashMap<>();

    private AutoRunner() {}

    /** The world or server this is, used for per-world automation. */
    public static String worldKey() {
        Minecraft mc = Minecraft.getInstance();
        try {
            if (mc.getSingleplayerServer() != null) return "world:" + mc.getSingleplayerServer().getWorldData().getLevelName();
            if (mc.getCurrentServer() != null) return "server:" + mc.getCurrentServer().ip;
        } catch (Exception ignored) {
        }
        return "unknown";
    }

    public static String worldName() {
        String k = worldKey();
        return k.contains(":") ? k.substring(k.indexOf(':') + 1) : k;
    }

    /** The automation settings in use here: this world's own, or the shared ones. */
    public static Automation current() {
        Config c = Config.get();
        Automation own = c.automation.get(worldKey());
        return own != null ? own : c.automation.get("*");
    }

    public static boolean worldHasOwn() { return Config.get().automation.containsKey(worldKey()); }

    public static void setWorldOwn(boolean own) {
        Config c = Config.get();
        if (own) c.automation.put(worldKey(), c.automation.get("*").copy());
        else c.automation.remove(worldKey());
        Config.save();
    }

    public static void schedule(String label, int seconds, Runnable action) {
        timers.add(new Timer(label, Math.max(1, seconds) * 20, action));
    }

    public static void onJoin() {
        joinDelay = 40;
        Net.allowed = true;
        timers.clear();
        lastPlayer = null;
        wasDead = false;
        Net.requestStatus();
    }

    public static void tick(Minecraft mc) {
        LocalPlayer p = mc.player;
        if (p == null) return;
        tick++;

        // Timers run even when automation is off: they were set by hand.
        for (Iterator<Timer> it = timers.iterator(); it.hasNext(); ) {
            Timer t = it.next();
            if (--t.ticksLeft <= 0) {
                it.remove();
                t.action.run();
            }
        }

        // Death and respawn
        if (p != lastPlayer) {
            if (lastPlayer != null && wasDead) respawnDelay = 20;
            lastPlayer = p;
            wasDead = false;
        }
        if (p.isDeadOrDying() && !wasDead) {
            wasDead = true;
            deathSnapshot = new ArrayList<>();
            Actions.active().forEach((id, i) -> deathSnapshot.add(Actions.specOf(id, i)));
        }

        warnings(mc);

        Automation a = current();
        if (a == null || !a.enabled || !Net.allowed || !Net.available()) return;

        if (joinDelay > 0 && --joinDelay == 0) runPreset(a.onJoin, "On join");
        if (respawnDelay > 0 && --respawnDelay == 0) {
            if (a.restoreOnRespawn && !deathSnapshot.isEmpty()) Net.apply(deathSnapshot, "Restored effects after respawning", "", false);
            runPreset(a.onRespawn, "On respawn");
        }
        if (tick % 20 != 0) return;

        Map<String, MobEffectInstance> active = Actions.active();

        // Keep effects active
        List<Spec> refresh = new ArrayList<>();
        for (Spec s : a.keep) {
            MobEffectInstance i = active.get(s.id);
            if (i == null || (!i.isInfiniteDuration() && i.getDuration() <= 100)) refresh.add(s);
        }
        if (!refresh.isEmpty()) Net.apply(refresh, "Kept active", "", false);

        // Remove harmful effects
        if (a.removeHarmful && active.values().stream().anyMatch(Actions::harmful)) {
            Net.remove(RemovePayload.HARMFUL, List.of(), "Auto-removed harmful effects", "");
        }

        // Rotation
        Preset rot = Config.findPreset(a.rotation);
        if (rot != null && !rot.effects.isEmpty()) {
            if (rotationTimer <= 0) {
                if (rotationLast != null) Net.remove(RemovePayload.LISTED, List.of(rotationLast), "Rotation", "");
                Spec next = rot.effects.get(Math.floorMod(rotationIndex++, rot.effects.size())).copy();
                if (next.seconds >= 0) next.seconds = Math.max(next.seconds, a.rotationSeconds + 2);
                Net.apply(List.of(next), "Rotation", "", false);
                rotationLast = next.id;
                rotationTimer = Math.max(5, a.rotationSeconds);
            }
            rotationTimer--;
        } else {
            rotationLast = null;
        }

        // Conditions
        condition("health", p.getHealth() <= a.lowHealthHearts * 2, a.lowHealth);
        condition("water", p.isInWater(), a.inWater);
        condition("fire", p.isOnFire(), a.onFire);
        condition("nether", p.level().dimension() == Level.NETHER, a.inNether);
        condition("night", p.level().dimension() == Level.OVERWORLD && p.level().isDarkOutside(), a.atNight);
    }

    private static void condition(String key, boolean on, String presetName) {
        int cd = conditionCooldown.getOrDefault(key, 0);
        if (cd > 0) conditionCooldown.put(key, cd - 1);
        if (!on || cd > 0) return;
        Preset preset = Config.findPreset(presetName);
        if (preset == null || preset.effects.isEmpty() || Actions.presetActive(preset)) return;
        Net.apply(preset.effects, "Condition (" + key + "): " + preset.name, "", false);
        conditionCooldown.put(key, 5);
    }

    private static void runPreset(String name, String why) {
        Preset preset = Config.findPreset(name);
        if (preset != null) Net.apply(preset.effects, why + ": " + preset.name, "", false);
    }

    /** "Runs out in 5 seconds" warnings for the HUD option. */
    private static void warnings(Minecraft mc) {
        if (!Config.get().hudWarnings || mc.player == null) return;
        Map<String, MobEffectInstance> active = Actions.active();
        warned.keySet().removeIf(k -> !active.containsKey(k));
        active.forEach((id, i) -> {
            if (i.isInfiniteDuration() || Config.get().hudHidden.contains(id)) return;
            if (i.getDuration() > 110) warned.remove(id);
            else if (i.getDuration() <= 100 && i.getDuration() > 20 && !warned.containsKey(id)) {
                warned.put(id, true);
                mc.player.sendOverlayMessage(net.minecraft.network.chat.Component.literal(
                        Catalog.name(id) + " runs out in 5 seconds").withStyle(net.minecraft.ChatFormatting.YELLOW));
            }
        });
    }
}
