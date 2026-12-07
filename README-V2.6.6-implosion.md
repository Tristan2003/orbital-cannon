# Studio 2.6.6 — white implosion shaft and instant circular excavation

At the 240-tick impact the GPU draws a solid white vertical cylinder of radius 8 blocks, extending 1024 blocks above the target. It remains bright for 14 ticks and fades over the next 14 ticks. The shader uses scene depth for occlusion and a soft narrow halo. The compatibility mesh uses cylindrical geometry. No legacy display entities or billboard effects are restored. Shader ABI 5 invalidates outdated overrides without deleting them.

BREACH excavates only the circular footprint dx²+dz²<64 (193 block columns, approximately 16 blocks in diameter). The vertical cut extends from each column's existing surface down to the dimension minimum, preserving bedrock and skipping unloaded columns. The complete cut executes in the impact server tick; there is no progressive excavation. This can still produce a brief server hitch or delayed client chunk updates, particularly on tall terrain. ECHO remains non-destructive. The existing client animation uses elapsed wall time, so server lag can affect exact visual synchronization.

Test ECHO for the beam first. Then test BREACH in a disposable world or backup. Both server and client should be updated for multiplayer. Existing Studio controls unchanged.
