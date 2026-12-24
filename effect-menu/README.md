# Effect Menu

Press **K** for a full status-effect control center: give yourself any effect at any level (1 to
255) and for any time (up to forever), without commands. It also has favorites, ticking several
effects at once, presets, one-click tools, a random generator, a live active-effects manager,
automation, an on-screen effect HUD, themes and server rules.

**Download:** [effectmenu-2.0.0.jar](https://github.com/Kenny14653/MinecraftMods/releases/tag/effect-menu-v2.0.0) · Minecraft 26.2 · Fabric · needs Fabric API

Change the key in **Options → Controls → Key Binds → Effect Menu**. The page buttons are along the
top of the menu.

## Pages

### Effects
- **Sidebar:** All, Favorites, Recently used, Active now, Positive, Negative, Neutral, Movement,
  Combat, Defensive, Vision, Environmental, Utility, Special, Modded. Effects from other mods
  appear automatically.
- **Search** by name, ID or what the effect does. Type `@modname` to show one mod. A search with no
  results suggests the closest match, and your last searches show under the list.
- **Sort** A to Z, Z to A, good first, bad first, or by color. Show 1 to 3 columns.
- **Click** an effect to see its description, color and whether it's active, and to set it up:
  time (seconds, `5m`, `2h`, or `inf`; quick buttons 10s to ∞), level 1 to 255 (**Max** = 255),
  particles, ambient and HUD icon on/off. Buttons: Apply, Remove, Refresh, Copy command, Clear all,
  and **For:** (operators can pick another online player).
- **Several at once:** tick the box next to effects (or Shift-click). Each ticked effect keeps its own
  settings. Then **Apply ticked**, **Remove ticked** or **Save preset**. Hover Apply ticked to
  preview the combination.
- Right-click applies an effect straight away. Middle-click or **F** adds a favorite.

### Active
Every effect on you with a live countdown (red under 10 seconds). Per effect: raise or lower the
level, add a minute, refresh, **Keep** (re-apply automatically) or remove. Also: remove all good
effects, remove all bad effects, clear all, save as preset, keep all, and this session's history.

### Presets
Nine starter presets (Superhuman, God Mode, Explorer, Builder, Combat, Underwater, Flight Support,
Invisible, Challenge Mode). Create (empty or from your active effects), rename, change each effect's
level and time, add ticked or active effects, duplicate, delete, set the icon (middle-click a row)
and apply in one click. **Export** saves a file to `config/effectmenu/presets`. Put a friend's file
there and press **Import**.

### Tools
One-click toggles: God Mode, Super Speed, Super Jump, Night Vision, Underwater, Invisible, Glowing,
Super Strength, Regeneration, Fireproof, Slow Motion, Survival Assistance, Boss Mode and Random
Chaos. **Edit** changes what each tool gives you, and **Reset tools** restores them.

### Random
Good effect, bad effect, any effect, combos of 3, 5 or 10, good and bad mix, challenge, from a
category, and **Surprise me!**. Levels and times can be random (up to limits you set) or taken from
the Effects page. The **Never pick** list keeps effects out. You see the result before applying it.

### Auto
A master switch, and settings that are shared or kept separate for one world. Keep effects active,
remove bad effects automatically, a preset when joining, a preset after respawning (and optionally
restore the effects you had when you died), rotate through a preset's effects, and presets for low
health, being in water, being on fire, being in the Nether and night time. **Timers** apply or
remove a preset after a delay.

### Look
- **Effect HUD:** on/off, corner, X/Y position, vertical or horizontal, icon size, text color, show
  level, show time (∞ for forever), effects to hide, and a warning 5 seconds before an effect runs out.
- **Menu:** Dark, Light or Classic theme, accent color, background see-through level, compact layout.

### Admin (servers)
Who can use it (players in creative mode, everyone, or operators only), allow bad effects, allow
forever effects, the longest time, the highest level, blocked effects (`minecraft:levitation` or a
whole mod with `modname:*`), an allowed-effects-only list and logging. Operators and the
singleplayer owner can always use everything and can apply or remove effects on other players. The
server checks every request itself.

## Multiplayer
The server needs Effect Menu 2.0 as well. Version 1.0 and 2.0 can't talk to each other.

## Files it saves
- `config/effectmenu.json`: favorites, recent effects, presets, tools, automation, HUD and look settings.
- `config/effectmenu/presets/`: exported presets.
- `config/effectmenu-server.json`: server rules.

## Not included (yet)
Effect comparison and a combination analyzer, character profiles, operator-only presets, and
animated icons, page transitions, font scaling and menu resizing.

## Changelog
- **2.0.0:** Rebuilt as an effect control center: categories, descriptions, favorites, recent,
  sorting and columns, ticking several effects, ambient and icon options, presets with import and
  export, special tools, random generator, active effects manager with history, automation, effect
  HUD, themes, and server rules with targeting other players.
- **1.0.0:** First version: searchable effect list, time and level, particles, remove and clear all.

License: CC0 (public domain).
