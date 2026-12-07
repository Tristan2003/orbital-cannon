# Event Horizon V2.3.0 — VOID ASCENT (Stage 1)

This release is the first stage of the Mishkis-inspired visual reset.

## Goals
- Remove most decorative portal geometry.
- Remove fantasy/glyph visuals.
- Reduce the palette to black, white and pale cyan.
- Rebuild the sky effect as a dark void orb with a thin luminous rim.

## Implemented in this stage
- Simplified world-space fallback geometry in `RealisticRift.java`.
- Reworked optional portal shader in `realistic_portal.fsh`.
- Faint targeting traces instead of magical seals.
- Compact descending seed and restrained impact domes.

## Unchanged
- Destruction mechanics.
- Elevated portal placement.
- World-anchored blackout mode.
- Activation flow.

## Recommended config
```properties
mode=AUTO
quality=CINEMATIC
preview=false
experimentalShader=false
cinematicBlackout=true
realisticPortal=true
```
