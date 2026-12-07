# Event Horizon V2.3.3 — Stage 3 Redux: Post-Process Resonance

This is an original depth-aware scene shader, inspired by the rendering architecture of Mishkis' Orbital Railgun (uploaded 1.20.1 release, MIT metadata). No source or assets from that mod are bundled or copied. Its older Satin integration is not carried over to 26.3.

## Changes
- Reconstructs camera-relative surface positions from scene depth and the same-frame inverse view-projection transform.
- Real scene pixels are illuminated by animated radial resonance bands with antialiased white cores, pale-cyan falloff, terrain texture and surface relief.
- Dark sky and unlit scene areas, with an analytic sphere/rim and scene-depth occlusion for the elevated void orb.
- Uses a color snapshot and the read-only scene depth texture; never samples the active color attachment. All texture copying, optional pipeline compilation and mesh uploading happen before the pass begins.
- Uses RenderPearl's reverse-depth convention and handles the documented zero-to-one clip-depth define.
- Preserves the existing camera, strike timing, destruction mechanics, visual-only ECHO mode, schematics, and fallback world-anchored renderer. No changes to server-side code.

## Build (Windows, Java 25)
`gradlew.bat clean build`

Install `build/libs/orbital-cannon-2.3.3.jar` in place of the old version.

## Configuration
In `config/orbitalcannon-render.properties`, set:

```properties
mode=AUTO
quality=CINEMATIC
preview=false
experimentalShader=false
cinematicBlackout=true
realisticPortal=true
depthAwareEclipse=true
```

`depthAwareEclipse` is enabled by default, including when an existing config lacks the key. The new pipeline compiles on demand during a strike, not at startup. `realisticPortal` controls the previous portal shader used in the fallback path, not the new integrated void orb.

## Diagnostics and compatibility
Look in `logs/latest.log` for `Depth-aware scene resonance draw submitted (color snapshot + read-only depth)`. That means the draw was submitted, not that its appearance has been verified. If the optional shader cannot compile or the attachments do not support sampling/copying, the existing Stage 3 eclipse remains available and the log reports the reason. Set `depthAwareEclipse=false` and restart to force the previous geometry path.

The integration uses the same late world-anchored hook as the existing build. The availability, orientation and content of late scene depth can differ under Iris/Sodium, Distant Horizons, and shaderpacks; GUI/hand rendering may alter the final depth/color inputs. Minecraft runtime compatibility is unverified. If the scene is not reconstructed correctly, test with Iris shaders disabled first. Vulkan has not been tested.

## Verification
- Standalone Mesa OpenGL GLSL compile/link and rendered-pixel tests: passed for both clip-depth conventions (synthetic reversed-depth ground plane, foreground occlusion, moving contours, dark core, dark sky, scene restoration).
- Existing fallback portal (10,880 frames), terrain contour (404 frames), and blackout (1,601 frames) Java tests passed.
- Server Java source matches V2.3.2 byte-for-byte.
- Full Minecraft build and runtime test: NOT performed (this environment has Java 21 rather than Java 25). The supplied API dump was used to check RenderPearl signatures, but is not a substitute for running Minecraft.

Stage 4's large strike column and Stage 5's destruction changes are intentionally not included.
