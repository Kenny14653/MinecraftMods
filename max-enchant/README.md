# Max Enchant

Press **J** while holding an item, and it gets every enchantment that fits it, at max level. Version 2.0 has
**no menu**: just keys, `/maxenchant` commands (no cheats needed) and `config/maxenchant.json`.

**Download:** [max-enchant-2.0.0.jar](https://github.com/Kenny14653/MinecraftMods/releases/tag/max-enchant-v2.0.0) · Minecraft 26.2 · Fabric · needs Fabric API
Older: [1.0.2](https://github.com/Kenny14653/MinecraftMods/releases/tag/max-enchant-v1.0.2).
Pairs well with [Max Level 255](../max-level-255/): with it, "max level" means 255.

Remove `max-enchant-1.0.2.jar` before installing 2.0. Your old `maxenchant.json` whitelist is kept.

## Keys
| Key | Does |
|---|---|
| **J** | max enchant the held item. Keeps what it has, never lowers a level. On a book it makes an enchanted book. |
| **Shift+J** | max enchant your armor and both hands (or your whole inventory, see `shiftJ`) |
| not set | whole inventory, undo, repeat last, copy off hand → main hand (set them in Options → Controls → Key Binds → Miscellaneous) |

Sound, particles and a message above the hotbar confirm it. A short cooldown stops holding J from spamming.

## Commands
| Command | Does |
|---|---|
| `/maxenchant` | same as J |
| `/maxenchant gear` / `inventory` | armor and hands / everything you carry |
| `/maxenchant undo` | undo the last change (remembers 10) |
| `/maxenchant repeat` | put your last enchantments on the held item |
| `/maxenchant copy` | copy the off-hand item's enchantments onto the main-hand item |
| `/maxenchant set <enchantment> <level>` | one enchantment at any level (0 removes it) |
| `/maxenchant clear` | remove every enchantment |
| `/maxenchant auto` | auto max whatever gear you hold |
| `/maxenchant preset save/apply/delete <name>`, `preset list` | saved enchantment sets |
| `/maxenchant settings` / `help` | show settings / commands |
| `/maxenchant exclude/include <enchantment>`, `curses`, `clashing`, `cap`, `reload` | world owner or operators only |

## Config (`config/maxenchant.json`)
A guide is written next to it as `maxenchant-help.txt`.
`whitelist` (empty = all), `includeModdedEnchantments`, `exclude`, `includeCurses`, `levelCap`, `perEnchantCap`,
`skipClashing` (false = add everything, like 1.0), `silkTouchOrFortune` (`random`, `silk_touch`, `fortune`, `both`),
`allowAnyItem`, `enchantBooks`, `shiftJ` (`gear` or `inventory`), `whoCanUse` (`everyone`, `creative`, `operators`),
`soundAndParticles`, `messages`, `cooldownTicks`, `undoSteps`, `logActions`. Presets live in `maxenchant-presets.json`.

## Multiplayer
Install it on the server too. The server checks every action and the permissions.

## Source
2.0 is new code. 1.0.2's recovered source is in the git history. License: CC0 (public domain).
