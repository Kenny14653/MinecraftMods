# World Finder: Coords

An edit of [World Finder](https://www.curseforge.com/minecraft/mc-mods/world-finder) by **Asashiin**
(source: <https://github.com/Azashiin/WorldFinder>, LGPL-3.0-or-later). It adds:

- A **Show coords** checkbox at the top right of World Finder's screen, which shows your XYZ and the
  way you're facing on screen without pressing F3.
- **Structure tracking:** click **Chat** on a structure in World Finder and it's tracked under your
  coordinates, with its distance and an arrow pointing to it. It says "You're here!" when you
  arrive, and which dimension it's in if you're somewhere else. A **Clear target** button appears
  next to the checkbox. `/locate` results are tracked too.

**Download:** [worldfinder-fabric-26.2-0.2.1-1-coords.jar](https://github.com/Kenny14653/MinecraftMods/blob/main/downloads/worldfinder-fabric-26.2-0.2.1-1-coords.jar) ·
Minecraft 26.2 · Fabric · needs Fabric API. Remove the original World Finder jar first.

## PATCH
Based on World Finder **0.2.1-1** for Minecraft 26.2 (Fabric). No original classes were changed.

1. Added one new class: [`dev/worldfindercoords/CoordsClient.java`](src/dev/worldfindercoords/CoordsClient.java).
2. In `fabric.mod.json`: added `"dev.worldfindercoords.CoordsClient"` to the `client` entrypoints,
   changed `version` to `0.2.1-1+coords`, and added a note to `description`.

To rebuild: compile `CoordsClient.java` against Minecraft 26.2, Fabric API and the original World
Finder jar, add the class to the jar, and make the `fabric.mod.json` change above.

The checkbox setting and the tracked target are saved in `config/worldfinder-coords.txt`.
