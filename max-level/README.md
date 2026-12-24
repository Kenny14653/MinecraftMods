# Max Level

Raises the maximum level of enchantments, up to **255** (the highest level Minecraft can store),
and lets you control it from an in-game settings screen.

**Download:** [max-level-2.0.0.jar](https://github.com/Kenny14653/MinecraftMods/releases/tag/max-level-v2.0.0) · Minecraft 26.2 · Fabric · needs Fabric API

> **Updating from 1.0 (max-level-255-1_0_0.jar)?** Delete the old jar first. It was really called
> "Max Level 10" inside, and Fabric won't start with both installed.

## What it does
By default it works like 1.0: every enchantment can go up to 255 in anvils, except Silk Touch,
Mending, Infinity, Channeling and the curses, which stay normal. Lure stays at 5. New in 2.0:
Quick Charge also stays at 5 by default, because higher levels stop crossbows from loading at all.

## Settings (press **U** in a world)
- **Levels: ON / vanilla:** turn the whole mod off without removing it.
- **Max:** the max level for every enchantment, from 1 to 255. Quick buttons: Vanilla, 10, 50, 100, 255.
- **Safety caps:** keep Lure and Quick Charge at 5 (higher Lure stops fish biting).
- **Mix incompatible:** anvils let enchantments that normally clash go together (Sharpness + Smite,
  Protection + Blast Protection, Infinity + Mending...).
- **Any item:** anvils accept any enchantment on any item (Sharpness on a pickaxe...).
- **Per enchantment:** every enchantment (other mods' too) is listed with its normal max and its max
  right now. Click the mode to switch between **Global** (use the max above), **Normal** (Minecraft's
  own max) and **Custom** (its own max, change it with [-]/[+], Shift for 10 at a time). Search to find one.
- **Save for: all worlds / this world:** this world's own rules are saved in the world folder.
- **1.0 defaults**, and **Export / Import** to share settings as files in `config/maxlevel/presets`.

Changes apply straight away, with no restart. On a server, only operators can change the rules.
Everyone else sees them read-only, and the server sends its rules to every player so everyone
uses the same levels. If another enchanting mod is installed, the screen names it, in case it's
changing levels too.

## Limits
- 255 is the real ceiling: Minecraft stores enchantment levels in one byte.
- Rules can't differ per player or per type of item, because the game asks for an enchantment's
  max level without saying who or what it's for.
- Higher levels make the enchantment's normal effect stronger (Sharpness 255 adds about 128 damage).
  Custom scaling curves aren't included.

## Files
- `config/maxlevel.json`: the rules for all worlds. `<world>/maxlevel.json`: a world's own rules.
- `config/maxlevel/presets/`: exported presets.

## Changelog
- **2.0.0:** Renamed from "Max Level 10" (mod ID `max-level`). Settings screen (U), adjustable global
  max, per-enchantment limits, safety caps (Lure and Quick Charge), incompatible and any-item anvil
  options, per-world rules, presets, server sync with operator-only editing, and live changes. It
  now finds enchantments by ID instead of by their English name.
- **1.0.0:** Every enchantment up to 255 (edit of the CC0 Max Level 10 mod).

The 2.0 source is new. 1.0's source was recovered from the jar. License: CC0 (public domain).
