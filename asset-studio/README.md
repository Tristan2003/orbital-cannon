# EVENT HORIZON Asset Studio — Eden Apple

Two separate authoring paths. The default runtime remains the animated GeckoLib Apple.
No combat, server, orbital or armour code changes.

## Install the editors

- Blockbench: https://www.blockbench.net/downloads
- In Blockbench, File > Plugins, search for "GeckoLib Models & Animations", install and restart.
- Blender LTS: https://www.blender.org/download/lts/
- GeckoLib documentation: https://wiki.geckolib.com/docs/geckolib5/making-models/blockbench-plugin-usage/
- Export documentation: https://wiki.geckolib.com/docs/geckolib5/making-models/exporting-the-files/

## A — Blockbench: existing animated Minecraft asset

In PowerShell at the repository root:
    python tools/eden_asset_studio.py export

Open asset-studio/blockbench/eden_apple/eden_apple.geo.json in Blockbench. Convert Project to
GeckoLib Animated Model if it opens as Bedrock. Set the project type to Item. Import
eden_apple.png in Textures and load eden_apple.animation.json in Animate. Save the editable
project as eden_apple.bbmodel. Export the model and animations into that same workspace
using the GeckoLib export commands. Keep the model identifier geometry.eden_apple and
clip names eden.idle, eden.switch, eden.attack, eden.charge. Export PNG with matching
model texture dimensions. Optional display JSON: eden_apple.display.json (only display
transforms are merged into the runtime item model). Keep 1–239 cuboids and <=128 bones.
Use the following to preview validation, then explicitly install:

    python tools/eden_asset_studio.py validate
    python tools/eden_asset_studio.py install --apply
    .\gradlew.bat clean build
    .\gradlew.bat runClient

Install backs up the current runtime model/animation/texture/display to asset-studio/backups.
The default export refuses to overwrite editable workspace files. --force is explicit.
Do not use --force if you have unpublished edits.

## B — Blender: smooth detailed polygon asset

Run Blender using its actual installed executable path. Example for 5.2 LTS:
    & "C:\Program Files\Blender Foundation\Blender 5.2\blender.exe" --background --python tools/blender_eden_apple.py -- --render

If Blender is installed elsewhere, change the path. Or open Blender's Scripting workspace,
open tools/blender_eden_apple.py and Run Script (default output is relative to Blender's current
working directory; the terminal command is recommended). Script creates a new scene;
run it in a fresh Blender session, not with unsaved work. Outputs:
    asset-studio/blender/eden_apple/eden_apple.blend
    asset-studio/blender/eden_apple/eden_apple.glb
    asset-studio/blender/eden_apple/eden_apple_preview.png (with --render)

Smooth sphere, seven shaped rings, distinct materials, hover rig, keyframes and studio camera.
Edit the .blend freely. For Minecraft native preview, export a static GLB at frame 1 with
only the eight mesh objects selected; disable animations, skinning and compression/required
extensions. No external buffers/textures; opaque triangles only. Keep <=24,000 triangles
and <=32 mesh parts. GLB Y-up conversion is performed by Blender.

    python -m pip install numpy Pillow trimesh
    python tools/import_weapon_mesh.py asset-studio/blender/eden_apple/eden_apple.glb --item eden_apple --author "Event Horizon" --source "Original Eden Apple Blender model" --license MIT --output build/design-packs/eden-apple-blender-preview.zip
    New-Item -ItemType Directory -Force .\run\resourcepacks | Out-Null
    Copy-Item .\build\design-packs\eden-apple-blender-preview.zip .\run\resourcepacks\ -Force
    .\gradlew.bat runClient

Enable the Eden Apple native preview resource pack in Minecraft. Disable it to immediately
restore the default GeckoLib model. This route only swaps item appearance; it does not
change combat or the existing held world refraction. The native mesh is static, fullbright,
and uses base color/texture only; Blender's PBR/emission strength, keyframes and real
distortion are NOT imported by the EHM renderer. The .blend remains editable and animated.
GeckoLib cuboid animation is the production route until an animated polygon renderer is
implemented. The optional native preview is normalized to an approximate .86-unit width
and centered at (.5,.94,.5), so hand alignment needs a game test.

## Verification

CI verifies the exact live Blockbench exports, rejection of invalid models, the GLB
importer with a smooth mesh fixture, triangle budget, texture data and resource pack
paths. The Blender GUI and Blender scene rendering still need testing on a machine with
Blender installed. No local editor installation is performed by the repo scripts.

## C — Animated polygon preview (alpha.5)

Use your existing generated GLB (no need to regenerate Blender artwork):
    python tools/import_weapon_mesh.py asset-studio/blender/eden_apple/eden_apple.glb --item eden_apple --animated --author "Event Horizon" --source "Original Eden Apple Blender model" --license MIT --output build/design-packs/eden-apple-animated.zip
    Copy-Item .\build\design-packs\eden-apple-animated.zip .\run\resourcepacks\ -Force
    .\gradlew.bat clean build
    .\gradlew.bat runClient

Disable the old Native Eden Apple Preview and enable Animated Eden Apple. The same GLB
is now rendered through GeckoLib's actual renderPosed bone snapshots: hover, scale,
mode-switch, attack and charge, with independent counter-rotations of the imported
ring parts around their original node axes. The core is untinted and rings use
the selected mode palette. Keep the original eight Blender object names when editing.
The EHM1 triangles and EHA1 rig metadata are validated together on model bake;
invalid mesh/rig data falls back to the GeckoLib cuboid model. The original static
preview and default model are unchanged. Current lensing still uses its prior approximate
first-person pose; exact viewmodel lensing and GPU wisps are separate future upgrades.
This is rigid part animation, not importing Blender's arbitrary skeletal keyframes.
