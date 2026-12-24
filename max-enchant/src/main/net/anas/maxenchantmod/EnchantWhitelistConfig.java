/*
 * Decompiled with CFR 0.152.
 */
package net.anas.maxenchantmod;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.io.Reader;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.OpenOption;
import java.nio.file.Path;
import java.nio.file.attribute.FileAttribute;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.loader.api.FabricLoader;

public class EnchantWhitelistConfig {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path CONFIG_PATH = FabricLoader.getInstance().getConfigDir().resolve("maxenchant.json");
    public static EnchantWhitelistConfig INSTANCE = new EnchantWhitelistConfig();
    public List<String> whitelist = new ArrayList<String>(List.of("minecraft:sharpness", "minecraft:smite", "minecraft:bane_of_arthropods", "minecraft:knockback", "minecraft:fire_aspect", "minecraft:looting", "minecraft:sweeping_edge", "minecraft:efficiency", "minecraft:fortune", "minecraft:silk_touch", "minecraft:protection", "minecraft:fire_protection", "minecraft:blast_protection", "minecraft:projectile_protection", "minecraft:feather_falling", "minecraft:respiration", "minecraft:aqua_affinity", "minecraft:depth_strider", "minecraft:thorns", "minecraft:frost_walker", "minecraft:soul_speed", "minecraft:swift_sneak", "minecraft:unbreaking", "minecraft:mending", "minecraft:power", "minecraft:punch", "minecraft:flame", "minecraft:infinity", "minecraft:multishot", "minecraft:piercing", "minecraft:quick_charge", "minecraft:loyalty", "minecraft:impaling", "minecraft:riptide", "minecraft:channeling", "minecraft:lure", "minecraft:luck_of_the_sea", "minecraft:wind_burst", "minecraft:density", "minecraft:breach", "minecraft:lunge"));
    /** The level J gives (Shift+J sets it). Above 255 needs Max Level 255 1.0.1 or newer. */
    public int level = 255;

    /** Tells Max Level 255 (if installed) to use this level as the max too. */
    public static void share() {
        System.setProperty("maxlevel.level", String.valueOf(Math.max(1, INSTANCE.level)));
    }


    public static void load() {
        if (Files.exists(CONFIG_PATH, new LinkOption[0])) {
            try (BufferedReader r = Files.newBufferedReader(CONFIG_PATH);){
                EnchantWhitelistConfig loaded = (EnchantWhitelistConfig)GSON.fromJson((Reader)r, EnchantWhitelistConfig.class);
                if (loaded != null) {
                    INSTANCE = loaded;
                    if (INSTANCE.level < 1) INSTANCE.level = 255;
                }
            }
            catch (IOException e) {
                e.printStackTrace();
            }
        } else {
            EnchantWhitelistConfig.save();
        }
    }

    public static void save() {
        try {
            Files.createDirectories(CONFIG_PATH.getParent(), new FileAttribute[0]);
            try (BufferedWriter w = Files.newBufferedWriter(CONFIG_PATH, new OpenOption[0]);){
                GSON.toJson(INSTANCE, (Appendable)w);
            }
        }
        catch (IOException e) {
            e.printStackTrace();
        }
    }

    public static boolean isAllowed(String enchantId) {
        return EnchantWhitelistConfig.INSTANCE.whitelist.contains(enchantId);
    }
}

