# Event Horizon V2.5.1 — ORBITAL COLLAPSE

This update refines the six auxiliary void orbs and makes the main detonation much snappier.

## Changes
- The six auxiliary orbs are now smaller.
- They orbit tightly around the main orb instead of traveling outward.
- They accelerate before collapse and dive back into the main orb.
- The main discharge is now much more instantaneous, with a faster onset and shorter visible duration.
- The atmospheric pressure shell also resolves faster to match the sharper detonation.

## Visual intent
The sequence should now read as:
1. main orb forms
2. six smaller orbs begin orbiting it
3. orbit speed increases
4. all six collapse back into the main orb
5. the white strike detonates almost immediately

## Notes
- Bedrock-reaching excavation is preserved from V2.5.0.
- The six orbiting orbs remain visual; they do not create separate craters.
- The fallback world-geometry renderer was updated to match the new orbital behaviour if the scene shader is unavailable.
