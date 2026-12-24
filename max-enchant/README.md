# Max Enchant

Press **J** while holding an item, and it gets every enchantment that fits it. **Shift+J** opens a small box
where you type the level J gives, from 1 up to 2,147,483,647. Typing `/maxenchant` does the same as J.

**Download:** [max-enchant-1.0.3.jar](https://github.com/Kenny14653/MinecraftMods/releases/tag/max-enchant-v1.0.3) · Minecraft 26.2 · Fabric · needs Fabric API
For levels above 255 you also need [Max Level 255 1.0.1](../max-level-255/), which lets Minecraft save them.

## How it works
- Only enchantments on the list in `config/maxenchant.json` are added. By default that's every vanilla
  enchantment except the curses. Edit the list to leave some out.
- The level from Shift+J is saved in the same file as `"level"`. One-level enchantments (Silk Touch, Mending,
  Infinity...) stay at 1, Lure stays at its max, and Multishot stops at 255 so the game doesn't crash.
- On pickaxes and other tools it picks **Silk Touch or Fortune at random**, since they can't go together.
- On a server, only the owner or an operator can change the level.

## Versions
- **1.0.3:** Shift+J sets the level, which can go past 255.
- 1.0.2: the original. 2.0.0 (no menus, more features) is on the Releases page too.

The 1.0.x source was recovered from the 1.0.2 jar with the CFR decompiler. License: CC0 (public domain).
