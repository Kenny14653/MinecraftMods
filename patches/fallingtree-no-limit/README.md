# FallingTree: No Limit

An edit of [FallingTree](https://www.curseforge.com/minecraft/mc-mods/falling-tree) by **Rakambda**
(source: <https://github.com/Rakambda/FallingTree>, LGPL-3.0). Chopping a log still fells the whole
tree, but there's **no size limit**, so huge trees (giant spruces, mangroves, modded trees) come
down in one go.

**Download:** [FallingTree-26.2-25-nolimit.jar](https://github.com/Kenny14653/MinecraftMods/blob/main/downloads/FallingTree-26.2-25-nolimit.jar) · Minecraft 26.2 ·
Fabric · needs Fabric API. Remove the original FallingTree jar first.

## PATCH
Based on FallingTree **25** for Minecraft 26.2 (Fabric). One class changed:
`fr.rakambda.fallingtree.common.config.real.TreeConfiguration`

| Method | Original | Edited |
|---|---|---|
| `getMaxScanSize()` | `return this.maxScanSize;` | `return Integer.MAX_VALUE;` |
| `getMaxSize()` | `return this.maxSize;` | `return Integer.MAX_VALUE;` |

The decompiled edited class is in [`changed-source/`](changed-source/TreeConfiguration.java). In
the original source, make those two getters return `Integer.MAX_VALUE` to get the same result.
Everything else, including the config file, is unchanged. The two size settings are simply ignored.

**Heads-up:** very large trees can lag for a moment as they fall. That comes with having no limit.
