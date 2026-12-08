# Desolate Devil Scythe — default model integration

The uploaded model was converted to the validated EHM1 resource pack `event-horizon-desolate-devil-scythe.zip`. The binary payload must be installed locally from that ZIP (the chat attachment cannot be pushed via the available GitHub connector). No claim that the remote repository already includes these assets.

From the repository root:
```powershell
python tools/install_desolate_scythe.py "$env:USERPROFILE\Downloads\event-horizon-desolate-devil-scythe.zip"
.\gradlew.bat clean build
.\gradlew.bat runClient
```

The installer verifies the exact item, mesh, PNG and provenance hashes; then writes the source resources and switches the default item definition. The original baked model remains as the special renderer's transform base and the legacy pack restores the old appearance. The mod JAR includes the new asset after local build. No resource pack needed; disable any older weapon packs that override the item. To publish the imported binaries, commit the four changed/added source files in the development branch and push. Attribution is embedded. All other weapon geometry, shared ambientCG textures, controls, abilities, recipes and combat effects remain unchanged. Renderer has passed compilation, but runtime appearance and shader compatibility remain unverified.
