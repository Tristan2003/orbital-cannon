# EVENT HORIZON

**A cinematic dimensional arsenal for Minecraft 26.3 — Fabric.**

Event Horizon brings world-anchored singularities, orbital gravity, dramatic cinematic effects and celestial relics into Minecraft. Independently implemented, with visual inspiration from [Mishkis' Orbital Railgun](https://github.com/Mishkis/orbital-railgun).

## Current release build — 2.9.21

The Phase 4 build expands the celestial arsenal and removes explicit weapon cooldowns.

- **Event Horizon / Rift Key:** two-click targeting, immersive scan HUD, singularity formation, orbital gravity and destructive strike effects.
- **Seraph armour:** a full wearable set that protects against specified Event Horizon effects; not general invulnerability.
- **Judgement Spear:** a descending magical strike against hostile mobs.
- **Seraph Halo:** a persistent crowd-control zone and hostile-projectile deflection.
- **Choir Cannon:** converging light nodes followed by an expanding damage wave.
- **Cherub Array:** orbiting light nodes that attack visible hostile mobs.
- Custom item models, survival recipes, cinematic audio, and an in-game guidebook.

There are no explicit item cooldowns. The flagship strike retains its confirmation and single-active-strike guard; celestial relics share an eight-active-cast workload limit.

## Installation

Requirements:

| Component | Version |
| --- | --- |
| Minecraft | 26.3 |
| Fabric Loader | 0.20.1 |
| Fabric API | 0.169.0+26.3 |
| Java | 25 |

1. Install the matching Fabric Loader and Fabric API.
2. Download the compiled mod from [Releases](https://github.com/Tristan2003/orbital-cannon/releases) once published, or use the [successful build #46](https://github.com/Tristan2003/orbital-cannon/actions/runs/47918916909) (GitHub sign-in required for Actions artifacts).
3. Extract the artifact ZIP and place the normal mod JAR, not a sources JAR, in your `mods` folder. Remove older versions.
4. Use the same version on client and server. Back up your world before playing.

## Controls and safety

Use the Rift Key to mark a target, then confirm with a second right-click. Follow the targeting HUD and in-game guidebook. Experiment in a disposable world first.

**WARNING:** Destructive strikes can permanently remove terrain and builds, and affect entities across a large area. Do not use them near valued builds or on servers without permission. Moving lights, flashes and intense cinematic effects may be unsuitable for photosensitive players.

## Build from source

Install JDK 25 and run:

```bash
./gradlew clean build
```

On Windows:

```bat
gradlew.bat clean build
```

The compiled mod is written to `build/libs/`.

## Documentation

- [Phase 4 — Choir Cannon and Cherub Array](README-V2.9.21-phase-four.md)
- [Cooldown-free weapons](README-V2.9.20-no-cooldowns.md)
- [Seraph arsenal](README-V2.9.18-seraph-arsenal.md)
- [Armour protection](README-V2.9.17-rift-armour.md)
- [Orbital gravity](README-V2.9.16-orbital-gravity.md)
- [Immersive targeting](README-V2.9.15-immersive-hud.md)

Earlier development notes remain in the repository for reference. They describe older behavior and should not override the latest version notes.

## Validation and compatibility

GitHub Actions build #46 completed successfully for Studio 2.9.21. In-game testing has been reported by the maintainer. Rendering-mod and shader-pack compatibility can vary; report your Minecraft, Fabric, mod and graphics configuration when filing issues.

## License

No explicit distribution or source-code license has been selected yet. Public visibility alone does not grant permission to redistribute or modify the project.
