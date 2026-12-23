package dev.itemgiver.client;

import dev.itemgiver.GiveMode;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Unit;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.ItemEnchantments;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/** Customize an item before giving it: name, lore, enchantments, potion effects, attributes and more. */
public class ItemEditorScreen extends Screen {
    private enum Tab { ENCHANTS("Enchantments"), EFFECTS("Effects"), ATTRIBUTES("Attributes");
        final String label; Tab(String l) { label = l; } }

    private record Row(String key, Component name, boolean bright) {}

    private static final EquipmentSlotGroup[] SLOTS = {
            EquipmentSlotGroup.MAINHAND, EquipmentSlotGroup.OFFHAND, EquipmentSlotGroup.HAND, EquipmentSlotGroup.HEAD,
            EquipmentSlotGroup.CHEST, EquipmentSlotGroup.LEGS, EquipmentSlotGroup.FEET, EquipmentSlotGroup.ARMOR,
            EquipmentSlotGroup.BODY, EquipmentSlotGroup.ANY};
    private static final String[] RARITY_LABELS = {"Default", "Common", "Uncommon", "Rare", "Epic"};
    private static final String[] GLINT_LABELS = {"Default", "On", "Off"};
    private static final int ROW = 13;

    private final Screen parent;
    private final ItemStack base;
    private final HolderLookup.Provider registries;
    private final boolean potionLike;
    private final boolean book;

    // Editable state
    private final Map<String, Integer> enchants = new LinkedHashMap<>();
    private final Map<String, Integer> effects = new LinkedHashMap<>();
    private final Map<String, Double> attrs = new LinkedHashMap<>();
    private final Set<String> touchedAttrs = new HashSet<>();
    private final Map<String, Holder<Enchantment>> enchHolders = new HashMap<>();
    private final Map<String, Holder<MobEffect>> effectHolders = new HashMap<>();
    private final Map<String, Holder<Attribute>> attrHolders = new HashMap<>();
    private String name = "", lore = "", amount = "1", durability = "", duration = "180", color = "";
    private boolean unbreakable;
    private int glint, rarity, slot;
    private boolean compatibleOnly;

    private Tab tab = Tab.ENCHANTS;
    private String selectedAttr;
    private int listScroll;
    private ItemStack preview = ItemStack.EMPTY;
    private String toast;
    private long toastUntil;

    // Layout
    private int lx, lw, rx, rw, listY, listH;
    private EditBox filterBox, valueBox, durationBox, colorBox, nameBox, loreBox, amountBox, durabilityBox;
    private Button toggleButton, favButton;
    private final List<Button> tabButtons = new ArrayList<>();
    private boolean settingValue;

    public ItemEditorScreen(Screen parent, ItemStack stack) {
        super(Component.literal("Customize item"));
        this.parent = parent;
        this.base = stack.copyWithCount(1);
        this.registries = net.minecraft.client.Minecraft.getInstance().level.registryAccess();
        this.potionLike = base.has(DataComponents.POTION_CONTENTS);
        this.book = base.is(Items.ENCHANTED_BOOK);
        loadFrom(base);
    }

    private DataComponentType<ItemEnchantments> enchComponent() {
        return book ? DataComponents.STORED_ENCHANTMENTS : DataComponents.ENCHANTMENTS;
    }

    private void loadFrom(ItemStack s) {
        enchants.clear(); effects.clear(); attrs.clear(); touchedAttrs.clear();
        Component custom = s.get(DataComponents.CUSTOM_NAME);
        name = custom == null ? "" : custom.getString().replace('\u00a7', '&');
        ItemLore l = s.get(DataComponents.LORE);
        List<String> lines = new ArrayList<>();
        if (l != null) for (Component c : l.lines()) lines.add(c.getString().replace('\u00a7', '&'));
        lore = String.join(" | ", lines);
        ItemEnchantments ench = s.get(enchComponent());
        if (ench != null) for (var e : ench.entrySet()) enchants.put(e.getKey().getRegisteredName(), e.getIntValue());
        PotionContents pc = s.get(DataComponents.POTION_CONTENTS);
        if (pc != null) {
            for (MobEffectInstance m : pc.customEffects()) {
                effects.put(m.getEffect().getRegisteredName(), m.getAmplifier() + 1);
                duration = m.isInfiniteDuration() ? "inf" : String.valueOf(m.getDuration() / 20);
            }
            color = pc.customColor().map(c -> String.format("#%06X", c & 0xFFFFFF)).orElse("");
        }
        ItemAttributeModifiers mods = s.get(DataComponents.ATTRIBUTE_MODIFIERS);
        slot = 0;
        if (mods != null) {
            boolean slotSet = false;
            for (ItemAttributeModifiers.Entry e : mods.modifiers()) {
                if (e.modifier().operation() != AttributeModifier.Operation.ADD_VALUE) continue;
                attrs.putIfAbsent(e.attribute().getRegisteredName(), e.modifier().amount());
                if (!slotSet) {
                    for (int i = 0; i < SLOTS.length; i++) if (SLOTS[i] == e.slot()) slot = i;
                    slotSet = true;
                }
            }
        }
        unbreakable = s.has(DataComponents.UNBREAKABLE);
        glint = 0;
        for (var e : s.getComponentsPatch().entrySet()) {
            if (e.getKey() == DataComponents.ENCHANTMENT_GLINT_OVERRIDE && e.getValue().isPresent()) {
                glint = Boolean.TRUE.equals(e.getValue().get()) ? 1 : 2;
            }
        }
        rarity = 0;
        durability = s.isDamageableItem() ? String.valueOf(s.getMaxDamage() - s.getDamageValue()) : "";
    }

    @Override
    protected void init() {
        clearWidgets();
        tabButtons.clear();
        lx = 10;
        lw = Math.min(200, width / 2 - 20);
        rx = lx + lw + 16;
        rw = width - rx - 10;

        int y = 58;
        nameBox = box(lx, y, lw, "Custom name (& for colors, e.g. &6Gold)", name, 100, s -> { name = s; rebuild(); });
        y += 26;
        loreBox = box(lx, y, lw, "Lore lines, separated by |", lore, 400, s -> { lore = s; rebuild(); });
        y += 26;
        amountBox = box(lx, y, 40, "Amount", amount, 4, s -> amount = s);
        amountBox.setTooltip(Tooltip.create(Component.literal("How many to give (max 2304)")));
        if (base.isDamageableItem()) {
            durabilityBox = box(lx + 48, y, 60, "Durability", durability, 6, s -> { durability = s; rebuild(); });
            durabilityBox.setTooltip(Tooltip.create(Component.literal("Durability left (max " + base.getMaxDamage() + ")")));
        }
        y += 26;
        int half = (lw - 4) / 2;
        addRenderableWidget(Button.builder(Component.literal(unbreakableLabel()), b -> {
            unbreakable = !unbreakable; b.setMessage(Component.literal(unbreakableLabel())); rebuild();
        }).bounds(lx, y, half, 18).build());
        addRenderableWidget(Button.builder(Component.literal(glintLabel()), b -> {
            glint = (glint + 1) % 3; b.setMessage(Component.literal(glintLabel())); rebuild();
        }).bounds(lx + half + 4, y, half, 18).tooltip(Tooltip.create(Component.literal("Force the enchantment shine on or off"))).build());
        y += 22;
        addRenderableWidget(Button.builder(Component.literal(rarityLabel()), b -> {
            rarity = (rarity + 1) % 5; b.setMessage(Component.literal(rarityLabel())); rebuild();
        }).bounds(lx, y, half, 18).tooltip(Tooltip.create(Component.literal("Changes the name color"))).build());
        addRenderableWidget(Button.builder(Component.literal(modeLabel()), b -> {
            ClientConfig.giveMode = GiveMode.byId(ClientConfig.giveMode).next().ordinal();
            b.setMessage(Component.literal(modeLabel()));
            ClientConfig.save();
        }).bounds(lx + half + 4, y, half, 18).build());

        // Bottom actions
        int by = height - 26;
        int bw = (width - 20 - 4 * 4) / 5;
        addRenderableWidget(Button.builder(Component.literal("Give").withStyle(ChatFormatting.GREEN), b -> {
            if (Giver.give(preview, parseAmount())) showToast("Given!");
        }).bounds(10, by, bw, 20).build());
        favButton = addRenderableWidget(Button.builder(Component.literal(favLabel()), b -> {
            ClientConfig.toggleFavorite(preview);
            b.setMessage(Component.literal(favLabel()));
            showToast(ClientConfig.isFavorite(preview) ? "Saved to favorites" : "Removed from favorites");
        }).bounds(10 + (bw + 4), by, bw, 20).tooltip(Tooltip.create(Component.literal(
                "Save this exact item (with your changes) to Favorites"))).build());
        addRenderableWidget(Button.builder(Component.literal("Copy /give"), b -> {
            minecraft.keyboardHandler.setClipboard(CommandGen.give(preview, parseAmount(), registries));
            showToast("Command copied to clipboard");
        }).bounds(10 + 2 * (bw + 4), by, bw, 20).tooltip(Tooltip.create(Component.literal(
                "Copy a /give command that makes this item"))).build());
        addRenderableWidget(Button.builder(Component.literal("Reset"), b -> {
            loadFrom(base);
            init();
            rebuild();
        }).bounds(10 + 3 * (bw + 4), by, bw, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Back"), b -> onClose())
                .bounds(10 + 4 * (bw + 4), by, bw, 20).build());

        // Right side: tabs + list
        int tw = (rw - 8) / 3;
        for (Tab t : Tab.values()) {
            Button b = addRenderableWidget(Button.builder(Component.literal(t.label), x -> { tab = t; listScroll = 0; updateTabWidgets(); })
                    .bounds(rx + t.ordinal() * (tw + 4), 22, tw, 18).build());
            tabButtons.add(b);
        }
        filterBox = new EditBox(font, rx, 44, rw - 104, 18, Component.literal("Filter"));
        filterBox.setHint(Component.literal("Filter...").withStyle(ChatFormatting.DARK_GRAY));
        filterBox.setResponder(s -> listScroll = 0);
        addRenderableWidget(filterBox);
        toggleButton = addRenderableWidget(Button.builder(Component.literal(""), b -> {
            if (tab == Tab.ENCHANTS) compatibleOnly = !compatibleOnly;
            else if (tab == Tab.ATTRIBUTES) { slot = (slot + 1) % SLOTS.length; rebuild(); }
            listScroll = 0;
            updateTabWidgets();
        }).bounds(rx + rw - 100, 44, 100, 18).build());

        listY = 66;
        int bottomRow = height - 54;
        listH = Math.max(ROW * 3, bottomRow - 6 - listY);
        int third = (rw - 8) / 2;
        durationBox = box(rx + 60, bottomRow, third - 60, "Duration", duration, 8, s -> { duration = s; rebuild(); });
        durationBox.setTooltip(Tooltip.create(Component.literal("Effect duration in seconds, or \"inf\" for infinite")));
        colorBox = box(rx + third + 8 + 44, bottomRow, third - 44, "Color", color, 7, s -> { color = s; rebuild(); });
        colorBox.setTooltip(Tooltip.create(Component.literal("Potion color as hex, like #FF0000. Leave empty for the normal color")));
        valueBox = box(rx + 100, bottomRow, rw - 100, "Value", "", 12, s -> {
            if (settingValue || selectedAttr == null) return;
            touchedAttrs.add(selectedAttr);
            if (s.isBlank()) attrs.remove(selectedAttr);
            else try { attrs.put(selectedAttr, Double.parseDouble(s.trim())); } catch (NumberFormatException ignored) { }
            rebuild();
        });
        updateTabWidgets();
        rebuild();
    }

    private EditBox box(int x, int y, int w, String hint, String value, int max, java.util.function.Consumer<String> responder) {
        EditBox b = new EditBox(font, x, y, w, 18, Component.literal(hint));
        b.setMaxLength(max);
        b.setValue(value);
        b.setHint(Component.literal(hint).withStyle(ChatFormatting.DARK_GRAY));
        b.setResponder(responder);
        return addRenderableWidget(b);
    }

    private void updateTabWidgets() {
        for (int i = 0; i < tabButtons.size(); i++) tabButtons.get(i).active = i != tab.ordinal();
        boolean eff = tab == Tab.EFFECTS && potionLike;
        durationBox.visible = eff;
        colorBox.visible = eff;
        valueBox.visible = tab == Tab.ATTRIBUTES && selectedAttr != null;
        toggleButton.visible = tab != Tab.EFFECTS;
        if (tab == Tab.ENCHANTS) {
            toggleButton.setMessage(Component.literal(compatibleOnly ? "Show: Fits item" : "Show: All"));
            toggleButton.setTooltip(Tooltip.create(Component.literal("Show every enchantment, or only ones that normally fit this item")));
        } else if (tab == Tab.ATTRIBUTES) {
            toggleButton.setMessage(Component.literal("Slot: " + slotName(SLOTS[slot])));
            toggleButton.setTooltip(Tooltip.create(Component.literal("Where the item must be for edited attributes to apply")));
        }
    }

    private static String slotName(EquipmentSlotGroup g) {
        String s = g.getSerializedName().replace('_', ' ');
        return s.isEmpty() ? s : Character.toUpperCase(s.charAt(0)) + s.substring(1);
    }

    private String unbreakableLabel() { return "Unbreakable: " + (unbreakable ? "On" : "Off"); }
    private String glintLabel() { return "Glint: " + GLINT_LABELS[glint]; }
    private String rarityLabel() { return "Rarity: " + RARITY_LABELS[rarity]; }
    private String modeLabel() { return "To: " + GiveMode.byId(ClientConfig.giveMode).label; }
    private String favLabel() { return preview.isEmpty() || !ClientConfig.isFavorite(preview) ? "Save favorite" : "Unfavorite"; }

    private int parseAmount() {
        try { return Math.max(1, Math.min(2304, Integer.parseInt(amount.trim()))); } catch (Exception e) { return 1; }
    }

    private void showToast(String s) { toast = s; toastUntil = System.currentTimeMillis() + 2500; }

    private static Component styled(String s) {
        return Component.literal(s.replace('&', '\u00a7'));
    }

    // ---- Lists ----

    private List<Row> rows() {
        String f = filterBox == null ? "" : filterBox.getValue().trim().toLowerCase(Locale.ROOT);
        List<Row> out = new ArrayList<>();
        switch (tab) {
            case ENCHANTS -> {
                List<Row> fits = new ArrayList<>(), rest = new ArrayList<>();
                registries.lookupOrThrow(Registries.ENCHANTMENT).listElements().forEach(h -> {
                    String k = h.getRegisteredName();
                    enchHolders.put(k, h);
                    boolean ok = book || h.value().isSupportedItem(base);
                    Component n = h.value().description();
                    if (!f.isEmpty() && !n.getString().toLowerCase(Locale.ROOT).contains(f) && !k.contains(f)) return;
                    if (ok) fits.add(new Row(k, n, true));
                    else if (!compatibleOnly) rest.add(new Row(k, n, false));
                });
                Comparator<Row> byName = Comparator.comparing(r -> r.name().getString());
                fits.sort(byName);
                rest.sort(byName);
                out.addAll(fits);
                out.addAll(rest);
            }
            case EFFECTS -> {
                if (!potionLike) return out;
                BuiltInRegistries.MOB_EFFECT.listElements().forEach(h -> {
                    String k = h.getRegisteredName();
                    effectHolders.put(k, h);
                    Component n = h.value().getDisplayName();
                    if (!f.isEmpty() && !n.getString().toLowerCase(Locale.ROOT).contains(f) && !k.contains(f)) return;
                    out.add(new Row(k, n, h.value().isBeneficial()));
                });
                out.sort(Comparator.comparing(r -> r.name().getString()));
            }
            case ATTRIBUTES -> {
                BuiltInRegistries.ATTRIBUTE.listElements().forEach(h -> {
                    String k = h.getRegisteredName();
                    attrHolders.put(k, h);
                    Component n = Component.translatable(h.value().getDescriptionId());
                    if (!f.isEmpty() && !n.getString().toLowerCase(Locale.ROOT).contains(f) && !k.contains(f)) return;
                    out.add(new Row(k, n, attrs.containsKey(k)));
                });
                out.sort(Comparator.comparing((Row r) -> !r.bright()).thenComparing(r -> r.name().getString()));
            }
        }
        return out;
    }

    private int visibleRows() { return listH / ROW; }

    // ---- Building the item ----

    private void rebuild() {
        preview = build();
        if (favButton != null) favButton.setMessage(Component.literal(favLabel()));
    }

    private ItemStack build() {
        ItemStack s = base.copy();
        if (!name.isBlank()) s.set(DataComponents.CUSTOM_NAME, styled(name));
        else s.remove(DataComponents.CUSTOM_NAME);

        List<Component> loreLines = new ArrayList<>();
        if (!lore.isBlank()) for (String line : lore.split("\\|")) loreLines.add(styled(line.trim()));
        if (loreLines.isEmpty()) s.remove(DataComponents.LORE);
        else s.set(DataComponents.LORE, new ItemLore(loreLines.subList(0, Math.min(loreLines.size(), ItemLore.MAX_LINES))));

        ItemEnchantments.Mutable m = new ItemEnchantments.Mutable(ItemEnchantments.EMPTY);
        for (Map.Entry<String, Integer> e : enchants.entrySet()) {
            Holder<Enchantment> h = enchHolders.get(e.getKey());
            if (h == null) h = lookupEnchant(e.getKey());
            if (h != null && e.getValue() > 0) m.set(h, Math.min(255, e.getValue()));
        }
        ItemEnchantments built = m.toImmutable();
        if (built.isEmpty() && !base.has(enchComponent())) s.remove(enchComponent());
        else s.set(enchComponent(), built);

        if (unbreakable) s.set(DataComponents.UNBREAKABLE, Unit.INSTANCE); else s.remove(DataComponents.UNBREAKABLE);
        if (glint == 0) s.remove(DataComponents.ENCHANTMENT_GLINT_OVERRIDE);
        else s.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, glint == 1);
        if (rarity > 0) s.set(DataComponents.RARITY, Rarity.values()[rarity - 1]);

        if (s.isDamageableItem() && !durability.isBlank()) {
            try {
                int left = Integer.parseInt(durability.trim());
                s.setDamageValue(Math.max(0, Math.min(s.getMaxDamage() - 1, s.getMaxDamage() - left)));
            } catch (NumberFormatException ignored) {
            }
        }

        if (potionLike) {
            PotionContents pc = s.getOrDefault(DataComponents.POTION_CONTENTS, PotionContents.EMPTY);
            int dur = parseDuration();
            List<MobEffectInstance> list = new ArrayList<>();
            for (Map.Entry<String, Integer> e : effects.entrySet()) {
                Holder<MobEffect> h = effectHolders.get(e.getKey());
                if (h == null) h = BuiltInRegistries.MOB_EFFECT.get(Identifier.parse(e.getKey())).orElse(null);
                if (h != null && e.getValue() > 0) list.add(new MobEffectInstance(h, dur, Math.min(255, e.getValue()) - 1));
            }
            Optional<Integer> col = pc.customColor();
            if (color.isBlank()) col = Optional.empty();
            else {
                try { col = Optional.of(Integer.parseInt(color.trim().replace("#", ""), 16) & 0xFFFFFF); } catch (NumberFormatException ignored) { }
            }
            s.set(DataComponents.POTION_CONTENTS, new PotionContents(pc.potion(), col, list, pc.customName()));
        }

        if (!touchedAttrs.isEmpty() || slotChanged()) {
            ItemAttributeModifiers old = s.getOrDefault(DataComponents.ATTRIBUTE_MODIFIERS, ItemAttributeModifiers.EMPTY);
            Map<String, ItemAttributeModifiers.Entry> firstAdd = new HashMap<>();
            List<ItemAttributeModifiers.Entry> out = new ArrayList<>();
            for (ItemAttributeModifiers.Entry e : old.modifiers()) {
                String k = e.attribute().getRegisteredName();
                if (e.modifier().operation() == AttributeModifier.Operation.ADD_VALUE && !firstAdd.containsKey(k)) {
                    firstAdd.put(k, e);
                    continue; // re-added below with the edited value and slot
                }
                out.add(e);
            }
            for (Map.Entry<String, Double> a : attrs.entrySet()) {
                Holder<Attribute> h = attrHolders.get(a.getKey());
                if (h == null) h = BuiltInRegistries.ATTRIBUTE.get(Identifier.parse(a.getKey())).orElse(null);
                if (h == null) continue;
                ItemAttributeModifiers.Entry prev = firstAdd.get(a.getKey());
                Identifier id = prev != null ? prev.modifier().id()
                        : Identifier.fromNamespaceAndPath("itemgiver", h.unwrapKey().map(k -> k.identifier().getPath()).orElse("attr"));
                AttributeModifier mod = new AttributeModifier(id, a.getValue(), AttributeModifier.Operation.ADD_VALUE);
                out.add(prev != null ? new ItemAttributeModifiers.Entry(h, mod, SLOTS[slot], prev.display())
                        : new ItemAttributeModifiers.Entry(h, mod, SLOTS[slot]));
            }
            s.set(DataComponents.ATTRIBUTE_MODIFIERS, new ItemAttributeModifiers(out));
        }
        return s;
    }

    private boolean slotChanged() {
        ItemAttributeModifiers mods = base.get(DataComponents.ATTRIBUTE_MODIFIERS);
        if (mods == null) return false;
        for (ItemAttributeModifiers.Entry e : mods.modifiers()) {
            if (e.modifier().operation() == AttributeModifier.Operation.ADD_VALUE) return e.slot() != SLOTS[slot];
        }
        return false;
    }

    private Holder<Enchantment> lookupEnchant(String key) {
        return registries.lookupOrThrow(Registries.ENCHANTMENT).listElements()
                .filter(h -> h.getRegisteredName().equals(key)).findFirst().orElse(null);
    }

    private int parseDuration() {
        String d = duration.trim().toLowerCase(Locale.ROOT);
        if (d.startsWith("inf") || d.equals("-1")) return MobEffectInstance.INFINITE_DURATION;
        try { return Math.max(1, (int) Math.min(Integer.MAX_VALUE / 20, Double.parseDouble(d)) * 20); } catch (Exception e) { return 3600; }
    }

    // ---- Rendering & input ----

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float partial) {
        super.extractRenderState(g, mx, my, partial);
        g.centeredText(font, title, width / 2, 7, 0xFFFFFFFF);

        // Preview
        g.fill(lx, 22, lx + 34, 56, 0xC0101010);
        g.pose().pushMatrix();
        g.pose().translate(lx + 1, 23);
        g.pose().scale(2.0F, 2.0F);
        g.item(preview, 0, 0);
        g.pose().popMatrix();
        g.text(font, trimText(preview.getHoverName().getString(), lw - 40), lx + 40, 28, 0xFFFFFFFF);
        g.text(font, BuiltInRegistries.ITEM.getKey(base.getItem()).toString(), lx + 40, 40, 0xFF777777);
        g.text(font, "Name", lx, 49, 0xFFAAAAAA);
        g.text(font, "Lore", lx, 75, 0xFFAAAAAA);
        if (durabilityBox != null) g.text(font, "/ " + base.getMaxDamage(), lx + 112, 115, 0xFF777777);
        g.text(font, "& codes: &c red  &6 gold  &a green  &b aqua  &l bold  &o italic", lx, height - 44, 0xFF666666);

        if (mx >= lx && mx < lx + 34 && my >= 22 && my < 56) {
            g.setComponentTooltipForNextFrame(font, Screen.getTooltipFromItem(minecraft, preview), mx, my);
        }

        // List
        g.fill(rx - 2, listY - 2, rx + rw + 2, listY + listH + 2, 0xC0101010);
        if (tab == Tab.EFFECTS && !potionLike) {
            g.textWithWordWrap(font, Component.literal(
                    "Effects only work on potions, splash potions, lingering potions and tipped arrows. Pick one of those in the menu and customize it."),
                    rx + 4, listY + 4, rw - 8, 0xFFAAAAAA);
        } else {
            List<Row> list = rows();
            int vis = visibleRows();
            listScroll = Math.max(0, Math.min(listScroll, Math.max(0, list.size() - vis)));
            for (int i = 0; i < vis && listScroll + i < list.size(); i++) {
                Row r = list.get(listScroll + i);
                int y = listY + i * ROW;
                boolean hover = mx >= rx && mx < rx + rw && my >= y && my < y + ROW;
                if (hover) g.fill(rx, y, rx + rw, y + ROW, 0x30FFFFFF);
                if (tab == Tab.ATTRIBUTES && r.key().equals(selectedAttr)) g.fill(rx, y, rx + rw, y + ROW, 0x50406090);
                int nameColor = r.bright() ? 0xFFE0E0E0 : 0xFF808080;
                if (tab == Tab.ATTRIBUTES) {
                    Double v = attrs.get(r.key());
                    String vs = v == null ? "-" : (v >= 0 ? "+" : "") + trimNum(v);
                    g.text(font, trimText(r.name().getString(), rw - 60), rx + 3, y + 3, nameColor);
                    g.text(font, vs, rx + rw - 4 - font.width(vs), y + 3, v == null ? 0xFF666666 : 0xFF80FF80);
                } else {
                    Map<String, Integer> map = tab == Tab.ENCHANTS ? enchants : effects;
                    int lvl = map.getOrDefault(r.key(), 0);
                    g.text(font, trimText(r.name().getString(), rw - 60), rx + 3, y + 3, lvl > 0 ? 0xFFFFFF80 : nameColor);
                    int cx = rx + rw - 52;
                    g.fill(cx, y + 1, cx + 11, y + ROW - 1, 0x60FFFFFF);
                    g.text(font, "-", cx + 3, y + 3, 0xFFFFFFFF);
                    String ls = lvl == 0 ? "off" : String.valueOf(lvl);
                    g.text(font, ls, cx + 26 - font.width(ls) / 2, y + 3, lvl > 0 ? 0xFFFFFFFF : 0xFF666666);
                    g.fill(cx + 41, y + 1, cx + 52, y + ROW - 1, 0x60FFFFFF);
                    g.text(font, "+", cx + 44, y + 3, 0xFFFFFFFF);
                }
            }
            if (list.isEmpty()) g.text(font, "Nothing matches.", rx + 4, listY + 4, 0xFF888888);
            if (list.size() > vis) {
                int barH = Math.max(8, listH * vis / list.size());
                int barY = listY + (listH - barH) * listScroll / Math.max(1, list.size() - vis);
                g.fill(rx + rw, barY, rx + rw + 2, barY + barH, 0xFFAAAAAA);
            }
        }

        int hy = height - 50;
        if (tab == Tab.EFFECTS && potionLike) {
            g.text(font, "Seconds:", rx, hy + 5, 0xFFAAAAAA);
            g.text(font, "Color:", rx + (rw - 8) / 2 + 8, hy + 5, 0xFFAAAAAA);
        } else if (tab == Tab.ATTRIBUTES) {
            if (selectedAttr == null) g.text(font, "Click an attribute to set its value", rx, hy + 5, 0xFF888888);
            else g.text(font, "Amount added:", rx, hy + 5, 0xFFAAAAAA);
        } else {
            g.text(font, "Click -/+ (Shift: 10). Click level: max/off. Ctrl+click +: 255", rx, hy + 5, 0xFF888888);
        }

        if (toast != null && System.currentTimeMillis() < toastUntil) {
            g.centeredText(font, toast, width / 2, height - 38, 0xFF80FF80);
        }
    }

    private String trimText(String s, int w) {
        if (font.width(s) <= w) return s;
        while (s.length() > 1 && font.width(s + "...") > w) s = s.substring(0, s.length() - 1);
        return s + "...";
    }

    private static String trimNum(double v) {
        return v == Math.rint(v) ? String.valueOf((long) v) : String.valueOf(Math.round(v * 1000) / 1000.0);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (super.mouseClicked(event, doubleClick)) return true;
        double mx = event.x(), my = event.y();
        if (mx < rx || mx >= rx + rw || my < listY || my >= listY + visibleRows() * ROW) return false;
        if (tab == Tab.EFFECTS && !potionLike) return false;
        List<Row> list = rows();
        int idx = listScroll + (int) ((my - listY) / ROW);
        if (idx < 0 || idx >= list.size()) return false;
        Row r = list.get(idx);
        if (tab == Tab.ATTRIBUTES) {
            selectedAttr = r.key();
            settingValue = true;
            Double v = attrs.get(r.key());
            valueBox.setValue(v == null ? "" : trimNum(v));
            settingValue = false;
            updateTabWidgets();
            setFocused(valueBox);
            return true;
        }
        Map<String, Integer> map = tab == Tab.ENCHANTS ? enchants : effects;
        int lvl = map.getOrDefault(r.key(), 0);
        int cx = rx + rw - 52;
        int step = event.hasShiftDown() ? 10 : 1;
        if (mx >= cx && mx < cx + 11) lvl -= step;
        else if (mx >= cx + 41 && mx < cx + 52) lvl = event.hasControlDown() ? 255 : lvl + step;
        else if (mx >= cx + 11 && mx < cx + 41) lvl = lvl > 0 ? 0 : normalMax(r.key());
        else lvl = lvl > 0 ? 0 : normalMax(r.key());
        lvl = Math.max(0, Math.min(255, lvl));
        if (lvl == 0) map.remove(r.key()); else map.put(r.key(), lvl);
        rebuild();
        return true;
    }

    private int normalMax(String key) {
        if (tab == Tab.ENCHANTS) {
            Holder<Enchantment> h = enchHolders.get(key);
            return h == null ? 1 : Math.max(1, h.value().getMaxLevel());
        }
        return 1;
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double sx, double sy) {
        if (sy != 0 && mx >= rx && mx < rx + rw && my >= listY && my < listY + listH) {
            listScroll -= (int) Math.signum(sy) * 3;
            if (listScroll < 0) listScroll = 0;
            return true;
        }
        return super.mouseScrolled(mx, my, sx, sy);
    }

    @Override
    public void onClose() {
        ClientConfig.save();
        minecraft.gui.setScreen(parent);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
