# Event Horizon V2.3.5 — Stage 3: Extended Eclipse

Refines the working V2.3.4 depth-aware post-process renderer. This is a visual-only update; Stage 4 and the authoritative server destruction mechanics are unchanged.

## Changes
- Increase full-size void radius from 35 to 47 blocks. The scene shader uses a nearly black matte silhouette, narrower white rim and subdued cyan halo, rather than a glossy luminous sphere.
- Replace uniform terrain bands with broader, irregular world-space wavefronts. Preserve sampled terrain texture and surface relief; reduce additive white intensity.
- Slow the impact pressure waves and maintain a residual terrain glow during the aftermath and recovery.
- Use a quintic fade curve with zero slope at the endpoints. Fade in over 48 ticks (2.4 s), hold the eclipse through impact and for 200 more ticks (10 s), then recover over 160 ticks (8 s). The normal 240-tick charge yields a roughly 30-second client visual sequence. These are nominal wall-clock visual timings, independent of server lag.
- Retain the client strike until the fade has reached zero. Keep a zero-area transparent quad in the world draw so that camera/projection capture does not depend on remaining visible geometry during recovery.
- Preserve the same early-depth / late-color RenderPearl integration and visible-world fallback from V2.3.4. This is not a new render hook, and does not include a new gravitational distortion pass or dedicated hand/HUD suppression.

## Install
Build with Java 25: `gradlew.bat clean build`. Replace previous versions of the JAR with `build/libs/orbital-cannon-2.3.5.jar` (check the actual generated filename). Restart after setting the following in `config/orbitalcannon-render.properties`:

```properties
mode=AUTO
quality=CINEMATIC
preview=false
experimentalShader=false
cinematicBlackout=true
realisticPortal=true
depthAwareEclipse=true
```

Use ECHO mode in a disposable world first. Wait for the full fade before activating another strike. The client timing does not extend the server's cooldown. The normal camera remains under player control. If the effect falls back, check `latest.log` for the early depth snapshot and scene resonance draw messages.

## Validation
- 7,227 timeline samples across three charge durations: finite bounded opacity, monotonic recovery, retirement after zero opacity, full-screen quad coverage.
- 10,880 standalone portal geometry frame checks; 404 terrain contour frame checks.
- GLSL compilation, linking and synthetic rendered image checks with Mesa llvmpipe for both reverse-Z clip-depth conventions. Tests include terrain illumination, dark sky/core, animation, occlusion, extended aftermath visibility and recovery to the original scene.
- Minecraft Java 25 compilation and in-game Iris/Sodium verification have not been performed in this environment. Java 21 is used only for the independent geometry and timing tests.
