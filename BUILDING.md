# Building, releasing and updating the mods (for the mod author)

Players don't need this file. They just download the `.jar` files from the
[Releases page](https://github.com/Kenny14653/MinecraftMods/releases) and drop them into `mods`.
This file covers rebuilding the jars from source, publishing a release, and moving the mods to a
new Minecraft version.

## What's in the repo

| Folder | What it is | Built by the build script? |
|---|---|---|
| `item-giver/` | Item Giver source (`src/main` runs on both sides, `src/client` only on the client) and `resources/` (fabric.mod.json, textures, language file) | Yes |
| `effect-menu/` | Effect Menu source and resources | Yes |
| `netherrack-furnace/` | Furnace source, resources, and `variants/` (the files that differ between Easy, Normal and Hard) | Yes, one jar per variant |
| `max-level/` | Max Level source (with its mixin) and resources | Yes |
| `max-enchant/` | Max Enchant source and resources | Yes |
| `patches/` | Edits of other people's mods: what changed, and the changed classes | No, see `patches/README.md` |
| `build.ps1`, `build.sh` | Build scripts for Windows and Linux/macOS | |

## What you need
- **JDK 25.** Minecraft 26.2 runs on Java 25. The launcher's built-in Java can't compile, so install
  a JDK, for example **Eclipse Temurin 25** from <https://adoptium.net/>. Afterwards,
  `javac -version` in a new PowerShell window should print `javac 25...`.
- Minecraft 26.2 with the **Fabric** profile, started once, and **Fabric API** in your `mods` folder.
  The scripts compile against those files, so nothing else needs downloading.

## Build
Open PowerShell **in this repo's folder** and run:
```
.\build.ps1 all
```
or a single mod: `.\build.ps1 item-giver`. The jars appear in `dist\`.

- If PowerShell says running scripts is disabled, run this once:
  `Set-ExecutionPolicy -Scope CurrentUser RemoteSigned`
- If your `.minecraft` folder isn't in the usual place, add `-MinecraftDir "D:\path\to\.minecraft"`.
- The first build copies the Minecraft, library and Fabric API jars into `build\classpath`. If you
  update Fabric API or Minecraft, delete the `build` folder so they're collected again.

On Linux or macOS use `./build.sh all` (set `MINECRAFT_DIR` if needed).

Warnings are harmless. Only **errors** stop the build.

## Publish a release
1. Raise the version in the mod's `resources/fabric.mod.json` (`"version": "2.2.0"`).
2. Add a changelog entry in the mod's `README.md` and a line in the main `README.md` changelog.
3. Build it and test it in game. Check that `logs\latest.log` lists the mod with the new version.
4. Commit and push.
5. On GitHub, go to **Releases → Draft a new release**:
   - **Tag:** `<folder>-v<version>`, for example `item-giver-v2.2.0`, created from `main`
   - **Title:** `<Mod name> v<version>`
   - **Notes:** what changed, plus "Minecraft 26.2 · Fabric · needs Fabric API"
   - **Attach** the jar from `dist\` (just the jar, no zip needed)
   - Click **Publish release**.

**Never upload** Minecraft's own jars or anything from `build\classpath`. Those belong to Mojang and
the Fabric project.

## Moving to a new Minecraft version
1. Install the new version with Fabric and the matching Fabric API, and start it once.
2. Delete the `build` folder, then change `"minecraft": "~26.2"` in each mod's `fabric.mod.json`
   (and the `*26.2*` filter at the top of the build scripts) to the new version.
3. Run the build. Compile errors show which Minecraft classes or methods were renamed or removed.
   Fix them one by one, then test everything in game.
4. Edited mods in `patches/`: get the original mod's version for the new Minecraft, then redo the
   change described in that folder's README.
