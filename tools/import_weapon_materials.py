"""Import actual ambientCG CC0 base-color maps into the existing weapon UV atlas.

No network access during normal Gradle builds or Minecraft runtime. Run this
explicitly, or supply already downloaded 1K-JPG ZIPs via --archives.
"""
from pathlib import Path
import argparse
import hashlib
import io
import json
import tempfile
import urllib.request
import zipfile

from PIL import Image, ImageOps

ROOT = Path(__file__).resolve().parents[1]
ASSETS = ROOT / "src/main/resources/assets/orbitalcannon"
ATLAS = ASSETS / "textures/block/machined_relic.png"
MANIFEST = ASSETS / "weapon_materials.json"
IDS = ("Metal037", "Metal012", "Leather007")
SIZE = 256
MAX_ZIP = 32 * 1024 * 1024

def sha(data):
    return hashlib.sha256(data).hexdigest()

def filename(asset):
    return asset + "_1K-JPG.zip"

def read_archive(asset, folder):
    if folder:
        path = folder / filename(asset)
        if path.stat().st_size > MAX_ZIP:
            raise ValueError(f"Archive too large: {path}")
        return path.read_bytes()
    url = "https://ambientcg.com/get?file=" + filename(asset)
    req = urllib.request.Request(url, headers={"User-Agent": "EventHorizonMaterialImporter/1.0"})
    with urllib.request.urlopen(req, timeout=45) as response:
        data = response.read(MAX_ZIP + 1)
    if len(data) > MAX_ZIP:
        raise ValueError(f"Archive too large: {asset}")
    return data

def read_color(asset, data):
    with zipfile.ZipFile(io.BytesIO(data)) as archive:
        entries = [f for f in archive.infolist()
                   if Path(f.filename).name.lower().endswith("_color.jpg")]
        if len(entries) != 1 or entries[0].file_size > 12 * 1024 * 1024:
            raise ValueError(f"Expected one ambientCG Color JPG in {asset}")
        raw = archive.read(entries[0])
    with Image.open(io.BytesIO(raw)) as im:
        if im.size != (1024, 1024):
            raise ValueError(f"Unexpected color map size: {asset}: {im.size}")
        return im.convert("RGB"), sha(raw), entries[0].filename

def material(source, low, high, crop):
    # Color-grade a real source crop, preserving its scratch/grain structure.
    # Fit to the existing 4x8 UV cell, no generated replacement grain.
    sample = ImageOps.fit(source.crop(crop), (64, 128), Image.Resampling.LANCZOS)
    gray = ImageOps.autocontrast(ImageOps.grayscale(sample), cutoff=2)
    return ImageOps.colorize(gray, low, high).convert("RGBA")

def compose(old, maps):
    if old.size not in ((128, 128), (256, 256)):
        raise ValueError(f"Unexpected legacy atlas: {old.size}")
    result = old.convert("RGBA").resize((SIZE, SIZE), Image.Resampling.NEAREST)
    # Slots 0/1/2: forged black metal, gunmetal and silver; slot 6: grip.
    # Preserve cyan, violet, void crystal and other existing authored cells.
    specifications = [
        (0, "Metal037", (18, 23, 31), (67, 77, 88), (64, 32, 576, 992)),
        (1, "Metal037", (38, 46, 56), (118, 133, 146), (480, 32, 992, 992)),
        (2, "Metal012", (91, 106, 122), (231, 239, 245), (256, 0, 768, 1024)),
        (6, "Leather007", (17, 15, 19), (76, 67, 62), (256, 0, 768, 1024)),
    ]
    for slot, asset, lo, hi, crop in specifications:
        result.paste(material(maps[asset], lo, hi, crop), ((slot % 4) * 64, (slot // 4) * 128))
    return result

def self_test():
    old = Image.new("RGBA", (128,128), (16,22,32,255))
    gradient = Image.linear_gradient("L").resize((1024,1024)).convert("RGB")
    result = compose(old, dict.fromkeys(IDS, gradient))
    assert result.size == (256,256) and result.mode == "RGBA"
    for slot in (0,1,2,6):
        x,y=(slot%4)*64,(slot//4)*128
        assert len(set(result.crop((x,y,x+64,y+128)).getdata())) > 8
    for slot in (3,4,5,7):
        x,y=(slot%4)*64,(slot//4)*128
        assert result.getpixel((x+32,y+64)) == (16,22,32,255)
    print("PASS atlas slot mapping, source detail and preserved energy cells")

def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--archives", type=Path, help="Folder containing the three original 1K-JPG archives")
    parser.add_argument("--self-test", action="store_true")
    args = parser.parse_args()
    if args.self_test:
        self_test()
        return
    if MANIFEST.exists():
        record = json.loads(MANIFEST.read_text(encoding="utf-8"))
        if record.get("atlas_sha256") == sha(ATLAS.read_bytes()):
            print("Verified existing ambientCG weapon atlas; nothing to download.")
            return
        raise ValueError("Existing material manifest does not match atlas; restore matching files before importing.")
    maps, records = {}, []
    for asset in IDS:
        data = read_archive(asset, args.archives)
        color, digest, entry = read_color(asset, data)
        maps[asset] = color
        records.append({"asset": asset, "author": "ambientCG", "license": "CC0-1.0",
                        "source": "https://ambientcg.com/view?id="+asset,
                        "download": "https://ambientcg.com/get?file="+filename(asset),
                        "archive_sha256": sha(data), "color_map": entry,
                        "color_sha256": digest})
        print("Imported", asset, entry)
    with Image.open(ATLAS) as old:
        result = compose(old, maps)
    out = io.BytesIO()
    result.save(out, format="PNG", optimize=True)
    data = out.getvalue()
    record = {"resolution": [SIZE, SIZE], "atlas_sha256": sha(data),
              "materials": records, "modifications": "Cropped, resized, grayscale color-graded; original energy cells preserved."}
    # No files are changed until all three sources are validated and composed.
    with tempfile.TemporaryDirectory(dir=ASSETS) as temp:
        temp = Path(temp)
        (temp/"atlas.png").write_bytes(data)
        (temp/"manifest.json").write_text(json.dumps(record, indent=2)+"\n", encoding="utf-8")
        (temp/"atlas.png").replace(ATLAS)
        (temp/"manifest.json").replace(MANIFEST)
    print("Imported 256x256 weapon atlas:", record["atlas_sha256"])

if __name__ == "__main__":
    main()
