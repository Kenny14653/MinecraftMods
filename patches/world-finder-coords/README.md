# World Finder: Waypoints and Coords

An edit of [World Finder](https://www.curseforge.com/minecraft/mc-mods/world-finder) by **Asashiin**
(source: <https://github.com/Azashiin/WorldFinder>, LGPL-3.0-or-later). It adds:

- **Waypoints:** save places with a name, color and icon and see them on the map. Press **U** to save
  where you stand, right-click the map (or a structure) and pick **Waypoint**, or use the **Waypoints**
  button at the top left. Left-click a waypoint to center on it, right-click to edit, track or delete it.
  Each world has its own list.
- A **Show coords** checkbox at the top right of World Finder's screen, which shows your XYZ and the
  way you're facing on screen without pressing F3.
- **Structure tracking:** click **Chat** on a structure in World Finder and it's tracked under your
  coordinates, with its distance and an arrow pointing to it. It says "You're here!" when you
  arrive, and which dimension it's in if you're somewhere else. A **Clear target** button appears
  next to the checkbox. `/locate` results are tracked too.

**Download:** [worldfinder-fabric-26.2-0.2.1-1-waypoints.jar](https://github.com/Kenny14653/MinecraftMods/releases/tag/world-finder-waypoints-v0.2.1-1) ·
Minecraft 26.2 · Fabric · needs Fabric API. Remove the original World Finder jar first.

## PATCH
Based on World Finder **0.2.1-1** for Minecraft 26.2 (Fabric). No original classes were changed.

1. Added the classes in [`dev/worldfindercoords`](src/dev/worldfindercoords): `CoordsClient` (coords and
   tracking), and `MapPoints`, `Points`, `Point`, `PointIcon`, `PointsScreen` and `PointEditScreen` (waypoints,
   through World Finder's waypoint API).
2. In `fabric.mod.json`: added `"dev.worldfindercoords.CoordsClient"` to the `client` entrypoints,
   changed `version` to `0.2.1-1+waypoints`, and added a note to `description`.
3. In `assets/worldfinder/lang/en_us.json`: added `key.worldfinder.save_point`.

To rebuild: compile the classes against Minecraft 26.2, Fabric API and the original World
Finder jar, add them to the jar, and make the two file changes above.

The checkbox setting and the tracked target are saved in `config/worldfinder-coords.txt`.
Waypoints are saved in the world's folder (`worldfinder-points.json`), or in `config/worldfinder-points/` for servers.
