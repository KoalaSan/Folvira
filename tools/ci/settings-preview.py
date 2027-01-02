"""Downscaled previews of dedicated synthetic emulator captures; full PNGs stay in the artifact."""
from pathlib import Path
import base64
import io
try:
    from PIL import Image
except ImportError:
    print("Pillow unavailable: use the uploaded full PNG artifact.")
    raise SystemExit(0)

folder = Path("reports/settings-ui/suite-settings")
for path in sorted(folder.glob("[0-9][0-9]-*.png")):
    with Image.open(path) as src:
        src.thumbnail((480, 1000))
        out = io.BytesIO()
        src.convert("RGB").save(out, "JPEG", quality=78)
    print("FOLVIRA_PREVIEW " + path.stem + " " + base64.b64encode(out.getvalue()).decode("ascii"))
