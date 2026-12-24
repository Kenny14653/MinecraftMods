# Max Level 255

Raises the maximum level of every enchantment to **255**, or **past it** if you set a higher level with Shift+J
in [Max Enchant](../max-enchant/). Enchantments that only have one level (Silk Touch, Mending, Infinity,
Channeling, curses) are left alone, Lure stops at 5, and Multishot stops at 255.

**Download:** [max-level-255-1.0.1.jar](https://github.com/Kenny14653/MinecraftMods/releases/tag/max-level-255-v1.0.1) · Minecraft 26.2 · Fabric · needs Fabric API

## Versions
- **1.0.1:** Minecraft normally refuses to save levels above 255. Two small mixins
  (`ItemEnchantmentsMixin`, `ItemEnchantmentsMutableMixin`) lift that limit, and the max follows the level set in
  Max Enchant (255 without it).
- 1.0.0: the original. 2.0.0 (settings by `/maxlevel`) is on the Releases page too.

This is an edit of the *Max Level 10* mod (CC0, public domain). It keeps the mod ID `max-level-10`, so it replaces
the original. The 1.0 source was recovered from the jar with the CFR decompiler. License: CC0.
