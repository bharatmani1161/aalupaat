"""Package reviewed source and device tools. Pass a new output directory."""
import argparse
import hashlib
from pathlib import Path
import shutil
import zipfile

ROOT = Path(__file__).resolve().parents[1]
IGNORE = {".git", ".gradle", ".kotlin", ".tools", ".idea", "__pycache__", "build"}


def make_zip(target, files):
    with zipfile.ZipFile(target, "x", zipfile.ZIP_DEFLATED) as archive:
        for p in sorted(files):
            archive.write(p, p.relative_to(ROOT))
    with zipfile.ZipFile(target) as archive:
        bad = archive.testzip()
        if bad:
            raise ValueError(f"Bad ZIP member {bad}")


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("output", type=Path)
    parser.add_argument("--apk", type=Path, help="debug APK already verified using apksigner")
    args = parser.parse_args()
    output = args.output.resolve()
    if output.is_relative_to(ROOT):
        parser.error("Select an output directory outside the source tree")
    output.mkdir(parents=True, exist_ok=False)
    files = [p for p in ROOT.rglob("*") if p.is_file() and not p.is_symlink()
             and not IGNORE.intersection(p.relative_to(ROOT).parts)
             and p.name not in {"local.properties", ".env"} and p.suffix.lower()
             not in {".jks", ".apk", ".keystore", ".log", ".pyc", ".jar", ".zip"}]
    make_zip(output / "AALUPAAT_Final_Source.zip", files)
    toolkit = [p for p in ROOT.glob("*.bat") if not p.name.startswith("01-")]
    make_zip(output / "AALUPAAT_Windows_Toolkit.zip",
             toolkit + [ROOT / "scripts/device.ps1", ROOT / "TOOLKIT.md"])
    for name in ("TEST_REPORT.md", "SECURITY_REPORT.md", "ARCHITECTURE.md", "BUILD_GUIDE.md",
                 "PHYSICAL_DEVICE_TEST_PLAN.md", "KNOWN_ISSUES.md", "NEXT_SESSION.md"):
        shutil.copyfile(ROOT / name, output / name)
    if args.apk:
        shutil.copyfile(args.apk, output / "AALUPAAT_Debug.apk")
    sums = [f"{hashlib.sha256(p.read_bytes()).hexdigest()}  {p.name}" for p in sorted(output.iterdir())]
    (output / "SHA256SUMS.txt").write_text("\n".join(sums) + "\n")


if __name__ == "__main__":
    main()
