# Orbital Cannon V1.5.0 — Procedural GPU plasma

This source release builds on V1.4.0. It preserves its visual timeline, server-side effects, damage, destruction, networking, geometry, stock pipeline and mixins. V1.3.0 was reported working; V1.4.0 was not explicitly confirmed in-game. Keep your last working JAR.

## New features

- A paired GLSL 330 vertex/fragment program using the same `GL_ARB_separate_shader_objects` extension and uniform block layouts as the Minecraft 26.3 shaders in the supplied render API dump.
- Time-varying, tileable three-dimensional plasma noise in the fragment shader, downward advection, bright electrical noise ridges, compression bands with derivative-based antialiasing, and stronger translucent cyan/blue shell variation. Amber targeting and the white core are preserved.
- Camera-anchored coordinates with a wrapped clock; preview uses a smaller effect scale. Four quality presets select one to four noise octaves while retaining the V1.4 mesh LOD.
- No extra per-frame GPU buffers or passes are added for the shader. The dedicated `DynamicTransforms.TextureMat` carries time, camera anchor, quality and preview scale; the stock position/color vertex format is retained. Geometry generation and the strike timeline are still CPU-side. This is layered surface plasma, NOT volumetric ray marching, real dynamic lighting, or a bloom/post-process implementation.

## Safe optional compilation

Only the existing stock shader pipeline is registered for Minecraft's startup resource reload. The new pipeline is deliberately **not** registered with `RenderPipelines.register`. When enabled, the first active world effect requests a standalone compiled pipeline using the `GpuDevice.compilePipeline` and `Pending.finishCompile` signatures from the supplied 26.3 dump. Its self-contained shader sources are loaded from the mod JAR via `ShaderSource`; resource packs cannot override these shaders. The pipeline is owned by the mod until GameRenderer shutdown. A direct executor is used outside the render pass; the first preview may briefly hitch while the shader compiles. No new hooks or calls to staged uploads are added during drawing.

If optional compilation throws or returns an unusable pipeline, the same batch uses the stock shader and logs the reason. If a custom draw throws a runtime exception, subsequent frames use the stock pipeline. Restart to retry. A driver hang, fatal native error, or silent incompatibility with another renderer cannot be guaranteed recoverable. The optional pipeline is independent of the resource-reload shader cache, and uses bundled sources rather than hot-reloading them. Resource reloads, world transitions and shutdown remain untested in Minecraft.

## Install and enable

1. Extract the ZIP and open CMD inside `orbital-cannon`. Use Java 25 and run `gradlew.bat clean build`.
2. Remove the previous mod JAR and install `build/libs/orbital-cannon-1.5.0.jar` (not the sources JAR).
3. Start once to create the config if necessary, then exit. Edit the game instance's `config/orbitalcannon-render.properties`. Set:

```properties
mode=AUTO
quality=CINEMATIC
preview=true
experimentalShader=true
```

The shader is deliberately OFF by default and existing configs are preserved. Enable it explicitly and restart Minecraft. Start with HIGH instead of CINEMATIC if FPS is low. VANILLA still disables the client overlay. Both AUTO and GPU keep the original server effects and report stock fallback if the advanced pipeline fails.

4. In a disposable creative world, run `/give @s orbitalcannon:orbital_remote`, hold it and aim at a nearby block for eight seconds without clicking. The miniature preview cycles through charging, discharge and impact.
5. Check the fourth HUD line: `GLSL ready | P <count> S <count>`. P counts submitted custom plasma draws; S counts submitted stock draws. `PLASMA draw submitted` and an increasing P counter are evidence of submission, not proof that pixels are visible. Observe the actual preview as well. If P stays at zero, inspect `latest.log` for `OrbitalCannon/Plasma` and `OrbitalCannon/GPU` entries.
6. If advanced rendering fails, close the game, set `experimentalShader=false`, restart. Check stock rendering first. For compatibility diagnosis, test Fabric alone, then Sodium, then Iris with shaderpack off, then Complementary Reimagined and Distant Horizons. Do not test real strikes in important worlds.

## Validation performed

- Used the supplied Minecraft 26.3 / Fabric 0.169.0+26.3 API dump to inspect `GpuDevice.compilePipeline`, `ShaderSource`, `CompiledRenderPipeline.Pending.finishCompile`, and pipeline builder signatures, and the stock GLSL 330 shader declarations.
- Compiled and linked the exact bundled GLSL programs in Mesa llvmpipe OpenGL 3.3 core (software, not RTX hardware). Rendered offscreen quads for all four quality levels at real and preview scales. Verified nonblank output, changing pixels at different clock times, and continuity across 256-unit camera and 256-second time wrap within the test tolerance. Repeat on a Linux host with EGL/Mesa via `MESA_GL_VERSION_OVERRIDE=3.3 MESA_GLSL_VERSION_OVERRIDE=330 python3 tests/validate_plasma_gl.py`.
- Repeated V1.4's standalone 6,080-frame geometry test across all presets; it passed. This does not test Minecraft render pass handling.
- The full Java 25 Gradle build, Minecraft's RenderPearl GLSL-to-SPIR-V compiler, NVIDIA driver performance, actual in-game drawing and compatibility with Sodium/Iris/shaderpacks/Distant Horizons are NOT verified in this environment (OpenJDK 21 only). The optional runtime compiler integration is a new, untested Minecraft code path. The GLSL test cannot guarantee compatibility with RenderPearl's shader reflection or SPIR-V translation.

## Changed files

- `PlasmaPipeline.java` (new optional runtime compiler/owner)
- `GpuProbe.java` (shader selection, per-draw metadata, fallback and counters)
- `OrbitalCannonClient.java` (shader HUD)
- `RenderSettings.java` (updated config comment, old defaults retained)
- `railgun_plasma.vsh` / `railgun_plasma.fsh` (replace old experimental probe)
- `tests/validate_plasma_gl.py` (optional standalone Linux software-GL smoke test)
- `gradle.properties` (1.5.0)

Older readmes are kept for historical reference. Follow this README for V1.5.0.
