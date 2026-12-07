# Event Horizon V2.4.0 — Monolithic Discharge

Stage 4 builds on V2.3.6 Silent Horizon. The depth-aware scene renderer now contains an original analytic finite-cylinder discharge, with scene-depth clipping and optical-path-based core and halo opacity. The previous descending seed is replaced by a single, blunt white column. The effect ramps up over the last two charge ticks, stays at full strength until 13 ticks after impact, and narrows/fades out by 42 ticks after impact. At full strength the core is 46 blocks wide. The top extends 110 blocks above the existing 160-block portal height. A visual lower extension grows down toward the crater (up to 56 blocks below the target). The column does not modify terrain independently.

The shader adds local impact illumination, a depth-tested expanding atmospheric shell, and a stronger collapse refraction envelope. No strobing, forced camera, new render hooks or new mandatory startup shaders. A simpler geometry column is included in the previous stock GPU mesh fallback. Fallback visuals do not provide the same per-pixel occlusion as the scene shader.

The server-side strike, portal height, destruction parameters, schematics, and 30-second eclipse (including 8-second recovery) remain unchanged. Existing configuration remains compatible. For the full effect use `mode=AUTO`, `quality=CINEMATIC`, `preview=false`, `experimentalShader=false`, `cinematicBlackout=true`, `realisticPortal=true`, and `depthAwareEclipse=true` in `config/orbitalcannon-render.properties`.

Build with Java 25 and `gradlew.bat clean build`. Install the new JAR in place of the old one. Use ECHO first in a test world. This release has not been compiled against the actual Minecraft Java 25 dependencies or tested in-game here.

## Validation performed
- Standalone Mesa llvmpipe OpenGL shader compile/link and rendered pixel checks for both tested reverse-depth NDC conventions: column timing, white core, finite width, foreground occlusion, retirement, scene restoration, contours, refraction and simulated HUD compositing.
- Standalone Java 21 math-only tests: 10,880 realistic mesh frames, 7,227 blackout samples, 404 contour frames, baseline geometry tests, crater and vegetation bounds.

The optical effect is an analytic approximation, not physically accurate volumetric scattering. The existing server-side display effects remain for compatibility. Dedicated camera shake and Stage 5 excavation are not included.
