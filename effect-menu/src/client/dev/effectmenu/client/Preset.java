package dev.effectmenu.client;

import java.util.ArrayList;
import java.util.List;

/** A named group of effects that can be applied in one click. Tools use the same shape. */
public final class Preset {
    public String name;
    public String icon = "";
    public String description = "";
    public List<Spec> effects = new ArrayList<>();

    public Preset() {}

    public Preset(String name, String description, Spec... specs) {
        this.name = name;
        this.description = description;
        for (Spec s : specs) effects.add(s);
        if (!effects.isEmpty()) icon = effects.get(0).id;
    }

    public Preset copy(String newName) {
        Preset p = new Preset();
        p.name = newName;
        p.icon = icon;
        p.description = description;
        for (Spec s : effects) p.effects.add(s.copy());
        return p;
    }

    public String iconId() {
        if (icon != null && !icon.isEmpty()) return icon;
        return effects.isEmpty() ? "" : effects.get(0).id;
    }
}
