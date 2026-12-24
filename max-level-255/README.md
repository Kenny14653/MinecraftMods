# Max Level 255

Raises the maximum level of enchantments to **255** (or whatever you choose). Version 2.0 has **no menu**:
settings are a `/maxlevel` command (no cheats needed) and `config/maxlevel.json`.

**Download:** [max-level-2.0.0.jar](https://github.com/Kenny14653/MinecraftMods/releases/tag/max-level-v2.0.0) · Minecraft 26.2 · Fabric · needs Fabric API
Older: [1.0](https://github.com/Kenny14653/MinecraftMods/releases/tag/max-level-255-v1.0.0) (just 255, nothing to set).

Remove `max-level-255-1_0_0.jar` (mod ID `max-level-10`) before installing 2.0. Fabric won't start with both.

## Out of the box
Same as 1.0: every enchantment can go to 255 except Silk Touch, Mending, Infinity, Channeling and the curses.
Max levels never go below Minecraft's normal ones.

New in 2.0:
- **Anvils never say "Too Expensive!"**: costs are capped at 39 levels, so high-level books go on items in survival.
- **Safety caps**: Lure and Quick Charge stay at 5 (higher stops fishing and crossbows) and Multishot at 20
  (each level fires 2 more arrows). Warnings say why when you ask for more.
- **Other mods' enchantments** are raised too (can be turned off).
- **Per-enchantment limits**, a **per-world** settings file, and the server sends its settings to players.

## Commands
Anyone can look; the world owner or an operator can change settings.

| Command | Does |
|---|---|
| `/maxlevel` | show the settings |
| `/maxlevel help` | list every command |
| `/maxlevel list` | every enchantment and its max |
| `/maxlevel check` | check your held item (warns about levels that break things) |
| `/maxlevel max <1-255>` | max level for all enchantments |
| `/maxlevel enchant <name> <level>` / `normal` / `default` | one enchantment's own max, its normal max, or the global max |
| `/maxlevel on` / `off` | raised levels on or off |
| `/maxlevel safety true/false` | safety caps |
| `/maxlevel modded true/false` | raise other mods' enchantments |
| `/maxlevel anvil <0-39>` | anvil max cost (0 = normal "Too Expensive!") |
| `/maxlevel clashing true/false` | clashing enchantments (Sharpness + Smite) in anvils |
| `/maxlevel anyitem true/false` | any enchantment on any item |
| `/maxlevel world` / `global` | this world's own settings, or the shared ones |
| `/maxlevel reload` | reload after editing the file |

## Config (`config/maxlevel.json`)
`enabled`, `globalMax`, `perEnchant` (0 = normal max), `includeModdedEnchantments`, `safetyCaps`,
`safetyCapLevels`, `anvilMaxCost`, `allowClashing`, `allowAnyItem`. A world can have its own copy
(`/maxlevel world`), saved as `maxlevel.json` in the world folder.

## Multiplayer
Install it on the server too. Players' games follow the server's settings.

## Source
2.0 is new code (`src/main` server and mixins, `src/client`). 1.0 was an edit of the *Max Level 10* mod;
its recovered source is in the git history. License: CC0 (public domain).
