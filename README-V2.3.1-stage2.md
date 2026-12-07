# Event Horizon V2.3.1 — VOID ASCENT (Stage 2)

This release is the second stage of the Mishkis-inspired visual reset.

## Goals
- Strengthen the world eclipse.
- Add world-anchored contour / topographic target-zone treatment.
- Preserve the player's real first-person perspective.
- Keep the stripped-back Stage 1 void orb style.

## Implemented in this stage
- Added `VoidContours.java` for stacked contour bands, broad scan rings and collapse shells.
- Integrated contour rendering into `CinematicRenderer.java`.
- Adjusted `CinematicBlackout.java` so the eclipse begins earlier and lingers longer.

## Unchanged
- Destruction mechanics.
- Activation flow.
- Elevated portal placement.
- Stage 1 reduced-color void orb.

## Recommended config
```properties
mode=AUTO
quality=CINEMATIC
preview=false
experimentalShader=false
cinematicBlackout=true
realisticPortal=true
```
