# Studio 2.6.3 — Secondary orb burial

The F8 editor has a seventh slider: Secondary orb burial (0–90%). It changes all six orbiting secondary spheres, independently of the main orb. 0% sets the sphere's bottom on the strike surface, 50% puts its centre on that surface, 90% exposes only the top 10% of the diameter. It is a diameter percentage, not a volume percentage. The radius still shrinks during collapse. The orbital path and server mechanics are unchanged. The spawn shaft stops when the orb centre is below the plane. The GPU clips the sphere to the target plane and tests scene depth; fallback rim geometry is also clipped. On uneven terrain the actual world depth can hide additional portions.

The existing properties file gains secondaryBurialPercent=0 automatically on the next F8 save; older files load with default 0. Shader override ABI is now 3, so older copies are preserved but ignored. If customizing shaders, start with the new bundled pair.

Test in ECHO with radius 5 and burial 0, 50, and 90, leaving main orb unchanged. The new tests check serialization, centre height, and synthetic shader output. CI compilation does not validate in-game appearance.
