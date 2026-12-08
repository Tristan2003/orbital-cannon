# EVENT HORIZON 3.0.0-alpha.1 — Eden Apple
Development release. Orbital Remote and four Rift armour pieces retained. Eight secondary weapon IDs are no longer registered; recipes archived outside runtime resources. Old assets retained for regression tests. **Back up worlds: old standalone weapons in inventories/containers may disappear when Minecraft encounters unregistered IDs. No automatic conversion yet.** Main unchanged.

Requires GeckoLib Fabric 26.3 5.5.7 (com.geckolib:geckolib-fabric-26.3:5.5.7). Gradle resolves it in runClient; install matching mod separately on normal client/server. CI compilation and runtime compatibility pending.

Obtain /give @s orbitalcannon:eden_apple or craft NEN/SAS/NON (N netherite ingot, E eye of ender, S nether star, A amethyst shard, O crying obsidian). Hold main hand, tap R, click radial button, Esc cancels. Persistent server-validated per-stack mode. Seraph LMB, Judgement LMB, Revenant LMB, Horizon hold/release RMB, Aegis hold Shift, Halo RMB, Cherub RMB, Choir RMB. Reuses existing damage, effects, sounds and workload bounds; no item cooldown. Disable old arsenal resource packs and restore locally altered scythe item definition via tools/switch_scythe_renderer.py original before building.

GeckoLib animated approximate black sphere, purple/cyan rings and tilted orbit, idle hover, triggered switch, attack, charge. Held real scene-color lensing, equip/unequip/defense animations, mode accents and hold-release wheel are not included in this alpha. Existing world attack GPU effects remain. Runtime appearance unverified.
