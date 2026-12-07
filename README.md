# EVENT HORIZON / Orbital Cannon 2.1.6 — ABSOLUTE ECLIPSE

A dimensional breach weapon for Minecraft 26.3 Fabric. An original portal-based redesign of the working rendering architecture; inspired by the cinematic activation of Mishkis' Orbital Railgun, not a port. No external assets or source copied from that mod.

## Build / install
Use Java 25, `gradlew.bat clean build`, then replace the previous orbital-cannon JAR with `build/libs/orbital-cannon-2.1.6.jar`. Keep a backup of the previous build and use a disposable world first. Same Minecraft 26.3, Fabric Loader 0.20.1 and Fabric API 0.169.0+26.3. Install the same mod version on both server and client. This patch adds new world-anchored eclipse visuals while preserving the clean HUD, vegetation fix and Cataclysm effects.

## Controls and survival progression
- `/give @s orbitalcannon:orbital_remote` obtains the renamed Rift Key, or craft with the included shaped recipe: amethyst shard top centre; crying obsidian, nether star, crying obsidian middle; gold ingot bottom centre.
- Default ECHO mode is visual-only: no terrain destruction or entity damage. Right-click while aiming at a block to mark its X/Z; the strike uses the surface height at that column. Right-click again within 20 seconds to commit. You don't need to keep aiming at the target. Sneak-right-click cancels an outstanding mark. With no mark, sneak-right-click toggles ECHO/BREACH. Modes and locks are session state; reset on server stop. 45-second cooldown begins after commit.
- BREACH no longer requires an anchor or proximity to one. The Rift Anchor remains an optional structure. The existing 512-block targeting range applies; the target chunk must be loaded.
- One active strike per server. Range 512 blocks; the target chunk must already be loaded. Unloaded crater columns are skipped. No forced camera or player teleport. No entity damage or pull is implemented in this release.
- BREACH carves a surface-relative bowl of radius 64, maximum depth 56, with at most 1,600 work iterations per server tick. The nominal terrain geometry covers 294,572 block positions (185 full-budget ticks before additional surface vegetation and column skips). Each column now starts at WORLD_SURFACE and ends at the original MOTION_BLOCKING-relative crater floor, so grass, flowers, tall plants and other non-motion-blocking blocks above the terrain are explicitly removed. Additional positions share the same per-tick budget. Existing low-update flags remain for performance; no extra destruction outside the crater is introduced. Preserves bedrock. Destruction is not reversible and ignores block drops; avoid valued builds, containers and protected areas. This version has no claim/protection integration; only use on trusted servers. Unavailable columns are skipped without force-loading chunks; actual block removal varies with air, bedrock, world bottom and chunk availability. Carving continues after the visual sequence until the queued columns are processed. Completion reports the number of removed blocks and skipped columns.

## Structure blueprints
`schematics/` has two original Sponge v2 `.schem` files, layer-by-layer text plans, material lists and isometric previews. The v2 files use 1.21-era vanilla block IDs with DataVersion 3953; import into a compatible schematic tool. Import has not been tested in-game. These are not Litematica files.
- Rift Anchor (17 x 6 x 17), optional decorative structure.
- Rift Observatory (25 x 9 x 17), decorative viewing deck.
For creative testing with cheats enabled, use the built-in function at a clear site (X Y Z is the centre of the foundation, not a corner):
```
/execute positioned X Y Z run function orbitalcannon:build/rift_anchor
/execute positioned X Y Z run function orbitalcannon:build/rift_observatory
```
Functions place only the listed non-air blocks and can overwrite existing blocks. A schematic paste can also clear its air volume. The observatory is optional; put it well outside the strike radius. If functions are unavailable, use the included layers to build by hand.

## Visual timeline
0–2s: ground seal; 2–7.25s: sky aperture expands (160 blocks above the target); 7.25–10.75s: spiral accretion ribbons, orbiting fragments and reaching tendrils; 10.75–12s: singularity descends; 12s: collapse, plasma burst and shockwaves; 12–20s: portal contracts, dust and residual rim dissipate. Actual server timing is tick-based; client cosmetics start from packet receipt and are elapsed-time estimates, so severe lag may desynchronise them. Late joiners see server display fallback but may miss GPU animation. Dark starfield portal uses a textured display; additive GPU meshes supply luminous layers, not a true view into another dimension or actual volumetric rendering. No continuous beam remains. No terrain gravitational simulation or real dynamic lighting.

## Rendering settings
`config/orbitalcannon-render.properties` (restart after edit):
```
mode=AUTO
quality=CINEMATIC
preview=true
experimentalShader=false
cinematicBlackout=true
```
Preview while holding the key is miniature and non-destructive. The real ECHO strike is needed to see the animated dark portal texture. AUTO/GPU keep vanilla display effects visible alongside the custom mesh; VANILLA uses only server displays. No silent suppression of fallback. Stock additive pipeline is default and uses the same V1.5 lifecycle. `experimentalShader=true` enables optional, on-demand modified procedural plasma shader; if handled compilation/draw fails, stock pipeline remains. GPU diagnostics remain in latest.log (draw submissions are not proof of visible pixels); the on-screen debugging panel has been removed. The cinematic strike progress display remains. V2.1.4 replaces the detached cinematic camera with a same-frame world-anchored eclipse composite. The actual world draw supplies the camera-relative position, model-view matrix and projection buffer slice; after the GUI, the background fades to black and the original rift geometry is redrawn with those world transforms. Look around freely: the rift stays at the target in world space and is not pinned to the screen. Only successful world draws can trigger the composite; if that hook is bypassed, normal rendering remains. The composite uses stock shaders, not Mishkis' post-processing code. It does not include server display textures or ordinary particles during full blackout. Set cinematicBlackout=false to disable; VANILLA mode bypasses it. Shader uses spatial noise, not ray marching. GPU mesh positions are still generated on CPU. Some rendering mods may bypass the draw hook; test configurations individually. Impact tint is a short mild overlay, but the mod includes moving lights and flashes; photosensitive users should avoid strikes or use caution.

## Absolute Eclipse (2.1.6)
Additional geometry is rendered only in the late world-anchored eclipse composite, using its existing stock additive pipeline and a single shared draw. The aperture gains a tapered luminous corona, tilted warped halos, curved accretion streams and deterministic inward debris tracks. The crossing adds a finite twisted wake. Impact adds two expanding gradient pressure domes and localized luminous fragments. All positions are camera-relative world coordinates, so looking away still moves the effect off screen. Blackout timing and actual camera are unchanged. No new shader registrations or GPU resource ownership; no actual refraction, lensing, post-processing shader or volumetric integration. Geometry is CPU-generated and GPU-rasterized. The extra effects respect the existing quality/LOD segment count. Set cinematicBlackout=true and mode=AUTO or GPU to see them during real ECHO or BREACH strikes. The miniature preview does not trigger the eclipse. Server source, crater, sounds and schematics are unchanged.

## Validation
Version 2.1.6: standalone EclipseSpectacleSmokeTest checks all four quality levels, both full and miniature scales, finite geometry, color bounds, world translation, frame budgets and phase boundaries. Full Java 25 compilation, render hook execution and in-game visuals remain unverified.

Version 2.1.4: World-anchored eclipse composite, real camera perspective, no automatic framing, same-frame capture only. Minecraft compilation and runtime unverified.

Version 2.1.3: Late full-frame cinematic composite, automatic isolated rift framing, no world HUD or hand at full opacity, original gameplay and assets unchanged. Full Java 25 compilation and runtime testing remain unverified.

Version 2.1.2: Removed the on-screen debug panel and retained the cinematic strike HUD and log diagnostics. Full Java 25 build and runtime testing remain unverified.

Version 2.1.1: surface-column bounds regression test covers bare ground, single- and double-height vegetation, previously floating vegetation, shallow rim, and world-bottom clipping. No visual changes. Full Java 25 build and in-game vegetation removal remain unverified.

Version 2.1.0: anchor-free activation retained, larger progressive crater, higher and wider rift, wider impact visuals, and optional cinematic blackout. Full Minecraft build and runtime unverified.

Standalone Java 21 mesh test: 10,880 frames, peak 7,936 vertices/effect, all four presets; pure crater geometry test: 294,572 maximum positions, 185 nominal batches; V2.1.4 full-frame fade: 1,601 samples. World camera alignment requires in-game validation. Prior release standalone Mesa OpenGL shader compile/link, animation and coordinate/time wrap tests passed; shader resources unchanged in 2.1.0. These are not the Minecraft compiler or an actual Minecraft game test. Java 25 and Minecraft runtime are unavailable in the authoring environment, so Gradle build, game startup, recipe loading, build functions, schematic import, server mechanics and Sodium/Iris/Distant Horizons compatibility require verification. Tests and asset/blueprint generators included.

Reference inspiration: https://github.com/Mishkis/orbital-railgun (original project). Event Horizon is independently implemented. The included schematic block maps were decoded from the binary `.schem` files and compared against the build functions; both matched exactly.

## V2.2.0
See [README-V2.2.0.md](README-V2.2.0.md) for the new realistic portal shader, fallback and testing instructions.
