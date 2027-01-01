#!/usr/bin/env python3
"""Verify a Folvira release APK against its pinned signer and write/check update metadata."""
import argparse
import hashlib
import json
import re
import subprocess
from pathlib import Path


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--apk", type=Path, required=True)
    parser.add_argument("--expected-cert", required=True)
    parser.add_argument("--version-name", required=True)
    parser.add_argument("--version-code", type=int, required=True)
    parser.add_argument("--apksigner", required=True)
    parser.add_argument("--aapt", required=True)
    parser.add_argument("--write-metadata", action="store_true")
    parser.add_argument("--check-metadata", action="store_true")
    args = parser.parse_args()
    if args.write_metadata and args.check_metadata:
        parser.error("Choose either writing or checking metadata")
    if not re.fullmatch(r"[a-fA-F0-9]{64}", args.expected_cert):
        parser.error("Expected signer SHA-256 must contain exactly 64 hexadecimal digits")
    if not re.fullmatch(r"\d{1,9}\.\d{1,9}\.\d{1,9}(?:-(?:alpha|beta)\.\d{1,9})?", args.version_name):
        parser.error("Unsupported release version")
    if not 1 <= args.version_code <= 2_100_000_000:
        parser.error("Version code must be a positive Android version code")
    if args.apk.name != f"Folvira-{args.version_name}.apk":
        parser.error("Unexpected APK name")
    signed = subprocess.check_output([args.apksigner, "verify", "--print-certs", str(args.apk)], text=True)
    signers = {
        x.lower() for x in re.findall(r"certificate SHA-256 digest:\s*([0-9a-fA-F]{64})", signed)
    }
    if signers != {args.expected_cert.lower()}:
        raise SystemExit("APK signing certificate differs from the persistent Folvira pin")
    badging = subprocess.check_output([args.aapt, "dump", "badging", str(args.apk)], text=True)
    package = re.search(r"^package: name='([^']+)' versionCode='([^']+)' versionName='([^']+)'", badging, re.M)
    if not package or package.groups() != ("es.koalasan.folvira", str(args.version_code), args.version_name):
        raise SystemExit("APK package/version mismatch")
    sha = hashlib.sha256()
    with args.apk.open("rb") as f:
        for chunk in iter(lambda: f.read(1024 * 1024), b""):
            sha.update(chunk)
    digest = sha.hexdigest()
    metadata = dict(
        packageName="es.koalasan.folvira",
        versionName=args.version_name,
        versionCode=args.version_code,
        apkName=args.apk.name,
        sha256=digest,
    )
    manifest = args.apk.parent / "update.json"
    hashes = args.apk.parent / "SHA256SUMS.txt"
    checksum = f"{digest}  {args.apk.name}\n"
    if args.write_metadata:
        manifest.write_text(json.dumps(metadata, ensure_ascii=False, indent=2) + "\n")
        hashes.write_text(checksum)
    if args.check_metadata:
        if json.loads(manifest.read_text()) != metadata or hashes.read_text() != checksum:
            raise SystemExit("APK checksum or release manifest mismatch")
    print(f"Verified package, version, signer and APK SHA-256: {digest}")


if __name__ == "__main__":
    main()
