package dev.effectmenu.client;

import java.util.ArrayList;
import java.util.List;

/** Automation settings. One shared set, plus optional per-world sets. "" means no preset. */
public final class Automation {
    public boolean enabled = false;
    /** Effects kept active: reapplied when they run out or are about to. */
    public List<Spec> keep = new ArrayList<>();
    public boolean removeHarmful = false;
    public String onJoin = "";
    public String onRespawn = "";
    public boolean restoreOnRespawn = false;
    public String rotation = "";
    public int rotationSeconds = 30;
    public String lowHealth = "";
    public int lowHealthHearts = 4;
    public String inWater = "";
    public String onFire = "";
    public String inNether = "";
    public String atNight = "";

    public Automation copy() {
        Automation a = new Automation();
        a.enabled = enabled;
        for (Spec s : keep) a.keep.add(s.copy());
        a.removeHarmful = removeHarmful;
        a.onJoin = onJoin;
        a.onRespawn = onRespawn;
        a.restoreOnRespawn = restoreOnRespawn;
        a.rotation = rotation;
        a.rotationSeconds = rotationSeconds;
        a.lowHealth = lowHealth;
        a.lowHealthHearts = lowHealthHearts;
        a.inWater = inWater;
        a.onFire = onFire;
        a.inNether = inNether;
        a.atNight = atNight;
        return a;
    }
}
