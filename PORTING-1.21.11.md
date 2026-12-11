# Spectre 1.21.11 port — work log

Started 2026-12-11. Target: Minecraft **1.21.11** + Fabric Loader 0.20.1 + Fabric API
0.141.7. The 26.2 project stays untouched and buildable.

## Rule for this port

The user's rule: **the menu must stay the same.** The port keeps the custom Spectre
title screen, Join Server overlay, loading screen, custom font, containers, HUD, the
Right Shift workspace, and the SpectreZero module. The port changes the game API
calls underneath them, not the design.

## Area 1 — build setup: done

New project: `Spectre-1.21.11/` (629 sources, copied from 26.2).

| Item | 26.2 | 1.21.11 |
| --- | --- | --- |
| Gradle plugin | `net.fabricmc.fabric-loom` 1.17.21 | `fabric-loom` 1.14.10 |
| Mappings | none (game is not obfuscated) | `loom.officialMojangMappings()` |
| Java | 25 | 21 |
| Loader | 0.19.3 | 0.20.1 |
| Fabric API | 0.155.2+26.2 | 0.141.7+1.21.11 |
| mcef-modern | `0.3.3+mc26.2...` | `0.3.3+mc1.21.11...` |
| Access widener | `official` | `named` |
| Mixin level | `JAVA_25` | `JAVA_21` |

Both access widener entries still match 1.21.11 (`Minecraft.missTime`,
`RenderType.create(String, RenderSetup)`).

Verified: the project configures, remaps Minecraft, and reaches the Java compiler.

## Area 2 — safe API renames: first batch applied

Applied to `Spectre-1.21.11` only. 67 files changed.

| 26.2 | 1.21.11 | Calls fixed |
| --- | --- | --- |
| `mc.gui.screen()` | `mc.screen` (field) | 208 |
| `ChunkPos.pack(x, z)` | `ChunkPos.asLong(x, z)` | 142 |
| `chunkPosition().pack()` | `chunkPosition().toLong()` | 18 |
| `EntityTypes` | `EntityType` | 30 |
| `ContainerInput` | `ClickType` | 42 |

Result: compile errors fall from **1552 to 1148**.

**Warning for the next step:** do not replace `.x()` / `.y()` / `.z()` globally. The
project defines its own `Vec3` and `Pos` records (for example in `Tralalero.java` and
`BuildJobStore.java`) that use accessor methods. A blanket change added 156 new
errors. Replace position accessors only where the value is
`net.minecraft.world.phys.Vec3` / `Vec2`, file by file.

## Remaining work — 1148 errors in 262 files

| Area | Errors | Main cause |
| --- | --- | --- |
| Game logic / modules | 550 | `Vec3.x()`, `mc.gui.hud`, `handleClickType`, packet renames |
| GUI | 170 | `GuiGraphicsExtractor` → `GuiGraphics`, `mc.gui.overlay()` |
| Mixins | 166 | render-state classes, GPU API, moved methods |
| Utilities | 114 | GPU API, `ChunkPos`, render helpers |
| Map / builder | 78 | `GuiGraphicsExtractor`, `Vec3`, screen access |
| Media | 44 | `Identifier`, mcef API |
| Other | 26 | entrypoint, events, chat, account |

Top single causes:

- `GuiGraphicsExtractor` — 170. 1.21.11 has `GuiGraphics`; the 26.2 render-state
  extraction model does not exist. Every render mixin needs a new hook point.
- `.x()` / `.z()` on `Vec3` — 234. Must be done per file (see warning).
- `mc.gui.hud` — 48. 1.21.11 has `Gui.getChat()`, `Gui.setOverlayMessage(...)`, and
  `mc.toastManager` is private; 26.2 moved these into a `Hud` object.
- `gameRenderer.mainCamera()` — 48. 1.21.11 uses `getMainCamera()`.
- GPU layer — about 120. `GpuFormat`, `BindGroupLayout`, `ColorTargetPipeline`,
  `ProjectionMatrixBuffer`, `PrimitiveTopology`, `RenderPass.drawIndexed`. 1.21.11
  uses `RenderType` + `ShaderInstance`. These files are rewrites, not renames.
- `Identifier` → `ResourceLocation`, `ServerboundAttackPacket` name, `Hud` type,
  `handleClickType`, Fabric `keymapping.v1` package.

## Plan for the next sessions

1. **Game logic first** (550 errors). It is the largest and most mechanical part.
   Fix `Vec3`, `mainCamera`, `hud`, click types, packets. Check after each package.
2. **GUI** (170). Replace `GuiGraphicsExtractor` with `GuiGraphics` and port the
   render-state extraction calls. Keep the Spectre look and layout exactly as is.
3. **Mixins** (166). Re-point every mixin target at 1.21.11 methods. Re-check the
   indigo plugin and the access widener. This is where the game can crash at start,
   so each mixin needs a runtime test.
4. **GPU layer and shaders**. Port the custom shaders and render helpers.
5. **Media, map, builder** (122).
6. **In-game test**: title screen, Join Server, loading fade, font, containers,
   HUD, modules, SpectreZero, account switch, multiplayer.
7. Only then tag a release. The release workflow already exists.

## Status of the 26.2 build

Unchanged and green. `gradle :Spectre-26.2:build` passes, the packaging checks pass,
and `dist/spectre-0.9.1+mc26.2.jar` is the installable file. The 1.21.11 project does
**not** compile yet, so there is no 1.21.11 JAR.
