# Studio 2.6.4 — secondary orb distance

The F8 editor now includes Secondary orb distance, from 0 to 100 blocks. This is the nominal horizontal edge-to-edge gap between the main orb and each secondary orb before collapse (not centre-to-centre distance). The orbit radius is the animated main radius + secondary radius + gap. At default radii of 30 and 5 and a gap of 1, the centres orbit 36 blocks apart, as before. The inward collapse still converges on the main centre. With small main orbs and wide spacing, fragments can be farther away than the illuminated terrain or outside the camera view. Actual terrain and burial may hide them. Changing distance does not affect server mechanics or the excavation.

The properties key is secondaryOrbDistance=1. Old presets default to 1. Both GPU and fallback consume this setting; shader ABI 4 reuses the previously unused shape.z parameter, so older overrides are retained on disk but bypassed. Copy current shader sources if you need fresh overrides.

Test in ECHO with the same radius and burial, first distance 0, then 25, viewing from far enough away. Verify convergence still happens. Java CI checks compilation; the added EGL and preset tests must be run separately, and in-game testing is still required.
