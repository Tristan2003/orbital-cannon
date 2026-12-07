# Event Horizon V2.5.6 — USER PRESET

Applied the supplied visual-editor preset to V2.5.5. This is a compiled-in preset, not a live in-game editor.

- Main radius: grows from 3 to 30 blocks, then contracts at implosion.
- Burial: 50% by sphere height; centre at target surface. Scene shader clips the buried half and checks world depth before drawing the exposed surface or rim.
- Secondary radius: 5 blocks before shrinking at collapse; six orbs orbit at an initial radius of 36 blocks and converge to zero.
- Angular speed: quadratic acceleration from 0.035 radians/tick to nine times that base speed; integrated phase for continuous motion.
- Rim brightness: white at peak, narrow rim only; core is opaque black even during eclipse fade-in. Removed the separate implosion glow shape and disabled the legacy unoccluded portal proxy in fallback mode.
- Total eclipse: 40 seconds at standard 240-tick charge, including 2.4-second fade-in, 20 seconds after impact at full eclipse and 8 seconds of gradual recovery. Terrain contours persist longer in the scene shader.
- Preserves V2.5.5's ground detonation, no sky beam, and the server's bedrock-preserving excavation logic.

Use the depth-aware scene path (`depthAwareEclipse=true`, `cinematicBlackout=true`, `mode=AUTO`, `experimentalShader=false`) for solid black cores. The fallback is additive terrain/orb-rim geometry only, not an opaque core renderer. No new render APIs.

Validation: standalone Mesa GLSL compile/link and synthetic pixel tests under both depth conventions; Java 21 pure geometry/fade checks. Full Minecraft Java 25 build and Iris runtime not tested.
