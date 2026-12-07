# V2.3.4 — Scene resonance depth capture correction

The supplied V2.3.3 gameplay video shows the void orb without terrain illumination. The precise cause is not established without the runtime log. This release addresses a plausible failure: the depth attachment being cleared or replaced before the late full-screen effect.

- Capture a same-frame depth texture snapshot at Fabric END_MAIN, outside the render pass, before later GUI rendering. The API dump exposes the required context.gameRenderer() and texture-copy methods.
- Use the snapshot for late scene compositing. If capture is unavailable, use the existing world-heightfield renderer with a less opaque blackout so terrain remains faintly readable. No new mandatory startup shader.
- Stronger, wider white/cyan terrain crests and preserved surface texture in the post shader.
- Existing server code, targeting, destruction and camera control unchanged.

Configuration (restart Minecraft):
```
mode=AUTO
quality=CINEMATIC
preview=false
experimentalShader=false
cinematicBlackout=true
realisticPortal=true
depthAwareEclipse=true
```
Check latest.log for `World depth snapshot captured before GUI` and `Depth-aware scene resonance draw submitted`. If depth capture is unavailable, the log reports its reason. Draw submission does not prove correct depth values. Test with and without an Iris shaderpack if terrain is still missing.

Validation: GLSL compile/link and synthetic depth-aware output tests pass in Mesa llvmpipe for both reverse-Z clip depth conventions. Minecraft Java 25 build and in-game depth capture are unverified.
