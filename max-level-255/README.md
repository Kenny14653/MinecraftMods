# Max Level 255

Raises the maximum level of every enchantment to **255**. Enchantments that only have one level (Silk Touch, Mending, Infinity,
Channeling, curses) are left alone, and Lure stops at 5.

**Download:** [max-level-255-1_0_0.jar](https://github.com/Kenny14653/MinecraftMods/blob/main/downloads/max-level-255-1_0_0.jar) · Minecraft 26.2 · Fabric ·
needs Fabric API

This is an edit of the *Max Level 10* mod (CC0, public domain), which raised the limit to 10. The
only change is the number: 10 became 255 in
[`EnchantmentMaxLevelMixin.java`](src/main/net/anas/maxlevel10mod/mixin/EnchantmentMaxLevelMixin.java).
It keeps the mod ID `max-level-10`, so it replaces the original. Remove the original jar if you have it.

The source was recovered from the jar with the CFR decompiler. License: CC0 (see LICENSE).
