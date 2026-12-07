# Studio 2.7.1 — scaled excavation and discharge

Main Orb Radius determines the full horizontal circular excavation radius, in blocks, from 5 to 65. The server reads the Studio file on activation and snapshots the radius to a tenth of a block. Both clients and the server must update: the strike packet now carries that radius and the client uses it for the main singularity, orbital path and upward beam even during collapse. Radius edits apply on the next real strike; aiming preview remains live. The server's configuration is authoritative on multiplayer. The shader ABI is 7. Secondary settings remain visual and independent.

The cut still runs in one impact tick, down to the dimension minimum, preserves bedrock, skips unloaded columns and does not affect terrain in ECHO. The original 30-block kill and 50-block status ranges remain fixed. Larger footprints can cause serious server stalls, especially at 65 blocks; test in a disposable world at low radius first. Existing one-tick semantics are preserved rather than hiding that risk by silently batching.

Also fixes the V2.7.0 CI failure in sourcesJar by declaring its dependency on generateAnimeAudio. The V2.7.0 Java compilation and audio generation tasks had completed before that packaging failure. The new build and in-game synchronization remain to be verified.
