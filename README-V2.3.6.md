# Event Horizon V2.3.6 — Silent Horizon (Stage 3 refinement)

Based on V2.3.5, with the same 30-second cinematic timeline, strike mechanics and camera controls.

## Changes
- Near-neutral white/cool-grey pressure fronts with narrower bright cores and substantially weaker fill/haze between contours.
- World colour is copied alongside world depth at the existing END_MAIN callback. The late fullscreen pass uses this earlier snapshot to cover layers drawn afterward (hand, hotbar, crosshair and notifications). The first and final 7.5% of eclipse opacity blend the normal late frame in/out, without changing HUD preferences. If early colour cannot be captured, the previous late-colour/depth-aware path remains available; overlays may be visible. If depth capture fails, the existing mesh fallback remains.
- Localized, target-relative refraction samples both scene colour and depth. It is stronger at collapse, bounded to approximately 1.45% of screen height at maximum, rejects large depth jumps, and fades out before recovery. This is screen-space refraction, not physical gravitational lensing.
- No changes to server destruction, activation, portal height, networking or camera.

## Settings (unchanged)
```properties
mode=AUTO
quality=CINEMATIC
preview=false
experimentalShader=false
cinematicBlackout=true
realisticPortal=true
depthAwareEclipse=true
```

## Build and runtime verification
Use Java 25: `gradlew.bat clean build`. Replace the old mod with `orbital-cannon-2.3.6.jar` from `build/libs`.
Check latest.log for `Depth-aware scene resonance draw submitted (early world color + depth, late immersive composite)`. The compatibility fallback is explicitly logged. If Iris renders the hand or another layer into the early snapshot (or after the final composite), those elements may still be visible; runtime verification is required.

## Tests actually run
- Mesa llvmpipe OpenGL GLSL compilation/linking and synthetic colour/depth image tests with both depth conventions. Includes refraction pixel changes, retirement, simulated late-overlay suppression and smooth overlay recovery.
- Standalone Java 21 tests: 7,227 fade samples, 10,880 realistic mesh animation frames, 404 contour frames, crater geometry and 8 vegetation bounds cases.
- Full Java 25 Minecraft build and Iris/Sodium in-game testing not performed in this environment.
