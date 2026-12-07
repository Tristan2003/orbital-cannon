# Event Horizon Studio 2.6.0 - live editing preview

This first Studio build adds a client-only settings watcher and optional scene shader overrides. It does not change server destruction or the 12-second strike charge.

## Live settings
Launch with Gradle runClient. In the development instance the file is run/config/event-horizon-studio.properties (created on first world extraction). Open it in an editor and save to apply within about one second while a world is rendering. Use ECHO mode for visual-only testing. Defaults are the V2.5.6 preset.

| Key | Default | Range |
| --- | --- | --- |
| mainOrbRadius | 30 | 5-65 blocks |
| burialPercent | 50 | 0-90% |
| secondaryOrbRadius | 5 | 1-8 blocks |
| maximumOrbitalSpeed | 9 | 1-15x |
| rimBrightness | 100 | 0-100% |
| blackoutDuration | 40 | 20-60 seconds |

Duration includes the normal charge and eight-second recovery. Change duration before activation for a clean timeline; live edits can shorten a running strike and cannot revive a retired strike. Other values can be edited during an eclipse. The analytic renderer handles burial/opaque cores; the additive fallback cannot reproduce these exactly.

## Shader hot reload
From the project root in PowerShell:
```powershell
New-Item -ItemType Directory -Force run/config/event-horizon-studio
Copy-Item src/main/resources/assets/orbitalcannon/shaders/core/scene_resonance.*sh run/config/event-horizon-studio/
```
Edit those copies, not the packaged resources. The scene renderer checks their contents about once a second when active. Compile takes place outside a render pass; it can briefly hitch. Both shaders must keep their compatible interfaces, binding layout and GLSL version/extension. Invalid compilation retains the previous pipeline, or loads the bundled shader if there is no previous pipeline. Delete the override files to restore defaults. Check run/logs/latest.log for Studio scene shader compiled or Studio shader rejected. A runtime draw failure may still require restart. No hot reload of Java code.

## Validation
Run Gradle build and test in ECHO before BREACH. A successful CI build verifies Java compilation, not Minecraft/Iris runtime or GPU shader behavior. No timeline scrubber or in-game slider GUI yet.
