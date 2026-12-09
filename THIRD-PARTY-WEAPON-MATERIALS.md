# Weapon material sources

The weapon material importer selects the **base-color maps** from these existing ambientCG materials:

- Metal 037 — scratched steel: https://ambientcg.com/view?id=Metal037
- Metal 012 — brushed scratched silver steel: https://ambientcg.com/view?id=Metal012
- Leather 007 — rough worn leather: https://ambientcg.com/view?id=Leather007

All three source pages specify Creative Commons CC0. License information: https://docs.ambientcg.com/license/ . The assets are not copied from an unrelated Minecraft resource pack or scraped from search result thumbnails.

The imported maps are cropped, resized and color-graded into the existing machined_relic UV layout. Original energy/void cells are retained. Armor textures, animated energy textures, geometry and gameplay remain unchanged. Rift Key uses the updated machined atlas on its forged mantle and metal trim, while its separate controller palette is preserved.

Source archives and full-resolution maps are not distributed by this importer. After actual import, the generated weapon_materials.json records exact archive and color-map SHA-256 digests and the output atlas hash. Until that file exists, the original 128x128 atlas remains in place and source import has not happened.

Local import (Python 3 + Pillow): `python -m pip install Pillow==11.3.0`, then `python tools/import_weapon_materials.py`. Alternatively download the three 1K-JPG ZIPs from the linked pages and use `python tools/import_weapon_materials.py --archives C:\\path\\to\\archives`.

The development-branch CI imports and validates these maps before building, then publishes the verified generated atlas and provenance in a non-force commit to that branch. Existing normal Gradle builds remain offline with respect to weapon textures. No runtime internet requirement. If downloads fail or branch permissions prevent publishing, the CI log reports the failure; use local import if needed.
