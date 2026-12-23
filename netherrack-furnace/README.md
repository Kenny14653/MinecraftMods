# Netherrack Furnace

A Java Edition port of **willy**'s Bedrock add-on *Netherrack Furnace*: a furnace made from
netherrack that smelts faster than a normal furnace (about 6 seconds per item instead of 10).

**Download:** [netherrack-furnace-1.0.0](https://github.com/Kenny14653/MinecraftMods/releases/tag/netherrack-furnace-v1.0.0) · Minecraft 26.2 ·
Fabric · needs Fabric API

Pick **one** of the three versions. They're the same furnace with different crafting recipes:

| Version | Recipe |
|---|---|
| **Easy** | 8 netherrack in a ring |
| **Normal** | 8 netherrack around a flint and steel |
| **Hard** | 5 netherrack, 3 netherite ingots and a flint and steel |

## How to use
Craft it, place it, and use it like a furnace: put fuel in the bottom slot and something to smelt
in the top. It smelts ores and raw metals, sand, cobblestone, stone, sandstone, clay, netherrack and
more. In creative it's in the Functional Blocks tab, next to the blast furnace. Break it with a
pickaxe.

## Credit
- **Original Bedrock add-on, design, textures and recipes:** willy.
- **Java port:** made with Claude for this repo.

The original add-on doesn't state a license. If you are willy and want this removed or changed,
please open an issue.

## About the source
The Java source in `src/` was recovered from the released jar with the CFR decompiler (the original
port source wasn't kept), then cleaned up so it compiles again. It builds the same mod.
`variants/` holds the files that differ between Easy, Normal and Hard.
