# Effortless Building: Unlocked

An edit of [Effortless Building](https://www.curseforge.com/minecraft/mc-mods/effortless-building)
by **Requios** (source: <https://github.com/Requios/effortless-building-multi>, LGPL-3.0).
**Functional Settings** (the server config button in the radial menu) work in every world without
turning on cheats or being an operator.

**Download:** [effortlessbuilding-fabric-26.2-4.3-unlocked.jar](https://github.com/Kenny14653/MinecraftMods/blob/main/downloads/effortlessbuilding-fabric-26.2-4.3-unlocked.jar)
· Minecraft 26.2 · Fabric · needs Fabric API. Remove the original Effortless Building jar first.

## PATCH
Based on Effortless Building **4.3** for Minecraft 26.2 (Fabric). The operator check
(`Permissions.COMMANDS_GAMEMASTER`) was removed in three places:

| Class | Where | Change |
|---|---|---|
| `nl.requios.effortlessbuilding.screen.RadialMenu` | building the button list | The "server config" button is always added |
| `nl.requios.effortlessbuilding.screen.RadialMenu` | handling the button click | Opens the Server Config screen without the permission check |
| `nl.requios.effortlessbuilding.network.PacketHandler` | receiving server config changes | Accepts the change from any player |

The decompiled edited classes are in [`changed-source/`](changed-source/).

**Heads-up:** on a multiplayer server running this edit, any player can change Effortless Building's
server settings. Use it for singleplayer or servers with friends.
