# Orbital Cannon V1.4.0 — Railgun visual overhaul, stage 1

Built from the supplied V1.3.0 GPU proof source, which the player reported runs. This release changes visual presentation, not authoritative strike mechanics. It is a source release, not a precompiled or Minecraft-tested JAR.

## What's new

- Time-phased targeting marks and shrinking amber/cyan reticle, then downward compression pulses.
- Brief descending white-hot lance in the last two estimated charge ticks, tapered cyan/blue shells and moving irregular luminous ribbons.
- Separate initial white flash and expanding cyan plasma dome, three independently timed pressure rings, translucent hemisphere, energy shards, and a decaying ion trail.
- Miniature non-destructive eight-second preview with a three-second charge. The real strike retains the original six-second server charge. Preview cycles when holding the remote and aiming at a block within the existing 48-block pick range. It is suppressed during active strike overlays.
- Diagnostic HUD shows PREVIEW/STRIKE, animation phase and quality, including during a real strike when the remote is not held.
- Narrower blue/white server display beam during charge and impact so that it does not dominate the GPU overlay as much. Existing fallback rings, flash, particles, sounds and camera remain. There is no new per-client suppression of those server displays.
- Distance-based cosmetic mesh detail: at >256 horizontal blocks the real effect is capped at 24 radial segments; at >512 blocks at 12.

## Architecture / compatibility

The existing `GpuProbe` pipeline, blend/depth settings, default stock Minecraft GLSL, optional experimental fragment shader, END_EXTRACTION snapshot, BEFORE_RENDER_PASS guarded staged upload, optional classic-transparency draw hook, END_MAIN cleanup and GameRenderer close hook are unchanged in substance. `RailgunVisuals` generates quads for the existing batch. It is CPU-animated geometry drawn on the GPU; it is not new GPU-side time-uniform noise or true volumetric raymarching. No new custom shader is registered by default. The server packet is unchanged; cosmetic timing uses local elapsed wall-clock time since receiving the initial packet, so server lag or network delays can desynchronize it from the actual impact. No new gameplay damage, crater changes, or camera shake logic is introduced.

All original fallback effects remain, so AUTO and GPU still draw an overlay rather than selectively hiding server entities. VANILLA disables the client overlay. As in V1.3, the HUD and log reveal when the GPU hook is not submitting. The user reported V1.3 ran, but did not explicitly confirm DRAW counter behavior or every rendering configuration. Sodium/Iris/shaderpack compatibility of this revision is unverified.

## Build and install

1. Back up your working V1.3.0 JAR and world. Extract this archive, then enter the `orbital-cannon` directory containing `gradlew.bat`.
2. Use Java 25, verify with `java -version`, run `gradlew.bat clean build`.
3. Remove the old mod JAR from the instance's mods folder, then install `build/libs/orbital-cannon-1.4.0.jar` (not the sources JAR). Server and client should run matching versions.
4. In `.minecraft/config/orbitalcannon-render.properties`, start with `mode=AUTO`, `quality=HIGH`, `preview=true`, and **`experimentalShader=false`**. Restart after editing. Existing configs are retained; check that the shader flag really is false.
5. Open a disposable creative world, run `/give @s orbitalcannon:orbital_remote`, aim at a nearby block without clicking, and keep looking for eight seconds. Observe charge, brief discharge, pressure waves and fading trail. Confirm Upload and Draw both increase. For a real strike, use a disposable world only.
6. Test Fabric alone first if anything fails, then Sodium, Iris (pack off), then the shaderpack and Distant Horizons. If the preview is invisible or the game fails, send `latest.log` and a screenshot of the HUD. If startup fails, revert to V1.3.0; if the shader was enabled, set `experimentalShader=false`.

## Verification performed here

Standalone `RailgunVisuals` and `tests/RailgunVisualsSmokeTest.java` compiled under OpenJDK 21 and ran successfully. Test covered 6,080 sampled frames across 12/24/40/64 radial segments for preview and real strike, with valid finite positions, bounded [0,1] colors, nonempty quad-aligned mesh counts, maximum 8,512 vertices per effect per frame (Cinematic), 3,440 on High. This is a geometry test, not a test of the Minecraft renderer or GPU performance. The full Gradle/Minecraft build and in-game test require Java 25 and the Minecraft dependencies; not run here. Shader files and GPU API calls were retained from V1.3.0. Original API dump reviewed for existing render events and pipeline APIs.

To repeat standalone test from the source root (PowerShell or CMD):

```bat
mkdir mesh-test-classes
javac -d mesh-test-classes src\client\java\com\example\orbitalcannon\client\RailgunVisuals.java tests\RailgunVisualsSmokeTest.java
java -cp mesh-test-classes com.example.orbitalcannon.client.RailgunVisualsSmokeTest
```

## Remaining development

Actual synchronized server phase messages, GPU-side world-space procedural shader animation, genuine volumetric scattering, post-process bloom/distortion, true dynamic lighting, detailed 3D railgun spacecraft and full-screen targeting interface are later stages. This release intentionally does not introduce new rendering APIs to the working pipeline before the visual changes are tested.
