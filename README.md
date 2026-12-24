# Minecraft Mods

My Fabric mods and mod edits for **Minecraft Java 26.2**. Every mod here is a single `.jar` you
drop into your `mods` folder. Download them from the **[Releases page](https://github.com/Kenny14653/MinecraftMods/releases)**
or straight from the [downloads folder](downloads/).

> Fan-made mods. Not affiliated with Mojang or with the authors of the original mods that some of
> these are based on. Back up your worlds before trying new mods.

| Mod | What it does | Key | Download |
|---|---|---|---|
| [Item Giver](item-giver/) | A menu that gives you any item, including blocks with no item (end portal, lava, fire). Also has favorites, an item editor, kits, mob spawning, build tools, random items, inventory sorting and server settings. | **G** | [v2.1.0](https://github.com/Kenny14653/MinecraftMods/releases/tag/item-giver-v2.1.0) |
| [Effect Menu](effect-menu/) | Give yourself any potion effect at any level and time, several at once, with presets, one-click tools, a random generator, automation and an effect HUD. | **K** | [v2.0.0](https://github.com/Kenny14653/MinecraftMods/releases/tag/effect-menu-v2.0.0) |
| [Netherrack Furnace](netherrack-furnace/) | Java port of willy's Bedrock add-on: a faster furnace made from netherrack. Easy, Normal and Hard recipe versions. | none | [v1.0.0](https://github.com/Kenny14653/MinecraftMods/releases/tag/netherrack-furnace-v1.0.0) |
| [Max Level](max-level/) | Raises enchantment max levels (255 by default) with a settings screen: global max, per-enchantment limits, safety caps, anvil options, per-world rules. | **U** | [v2.0.0](https://github.com/Kenny14653/MinecraftMods/releases/tag/max-level-v2.0.0) |
| [Max Enchant](max-enchant/) | J puts your picked enchantments (or every fitting one) on your held item at max level. Shift+J opens the menu to pick them per item, and more. | **J** | [v2.0.2](https://github.com/Kenny14653/MinecraftMods/releases/tag/max-enchant-v2.0.2) |
| [FallingTree: No Limit](patches/fallingtree-no-limit/) | Edited FallingTree with no tree size limit, so giant trees fall in one go. | none | [v25-nolimit](https://github.com/Kenny14653/MinecraftMods/releases/tag/fallingtree-no-limit-v25) |
| [Effortless Building: Unlocked](patches/effortless-building-unlocked/) | Edited Effortless Building where Functional Settings work without cheats or operator status. | none | [v4.3-unlocked](https://github.com/Kenny14653/MinecraftMods/releases/tag/effortless-building-unlocked-v4.3) |
| [World Finder: Coords](patches/world-finder-coords/) | Edited World Finder with an on-screen coordinates checkbox and structure tracking (distance and direction). | none | [v0.2.1-1-coords](https://github.com/Kenny14653/MinecraftMods/releases/tag/world-finder-coords-v0.2.1-1) |

The three "edited" mods replace the original mod. Keep only one copy of each mod in your `mods` folder.

---

## 1. Download and install

### Step 1: Install Fabric (one time only)
1. Install Minecraft **Java Edition** and run version **26.2** once from the launcher.
2. Download the Fabric installer from <https://fabricmc.net/use/installer/> and run it.
3. Pick Minecraft **26.2**, leave "Create profile" ticked, and click **Install**.
4. Download **Fabric API** for 26.2 from <https://modrinth.com/mod/fabric-api> (every mod here needs it).

### Step 2: Install the mods
1. Press **Windows + R**, type `%appdata%\.minecraft\mods` and press **Enter**.
   (If it says the folder doesn't exist, start the Fabric profile once, close the game, and try again.)
2. Copy **Fabric API** and the mod `.jar` files you want into that folder.
3. If you're updating a mod, **delete the old version's jar** first. Two versions of the same mod crash the game.
4. Open the launcher, pick the **fabric-loader-26.2** profile and press **Play**.

Every mod here needs only **Fabric API**. Mod Menu and Cloth Config are optional extras for
FallingTree and Effortless Building's settings screens.

---

## 2. How to use them

Each mod has its own page with full instructions. The short version:

- **Item Giver:** press **G**. Left-click gives the amount you typed, Shift gives a full stack,
  right-click gives one. Ctrl+click opens the item editor. Pages along the top: Items, Kits, Mobs,
  Build, Random, Inventory, Admin.
- **Effect Menu:** press **K**, click an effect, set its time and level, and click Apply. Tick several
  effects to apply them together. Pages along the top: Effects, Active, Presets, Tools, Random, Auto,
  Look, Admin.
- **Netherrack Furnace:** craft it (see its page for the recipe) and use it like a furnace. It
  smelts faster.
- **Max Level:** works on its own. Press **U** to change the max levels and anvil rules.
- **Max Enchant:** hold an item and press **Shift+J**, then tick the enchantments you want for that kind
  of item. After that, **J** puts exactly those on at max level.
- **FallingTree No Limit, Effortless Building Unlocked:** nothing to open; they just work.
- **World Finder Coords:** open World Finder's map and tick **Show coords**. Click **Chat** on a
  structure to track it under your coordinates.

Every key can be changed in **Options → Controls → Key Binds**.

---

## 3. When Minecraft updates

These mods are built for **26.2**. A new Minecraft version usually breaks Fabric mods.

1. In the launcher, keep playing the **fabric-loader-26.2** profile. Updating the game doesn't
   remove it.
2. If you switch to a newer Minecraft, these jars probably won't load. The game shows an
   "incompatible mods" screen or crashes on start. Remove them until an updated version is released here.
3. If something breaks, open `%appdata%\.minecraft\logs\latest.log` (or the newest file in
   `crash-reports`) and include it when you report the problem.

---

## Building from source
See [BUILDING.md](BUILDING.md).

## Licenses
- **Item Giver**, the build script and the docs: [MIT](LICENSE).
- **Effect Menu**, **Max Level** and **Max Enchant**: CC0 (public domain).
- **FallingTree**, **Effortless Building** and **World Finder** edits: LGPL-3.0, the same as the
  originals. Credit and the original source links are on each page.
- **Netherrack Furnace**: the design, textures and recipes come from **willy**'s Bedrock add-on.
  See [its page](netherrack-furnace/) for credit.

## Changelog
- **2026-12-24:** Max Enchant 2.0.2: pick per item what J adds; J adds exactly those at max.
- **2026-12-24:** Max Enchant 2.0.1: J max enchants instantly again, Shift+J opens the menu.
- **2026-12-24:** Max Level 2.0.0 (renamed from Max Level 255; settings screen, per-enchantment
  limits, safety caps, anvil options, per-world rules). Added Max Enchant 2.0.0 (enchanting menu,
  presets, batch enchanting, auto max, server rules).
- **2026-12-23:** Effect Menu 2.0.0 (categories, multi-effect apply, presets, tools, random
  generator, active effects manager, automation, effect HUD, themes, server rules).
- **2026-12-23:** Repo created. Item Giver 2.1.0 (kits, mobs, build tools, random items, inventory
  tools, server admin settings), plus all the earlier mods and edits.
