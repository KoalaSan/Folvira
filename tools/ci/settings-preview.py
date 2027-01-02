"""Small, genuine previews of the synthetic UI evidence; full PNGs stay in the artifact."""
from pathlib import Path
import base64
import shutil
import subprocess

folder = Path("reports/settings-ui/suite-settings")
ffmpeg = shutil.which("ffmpeg")
if not ffmpeg:
    print("ffmpeg unavailable: use the uploaded full PNG artifact.")
    raise SystemExit(0)

for path in sorted(folder.glob("[0-9][0-9]-*.png")):
    processed = subprocess.run([ffmpeg, "-v", "error", "-i", str(path),
        "-vf", "scale=480:-2", "-frames:v", "1", "-f", "image2pipe", "-vcodec", "mjpeg", "-q:v", "4", "pipe:1"],
        check=False, capture_output=True)
    if processed.returncode == 0 and processed.stdout:
        print("FOLVIRA_PREVIEW " + path.stem + " " + base64.b64encode(processed.stdout).decode("ascii"))
