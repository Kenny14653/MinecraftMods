# Max Enchant

Press **J** while holding an item, and it gets every enchantment that fits it, at max level. Typing
`/maxenchant` does the same.

**Download:** [max-enchant-1.0.2.jar](https://github.com/Kenny14653/MinecraftMods/releases/tag/max-enchant-v1.0.2) · Minecraft 26.2 · Fabric · needs Fabric API
Pairs well with [Max Level 255](../max-level-255/): with it, "max level" means 255.

## How it works
- Only enchantments on the list in `config/maxenchant.json` are added. By default that's every vanilla
  enchantment except the curses. Edit the list to leave some out.
- On pickaxes and other tools it picks **Silk Touch or Fortune at random**, since they can't go together.
- Change J in Options → Controls → Key Binds → Miscellaneous.

## Multiplayer
Install it on the server too.

## About the source
The source in `src/` was recovered from the 1.0.2 jar with the CFR decompiler and cleaned up so it
compiles again. The jar's own info says version 1.0.0; the file is 1.0.2. License: CC0 (public domain).
