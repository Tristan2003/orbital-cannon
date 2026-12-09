# Studio 2.9.23 — GPU celestial arsenal

Four relics now have continuous depth-tested world geometry, submitted through a dedicated RenderPearl staged buffer in the same verified classic-transparency hook as Event Horizon. Stock position-color GPU shaders, separate alpha-blended dark spheres and additive radiance, no changes to the flagship compositor. Procedural geometry is generated on CPU and rasterized on GPU; no actual gravitational refraction, bloom post-processing, custom GLSL raymarch or volumetric integration yet.

- Judgement Spear: contracting charge rings and dark mote, authoritative impact packet triggers a descending 50-block solid luminous mesh with cyan/violet envelopes, helical filaments, ground corona and fading trail.
- Seraph Halo: smoothly rotating tilted annuli, central dark sphere and persistent luminous orbital layers.
- Choir Cannon: converging dark spheres with accretion rings and energy channels, expanding layered shockwave.
- Cherub Array: six miniature black-hole silhouettes with orbiting rings and GPU-rendered attack ribbons, including final convergence.

Server snapshots are sent at most every four ticks plus final snapshots, to nearby compatible clients. Judgement discharge starts only after server impact snapshot. Visual timing between packets is estimated locally. Stale snapshots and world transitions retire visuals; client render state is bounded (16 casts, 64 short-lived rays). Existing particles are deliberately retained in every mode as fallback; this can increase visual density. VANILLA skips GPU relics. GPU errors disable only relic mesh drawing. Classic-transparency hook may be bypassed by renderer mods. No damage, cooldown, targeting, recipe, terrain or server workload cap changes. New standalone geometry test checks finite coordinates, quad alignment and per-cast vertex budget. CI and in-game checks required.
