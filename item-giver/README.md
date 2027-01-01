# Item Giver

Press **G** for a menu that gives you any item in the game. That includes every creative-menu item
and variant, items from other mods, and blocks that normally have no item (end portal, end gateway,
nether portal, lava, water, fire and more). There are also pages for kits, mobs, build tools,
random items, inventory tools and server settings.

**Download:** [itemgiver-2.2.2.jar](https://github.com/Kenny14653/MinecraftMods/releases/tag/item-giver-v2.2.2) · Minecraft 26.2 · Fabric · needs Fabric API

## Keys
| Key | What it does |
|---|---|
| **G** | Open Item Giver |
| **[** | Set build Pos 1 to the block you're looking at |
| **]** | Set build Pos 2 to the block you're looking at |
| **R** | In your inventory: sort it (hotbar kept). In a chest or other storage: sort that, or your own items if the mouse is over them. While playing: sort the container you're looking at |

Change them in **Options → Controls → Key Binds → Miscellaneous**.

## Pages
The page buttons are along the top of the menu.

### Items
- **Sidebar:** All items, Favorites, Recently given (last 50), every creative tab including other
  mods' tabs, items not in any tab, and Hidden blocks.
- **Search** by name, ID or tooltip text (for example "sharpness"). Type `@modname` to show one mod.
  A search with no results suggests the closest match.
- **Clicks:** left gives the amount in the box, Shift+left gives a full stack, right gives 1,
  middle (or **F**) adds a favorite, Ctrl+left (or **E**) opens the item editor.
- **Keyboard:** arrow keys move around the grid, Enter gives the selected item.
- **Buttons:** Sort (creative order, A to Z, Z to A, rarity, mod), To (inventory, drop at feet, into
  hand, ender chest), For (you or another online player), Random / Give all.

### Item editor
Name and lore (with `&` color codes), enchantments up to level 255, potion effects with duration
and color, attributes with a slot, durability, unbreakable, glint and rarity. Buttons: Give, Save
favorite, Copy /give, Reset, Back.

### Kits
Named item sets you give in one click. Six starter kits are included. Make a kit from your
inventory or an empty one, then fill it with **Add items**. In a kit, right-click removes an item,
middle-click sets the kit's icon and scrolling changes the amount. **Export** saves a kit file to
`config/itemgiver/kits`. Put a friend's kit file there and press **Import**.

### Mobs
Every summonable mob or object, other mods' too, with search and categories. Options: count, name
tag, baby, no AI, glowing, silent, can't be hurt, hold your items, wear your armor, and spawn at you
or where you look. Spawning 25 or more, or a boss, asks you to confirm. You can save setups.

### Build
Fill box, hollow box, walls, line, sphere, hollow sphere, cylinder, hollow cylinder, replace and
clear. Set positions with **[** / **]** or the buttons. The block can include states
(`minecraft:oak_stairs[facing=east]`), come from your hand, or be copied from the block you look
at. **Undo** keeps your last 5 builds. Builds over 50,000 blocks ask you to confirm.

### Random
Enchanted weapon, armor, tool or book, potion, suspicious stew, firework, music disc, spawn egg,
any item, block palette, loot bundle and **Surprise me!**. Enchantment strength can be Normal,
Boosted (up to 10) or Extreme (up to 255). You see each result first, then Give, Reroll,
Customize or save it.

### Inventory
Sort inventory (hotbar kept), sort everything, stack duplicates, sort the chest you're looking at,
sort ender chest, sort inside the shulker boxes and bundles you carry, save as kit, and clear hotbar, inventory or everything (each clear asks you to confirm).

**Sorting storage:** chests, double chests, barrels, shulker boxes, ender chests, hoppers, dispensers,
droppers, chest minecarts and boats, donkey and llama chests, and most other mods' storage get **Sort**
and **Stack** buttons when you open them. **Sort by** picks the order (type, name or amount) and **Chest
buttons** hides the buttons. Furnaces, crafting tables and other machines are left alone.

### Admin (servers)
Who can use the mod (operators or everyone), on/off switches for hidden blocks, mob spawning,
build tools, inventory tools and giving to others, limits on amounts, mob counts and build size,
a blocked-items list (`minecraft:tnt`, or a whole mod with `modname:*`), an allowed-items-only
list and action logging. Operators and the singleplayer world owner can always use everything.
Saved in `config/itemgiver-server.json`.

## Multiplayer
The server needs the same version of Item Giver. Players without permission get a message instead
of the item.

## Files it saves
- `config/itemgiver.json`: favorites, recent items, kits, saved mob setups and menu settings.
- `config/itemgiver/kits/`: exported kits.
- `config/itemgiver-server.json`: server rules.

## Changelog
- **2.2.2:** R sorts your inventory without a chest open. It's ignored while you type in a search box.
- **2.2.1:** Sort and Stack sit beside the "Inventory" label and avoid other mods' buttons (they overlapped Wurst's
  Steal and Store).
- **2.2.0:** Sort chests, shulker boxes and any other storage: buttons in the container, the R key, sorting
  what you look at, and sorting inside carried shulkers and bundles. Sort by type, name or amount.
- **2.1.0:** Kits, Mobs, Build, Random, Inventory and Admin pages; give to other players; navigation bar.
- **2.0.0:** Category sidebar, favorites, recently given, sorting, search history and suggestions,
  keyboard navigation, give modes, item editor.
- **1.1.0:** Shows everything in the creative menu, including every variant (enchanted books,
  potions, goat horns...) and other mods' items.
- **1.0.0:** First version: item menu with hidden blocks.
