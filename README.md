# Minecraft Mods

My Fabric mods and mod edits for **Minecraft Java 26.2**. Every mod here is a single `.jar` you
drop into your `mods` folder. Download them from the **[Releases page](https://github.com/Kenny14653/MinecraftMods/releases)**
or straight from the [downloads folder](downloads/).

> Fan-made mods. Not affiliated with Mojang or with the authors of the original mods that some of
> these are based on. Back up your worlds before trying new mods.

| Mod | What it does | Key | Download |
|---|---|---|---|
| [Item Giver](item-giver/) | A menu that gives you any item, including blocks with no item (end portal, lava, fire). Also has favorites, an item editor, kits, mob spawning, build tools, random items, sorting for your inventory, chests and shulkers, and server settings. | **G**, **R** | [v2.2.2](https://github.com/Kenny14653/MinecraftMods/releases/tag/item-giver-v2.2.2) |
| [Effect Menu](effect-menu/) | Give yourself any potion effect at any level and time, several at once, with presets, one-click tools, a random generator, automation and an effect HUD. | **K** | [v2.0.0](https://github.com/Kenny14653/MinecraftMods/releases/tag/effect-menu-v2.0.0) |
| [Netherrack Furnace](netherrack-furnace/) | Java port of willy's Bedrock add-on: a faster furnace made from netherrack. Easy, Normal and Hard recipe versions. | none | [v1.0.0](https://github.com/Kenny14653/MinecraftMods/releases/tag/netherrack-furnace-v1.0.0) |
| [Max Level 255](max-level-255/) | Raises enchantment max levels to 255, or past it with Max Enchant's Shift+J. | none | [v1.0.1](https://github.com/Kenny14653/MinecraftMods/releases/tag/max-level-255-v1.0.1) |
| [Max Enchant](max-enchant/) | Press J to put every enchantment that fits your held item on it. Shift+J sets the level (past 255 too). | **J**, **Shift+J** | [v1.0.3](https://github.com/Kenny14653/MinecraftMods/releases/tag/max-enchant-v1.0.3) |
| [FallingTree: No Limit](patches/fallingtree-no-limit/) | Edited FallingTree with no tree size limit, so giant trees fall in one go. | none | [v25-nolimit](https://github.com/Kenny14653/MinecraftMods/releases/tag/fallingtree-no-limit-v25) |
| [Effortless Building: Unlocked](patches/effortless-building-unlocked/) | Edited Effortless Building where Functional Settings work without cheats or operator status. | none | [v4.3-unlocked](https://github.com/Kenny14653/MinecraftMods/releases/tag/effortless-building-unlocked-v4.3) |
| [World Finder: Waypoints and Coords](patches/world-finder-coords/) | Edited World Finder with saved waypoints on the map, an on-screen coordinates checkbox and structure tracking (distance and direction). | **U** | [v0.2.1-1-waypoints](https://github.com/Kenny14653/MinecraftMods/releases/tag/world-finder-waypoints-v0.2.1-1) |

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
- **Max Enchant:** hold an item and press **J**. **Shift+J** sets the level J gives.
- **Max Level 255:** nothing to open; it follows the level you set with Shift+J.
- **FallingTree No Limit, Effortless Building Unlocked:** nothing to open; they just
  work.
- **World Finder waypoints:** press **U** to save where you are, or right-click the map and pick **Waypoint**.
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
- **Effect Menu**, **Max Level 255** and **Max Enchant**: CC0 (public domain).
- **FallingTree**, **Effortless Building** and **World Finder** edits: LGPL-3.0, the same as the
  originals. Credit and the original source links are on each page.
- **Netherrack Furnace**: the design, textures and recipes come from **willy**'s Bedrock add-on.
  See [its page](netherrack-furnace/) for credit.

## Changelog
- **2026-12-31:** Item Giver 2.2.2 (R sorts your inventory without a chest open).
- **2026-12-31:** Item Giver 2.2.1 (buttons no longer overlap Wurst's).
- **2026-12-31:** Item Giver 2.2.0 (sort chests, shulkers and any other storage) and World Finder waypoints.
- **2026-12-24:** Back to the 1.0 versions with one change: Max Enchant 1.0.3 and Max Level 255 1.0.1 let the level go past 255 (Shift+J sets it).
- **2026-12-24:** Max Enchant 2.0.0 and Max Level 2.0.0 (no menus: keys, commands and config files).
- **2026-12-24:** Added Max Enchant 1.0.2.
- **2026-12-23:** Effect Menu 2.0.0 (categories, multi-effect apply, presets, tools, random
  generator, active effects manager, automation, effect HUD, themes, server rules).
- **2026-12-23:** Repo created. Item Giver 2.1.0 (kits, mobs, build tools, random items, inventory
  tools, server admin settings), plus all the earlier mods and edits.
