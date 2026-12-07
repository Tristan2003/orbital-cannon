# Studio 2.7.2 — optional bedrock destruction

F8 now has a Destroy bedrock ON/OFF button. OFF (default) preserves bedrock; ON removes it within the same circular excavation footprint, all the way to the dimension's minimum build height. It does not change the shaft's radius or depth, and ECHO never removes blocks. The selection is saved as destroyBedrock=false/true in event-horizon-studio.properties and snapshotted by the server at the start of each strike. Dedicated multiplayer servers use their own config. Missing or malformed values protect bedrock. Reset returns the setting to OFF and Cancel discards unsaved changes.

When enabled in BREACH, holes in the world floor may expose the void. Use a disposable test world or backup. No packet format, shader, damage or audio changes. The previous 2.7.1 build completed successfully; new compilation and runtime tests are separate.
