# Event Horizon Studio 2.6.1 - In-game editor

Press F8 in a world to open the six native Minecraft slider controls. Rebind under Options > Controls > Key Binds > Event Horizon if necessary. Apply & return validates and saves the preset to the existing properties file. Reset edits the draft to the original defaults; Cancel or Escape closes without saving. This screen does not pause the world or send strike packets. Use before activating ECHO, since the late cinematic compositor intentionally hides while a screen is open; it is not a live in-world timeline preview. The file watcher and shader overrides from 2.6.0 remain available. The save uses a same-directory temporary file and atomic replacement when supported.

Test F8, adjust radius, apply, activate ECHO, reopen F8, verify persisted settings, reset then cancel, and confirm the last saved settings remain. Test at different GUI scales. Java compilation is not a substitute for runtime UI testing.
