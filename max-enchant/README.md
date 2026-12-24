# Max Enchant

Press **J** to max enchant the item in your hand right away, like 1.0. Press **Shift+J** for an
enchanting menu: put any enchantment at any level (up to 255) on the item you're holding or wearing, see what each one does, preview the result, and apply it. Comes with presets,
batch enchanting, copy and move, random and multiply tools, auto max, and server rules.

**Download:** [max-enchant-2.0.1.jar](https://github.com/Kenny14653/MinecraftMods/releases/tag/max-enchant-v2.0.1) · Minecraft 26.2 · Fabric · needs Fabric API
Works best with [Max Level](../max-level/), so levels above Minecraft's normal max also work in anvils.

## Keys
| Key | What it does |
|---|---|
| **J** | Max enchant the item in your hand right away: every allowed enchantment that fits, at the highest level (Silk Touch or Fortune is picked as set on the Enchant page) |
| **Shift+J** | Open the menu |

Change J, or give the menu its own key ("Open Max Enchant menu", no default), in Options → Controls →
Key Binds → Miscellaneous.

## Enchant page
- **Item:** switch between main hand, off hand, helmet, chestplate, leggings and boots. Books become
  enchanted books.
- **Categories:** Fits this item, All, On this item, Favorites, Recently used, Melee, Bows &
  crossbows, Armor, Tools, Trident, Fishing, Other, Curses, Modded. Plus **search** by name, ID or description.
- **List:** [-]/[+] change a level (Shift: 10 at a time). Right-click adds or removes one at max level.
  Middle-click adds a favorite. Gray = doesn't normally fit this item, red level = clashes with another one.
- **Panel:** the planned enchantments (red ones clash), what the picked enchantment does, its normal
  and allowed max, and quick levels 1, 5, 10, 25, 50, 100, 255 and Max.
- **Apply** puts the plan on the item. **Undo** goes back to how the item is.
- **Max all** and **Clear** happen right away. Silk choice for Max all: Silk Touch, Fortune or random.
- **Random** gives random levels between two numbers (or picks random fitting enchantments if
  nothing is planned). **×N** multiplies every planned level.
- **Copy**, **Paste**, and **Move here** (takes the copied enchantments off the other item).
- **Save preset** saves the plan.

## Presets page
Ten starter presets (Ultimate Sword, Fortune Pickaxe, Silk Touch Pickaxe, Ultimate Axe, Bow,
Crossbow, Armor, Trident, Fishing Rod, Mace). "Max" means the highest level allowed. Apply a preset
to **this item**, **all armor**, **hands + armor**, the **hotbar** or the **whole inventory**. Each
item only gets the enchantments that fit it. Edit levels, rename, duplicate, delete, load into the
plan, and **Export / Import** files in `config/maxenchant/presets`.

## Rules page
- **Auto max my held item:** every second, an enchantable item in your hand with no enchantments
  gets every allowed enchantment at max.
- **Server rules** (operators edit, everyone can see): who can use it (everyone, creative mode only
  or operators only), clashing enchantments allowed, any item allowed, curses allowed, logging, the
  highest level anyone can set, a level cap per enchantment, an allowed list (1.0's whitelist, still
  read from `config/maxenchant.json`) and a blocked list.
- The server checks every request itself (fit, clashes, lists, caps), so a modified client can't get around the rules.

## Commands
`/maxenchant` (max the held item), `/maxenchant clear`, `/maxenchant set <enchantment> <level>`,
`/maxenchant auto`. They follow the same rules as the menu.

## Multiplayer
Install it on the server too. A 1.0 client on a 2.0 server can still press J to max its held item.

## Changelog
- **2.0.1:** J max enchants your held item instantly again, like 1.0. Shift+J opens the menu.
- **2.0.0:** Enchanting menu, categories, descriptions, search, favorites, recent, preview, custom
  levels, quick levels, copy, paste and move, random, multiply, presets with batch apply and
  import/export, armor and off-hand targets, auto max, server rules with permissions and per-enchantment
  caps, more commands, and a fix so the server log isn't flooded on every use.
- **1.0.2:** J or `/maxenchant` puts every whitelisted enchantment that fits on the held item at max level.

The 2.0 source is new. 1.0's source was recovered from the jar. License: CC0 (public domain).
