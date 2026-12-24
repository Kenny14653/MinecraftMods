package net.anas.maxenchantmod.client;

import net.minecraft.client.Minecraft;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.EnchantmentTags;
import net.minecraft.world.item.enchantment.Enchantment;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Every enchantment the server knows (other mods' too), with a category and a description. */
public final class Catalog {
    public record Info(Holder.Reference<Enchantment> holder, String id, String namespace, String name, int normalMax,
                       String category, boolean curse, String description, String search) {}

    public static final LinkedHashMap<String, String> CATEGORIES = new LinkedHashMap<>();
    static {
        CATEGORIES.put("melee", "Melee");
        CATEGORIES.put("ranged", "Bows & crossbows");
        CATEGORIES.put("armor", "Armor");
        CATEGORIES.put("tools", "Tools");
        CATEGORIES.put("trident", "Trident");
        CATEGORIES.put("fishing", "Fishing");
        CATEGORIES.put("other", "Other");
        CATEGORIES.put("curse", "Curses");
        CATEGORIES.put("modded", "Modded");
    }

    private static final Map<String, String> DESC = new HashMap<>();
    private static void d(String path, String text) { DESC.put("minecraft:" + path, text); }
    static {
        d("protection", "Less damage from almost everything (4% per level, up to 80% total).");
        d("fire_protection", "Less fire damage and shorter burning.");
        d("feather_falling", "Less fall damage.");
        d("blast_protection", "Less explosion damage and knockback.");
        d("projectile_protection", "Less damage from arrows, tridents and fireballs.");
        d("respiration", "Breathe longer underwater and see better there.");
        d("aqua_affinity", "Mine at normal speed underwater.");
        d("thorns", "Hurts mobs that hit you.");
        d("depth_strider", "Walk faster underwater.");
        d("frost_walker", "Freezes water into ice as you walk.");
        d("binding_curse", "Curse: armor can't be taken off.");
        d("soul_speed", "Walk faster on soul sand and soul soil.");
        d("swift_sneak", "Move faster while sneaking.");
        d("sharpness", "More damage to everything.");
        d("smite", "More damage to undead mobs like zombies and skeletons.");
        d("bane_of_arthropods", "More damage to spiders, bees and other arthropods, and slows them.");
        d("knockback", "Knocks mobs further back.");
        d("fire_aspect", "Sets what you hit on fire.");
        d("looting", "Mobs drop more loot.");
        d("sweeping_edge", "Sweep attacks hit harder.");
        d("efficiency", "Mine faster.");
        d("silk_touch", "Mined blocks drop themselves (glass, ores, grass...).");
        d("unbreaking", "The item loses durability more slowly.");
        d("fortune", "More drops from ores and crops.");
        d("power", "Arrows do more damage.");
        d("punch", "Arrows knock mobs back further.");
        d("flame", "Arrows set mobs on fire.");
        d("infinity", "Shoot without using arrows (you need one).");
        d("luck_of_the_sea", "Better treasure when fishing.");
        d("lure", "Fish bite sooner. Above 5 fish stop biting.");
        d("loyalty", "The trident flies back to you.");
        d("impaling", "More trident damage to water mobs (and mobs in rain or water).");
        d("riptide", "Throwing the trident in water or rain launches you with it.");
        d("channeling", "The trident calls lightning during thunderstorms.");
        d("multishot", "Shoots extra arrows at once.");
        d("quick_charge", "The crossbow loads faster. Above 5 it can't load at all.");
        d("piercing", "Arrows go through several mobs.");
        d("density", "The mace hits harder for every block you fall.");
        d("breach", "Mace hits ignore some of the target's armor.");
        d("wind_burst", "A mace smash bounces you back up into the air.");
        d("lunge", "Spear attacks launch you forward.");
        d("mending", "Experience orbs repair the item.");
        d("vanishing_curse", "Curse: the item disappears when you die.");
    }

    private static List<Info> all;
    private static Object builtFor;

    private Catalog() {}

    public static List<Info> all() {
        Minecraft mc = Minecraft.getInstance();
        Object key = mc.level == null ? null : mc.level.registryAccess();
        if (all == null || key != builtFor) {
            all = new ArrayList<>();
            if (mc.level != null) {
                mc.level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).listElements().forEach(h -> {
                    String id = h.key().identifier().toString();
                    String ns = h.key().identifier().getNamespace();
                    boolean curse = h.is(EnchantmentTags.CURSE);
                    String cat = curse ? "curse" : category(h.value());
                    String name = h.value().description().getString();
                    String desc = DESC.getOrDefault(id, "Added by the mod \"" + ns + "\".");
                    all.add(new Info(h, id, ns, name, h.value().definition().maxLevel(), cat, curse, desc,
                            (name + " " + id + " " + desc + " " + CATEGORIES.getOrDefault(cat, "")).toLowerCase(Locale.ROOT)));
                });
            }
            all.sort((a, b) -> a.name().compareToIgnoreCase(b.name()));
            builtFor = key;
        }
        return all;
    }

    private static String category(Enchantment e) {
        String tag = e.definition().supportedItems().unwrapKey().map(k -> k.location().getPath()).orElse("");
        if (tag.contains("armor") || tag.contains("equippable")) return "armor";
        if (tag.contains("bow") || tag.contains("crossbow")) return "ranged";
        if (tag.contains("trident")) return "trident";
        if (tag.contains("fishing")) return "fishing";
        if (tag.contains("mining") || tag.contains("durability")) return "tools";
        if (tag.contains("sword") || tag.contains("weapon") || tag.contains("sharp") || tag.contains("fire_aspect")
                || tag.contains("mace") || tag.contains("lunge") || tag.contains("spear") || tag.contains("melee")) return "melee";
        return "other";
    }

    public static Info byId(String id) {
        for (Info i : all()) if (i.id().equals(id)) return i;
        return null;
    }

    public static String name(String id) {
        Info i = byId(id);
        return i == null ? id : i.name();
    }
}
