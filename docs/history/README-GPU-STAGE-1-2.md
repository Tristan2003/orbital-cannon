# Orbital Cannon 1.3.0 — GPU proof of rendering

Base: the supplied orbital-cannon-fabric-26.3 (4)(1).zip. Rendering API reference: supplied render-api-dump.zip (Minecraft 26.3, Loader 0.20.1, Fabric API 0.169.0+26.3). Original sounds, display entities, textures, damage, camera and server strike logic remain. This is a staged GPU overlay, not the final volumetric renderer.

## Build
Use Java 25. From this folder on Windows:

```
gradlew.bat clean build
```

Install only the new `orbital-cannon-1.3.0.jar` from `build/libs` (not the sources JAR). Remove older Orbital Cannon JARs. Use the same mod version on the client and server. Java compilation and in-game rendering are **not verified** by the author of this patch; the available build environment has Java 21, no 26.3 dependencies or running Minecraft.

## Test without destroying a world
1. First launch a separate test instance with Fabric API and this mod only. Use a disposable creative world.
2. `/give @s orbitalcannon:orbital_remote`.
3. Hold the remote and aim at an unobstructed block 5–20 blocks away. Do not right click. An eight-block cyan/violet layered column with travelling rings should appear above the aimed-at block. This preview has no server entities, particles or destructive actions.
4. A small diagnostic HUD should show Prep, Upload, Hook and Draw counters. Upload and Draw should rise while aiming at the block. Draw means a draw was submitted; it is not proof of correct on-screen pixels. Look for the column too.
5. Only in a disposable world, right click to test an actual strike. The original display effects remain; the new GPU column is an additional overlay. Cosmetic strike-state messages are sent only to clients that advertise support for the packet. At most eight concurrent overlays; visual timing is approximate and packet-start based. Late joiners still see the original effects.
6. Repeat with Sodium, then Iris with shaders off, then Iris with the shaderpack on, then Distant Horizons. Keep the logs for each test. A bypassed classic transparency pass may yield no visible GPU overlay even though the original strike works.

## Config
`config/orbitalcannon-render.properties` is created at first client launch. Close Minecraft before editing.

```
mode=AUTO
quality=HIGH
preview=true
experimentalShader=false
```

- AUTO and GPU both attempt the custom GPU overlay in this proof. VANILLA disables registration of the overlay. Original server effects remain in all three modes; per-client replacement/suppression is intentionally not implemented yet.
- PERFORMANCE/HIGH/ULTRA/CINEMATIC use 12/24/40/64 radial segments. These are geometry presets only, not measured FPS guarantees.
- preview controls the safe aiming preview.
- experimentalShader=false uses the vanilla GLSL stages with a custom pipeline and explicit additive blending; this isolates the render lifecycle from custom GLSL compilation.
- After baseline works, set experimentalShader=true and restart to test the optional custom fragment shader. It uses the GLSL 330 extension declaration from the supplied vanilla shader, matching input location and dynamic transform uniform. Its noise is screen-space and not yet an animated volumetric raymarch. The geometry/ring animation uses CPU time.
- If the experimental shader causes black startup, close Minecraft, set experimentalShader=false (or mode=VANILLA) and restart. A resource-reload shader compiler failure occurs before the runtime draw exception handler can intervene.

## Diagnostics
Search latest.log for `OrbitalCannon/GPU`. It logs pipeline registration, mode, shader selection, installed Sodium/Iris, packet receipt, extraction/prepare/upload/hook/draw counters, and skip/failure reasons. Actual shaderpack state is not queried. No debug command is implemented yet; use the HUD and log.

- Prep rises, Upload stays zero: inspect status for missing compiled pipeline, unsafe encoder or no aimed-at target.
- Upload rises, Hook remains zero: optional classic-transparency mixin is not being called.
- Hook rises, Draw remains zero: check prepared mesh and compiled pipeline status.
- Draw rises but no preview visible: report screenshot/log; projection, depth, compositing or shaderpack interference may still be incorrect.

## Architecture
END_EXTRACTION snapshots positions and cosmetic strike state. BEFORE_RENDER_PASS builds and uploads the staged mesh (never START_MAIN); the public FrontendCommandEncoder guard checks for an open pass and skips if the encoder type/state cannot be confirmed. The optional LevelRenderer classic-transparency TAIL injection submits the prepared draw. END_MAIN retires staged frame allocations; GameRenderer close releases the buffer. These event names and GPU methods were compared to the provided dump; actual event ordering and backend compatibility require runtime testing. Dynamic transforms are allocated at draw using the documented Fabric 26.3 pattern. No custom GLSL is registered by default.

References: supplied rendering API dump and vanilla position_color shader; Fabric's 26.3 world-rendering guide https://docs.fabricmc.net/develop/rendering/world .

## Remaining stages
Verify baseline draw and shader compile, then move beam noise to world/local coordinates and add GPU time uniforms, volumetric scattering, impact sphere/shockwaves, full satellite model and targeting HUD. No claims of real raymarched volume, bloom, distortion, or verified Iris/Sodium compatibility in this release.
