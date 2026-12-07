# Event Horizon V2.3.2 — VOID ASCENT / Terrain Resonance (Stage 3)

This stage replaces the planar contour meshes from Stage 2 with sampled terrain illumination. It follows loaded Minecraft surface heightmaps and redraws pale cyan / white radial pressure bands during the world-anchored eclipse. The player's normal camera, void orb, shader options and server mechanics are preserved.

## Changes
- `ContourTerrain`: bounded 320-by-320-block heightfield, published as an immutable-in-use snapshot after each sweep. Reads only loaded chunks during extraction, with no more than 1024 samples per extraction; resamples after a 200 ms pause. Grid spacing: Performance 4 blocks, High 3 blocks, Ultra and Cinematic 2 blocks.
- `VoidContours`: radial contours with smooth core/halo intensity; horizontal patches and short vertical step connectors on the heightfield. Up to nine charge bands and three moving impact fronts. No floating ring cylinders in the eclipse.
- `GpuProbe` and `CinematicRenderer`: pass the matching snapshot and camera Y through to the existing world-anchored late composite. No new rendering events, GPU pipeline or mandatory shader.
- `RealisticRift`: omit the previous planar ground trace in the eclipse, fix possible NaN opacity at the fallback sphere poles.
- `CinematicBlackout`: complete the fade before the existing 160-tick post-impact effect retirement, avoiding an abrupt lighting reset.

## Limitations
This is a heightmap-based geometry approximation, not a depth-buffer post-processing shader or an exact outline of every terrain block. Sampled heights update periodically and cannot capture caves, overhangs or unloaded chunks. The late composite preserves its previous no-depth-test overlay behavior. Large terrain steps do not generate unbounded vertical light walls. Peak geometry depends on terrain complexity. Select High or Performance if needed.

## Recommended configuration
In `config/orbitalcannon-render.properties`, set:

```properties
mode=AUTO
quality=CINEMATIC
preview=false
experimentalShader=false
cinematicBlackout=true
realisticPortal=true
```

Restart Minecraft. Build with Java 25 using `gradlew.bat clean build`. Remove the previous mod JAR before installing the new one. Test first in ECHO mode in a disposable world with loaded surrounding chunks. Check the effect from a hillside and from above, then test BREACH mode and observe the contour height refresh after impact.

## Verification
Standalone Java 21 pure-geometry tests passed: 404 terrain contour frames (122540 peak contour vertices on the synthetic test terrain), 10880 existing portal frames, and 1601 blackout frames. Tests cover all four quality presets, missing data, height refresh, sampling budget, camera height and finite vertex attributes. Full Minecraft 26.3 Java 25 compilation, runtime visuals and Iris/Sodium compatibility are not verified here.
