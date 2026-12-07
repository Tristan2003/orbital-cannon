# EVENT HORIZON / Orbital Cannon 2.0.1

A dimensional breach weapon for Minecraft 26.3 Fabric. An original portal-based redesign of the working rendering architecture; inspired by the cinematic activation of Mishkis' Orbital Railgun, not a port. No external assets or source copied from that mod.

## Build / install
Use Java 25, `gradlew.bat clean build`, then replace the previous orbital-cannon JAR with `build/libs/orbital-cannon-2.0.1.jar`. Keep a backup of the previous build and use a disposable world first. Same Minecraft 26.3, Fabric Loader 0.20.1 and Fabric API 0.169.0+26.3. Install the same mod version on both server and client. This patch preserves the 2.0.0 strike behavior except for removing the anchor requirement.

## Controls and survival progression
- `/give @s orbitalcannon:orbital_remote` obtains the renamed Rift Key, or craft with the included shaped recipe: amethyst shard top centre; crying obsidian, nether star, crying obsidian middle; gold ingot bottom centre.
- Default ECHO mode is visual-only: no terrain destruction or entity damage. Right-click while aiming at a block to mark its X/Z; the strike uses the surface height at that column. Right-click again within 20 seconds to commit. You don't need to keep aiming at the target. Sneak-right-click cancels an outstanding mark. With no mark, sneak-right-click toggles ECHO/BREACH. Modes and locks are session state; reset on server stop. 45-second cooldown begins after commit.
- BREACH no longer requires an anchor or proximity to one. The Rift Anchor remains an optional structure. The existing 512-block targeting range and loaded-chunk requirements still apply.
- One active strike per server. Range 512 blocks; target chunks must already be loaded. No forced camera or player teleport. No entity damage or pull is implemented in this release.
- BREACH carves a surface-relative bowl of radius 24, maximum depth 18, with 480 scheduled positions per tick. Preserves bedrock. Destruction is not reversible and ignores block drops; avoid valued builds, containers and protected areas. This version has no claim/protection integration; only use on trusted servers. If chunks unload, carving stops and already removed blocks are not restored.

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
0–2s: ground seal; 2–7.25s: sky aperture expands (52 blocks above the target); 7.25–10.75s: spiral accretion ribbons, orbiting fragments and reaching tendrils; 10.75–12s: singularity descends; 12s: collapse, plasma burst and shockwaves; 12–20s: portal contracts, dust and residual rim dissipate. Actual server timing is tick-based; client cosmetics start from packet receipt and are elapsed-time estimates, so severe lag may desynchronise them. Late joiners see server display fallback but may miss GPU animation. Dark starfield portal uses a textured display; additive GPU meshes supply luminous layers, not a true view into another dimension or actual volumetric rendering. No continuous beam remains. No terrain gravitational simulation or real dynamic lighting.

## Rendering settings
`config/orbitalcannon-render.properties` (restart after edit):
```
mode=AUTO
quality=CINEMATIC
preview=true
experimentalShader=false
```
Preview while holding the key is miniature and non-destructive. The real ECHO strike is needed to see the animated dark portal texture. AUTO/GPU keep vanilla display effects visible alongside the custom mesh; VANILLA uses only server displays. No silent suppression of fallback. Stock additive pipeline is default and uses the same V1.5 lifecycle. `experimentalShader=true` enables optional, on-demand modified procedural plasma shader; if handled compilation/draw fails, stock pipeline remains. HUD counters show draw submissions, not proof of visible pixels. No new rendering hooks introduced. Shader uses spatial noise, not ray marching. GPU mesh positions are still generated on CPU. Some rendering mods may bypass the draw hook; test configurations individually. Impact tint is a short mild overlay, but the mod includes moving lights and flashes; photosensitive users should avoid strikes or use caution.

## Validation
Version 2.0.1: anchor check removed from server-side commit path; original rendering and crater logic unchanged. Full Minecraft build and runtime unverified.

Standalone Java 21 mesh test: 10,880 frames, peak 7,936 vertices/effect, all four presets; pure crater geometry test: 13,434 maximum positions, 28 batches. Standalone Mesa OpenGL shader compile/link, animation and coordinate/time wrap tests passed. These are not the Minecraft compiler or an actual Minecraft game test. Java 25 and Minecraft runtime are unavailable in the authoring environment, so Gradle build, game startup, recipe loading, build functions, schematic import, server mechanics and Sodium/Iris/Distant Horizons compatibility require verification. Tests and asset/blueprint generators included.

Reference inspiration: https://github.com/Mishkis/orbital-railgun (original project). Event Horizon is independently implemented. The included schematic block maps were decoded from the binary `.schem` files and compared against the build functions; both matched exactly.
