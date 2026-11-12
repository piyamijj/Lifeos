#!/usr/bin/env bash
# Downloads the pinned official libXray Android AAR into app/libs/libXray.aar.
# Source: https://github.com/XTLS/libXray/releases (asset libxray-android.zip, ~50 MB).
# The AAR is NOT committed (see .gitignore); CI and local builds run this script.
set -euo pipefail

VERSION="${LIBXRAY_VERSION:-v26.11.9}"
SHA256="${LIBXRAY_SHA256:-1b1aa12124a7112af983a6cea74c77f27aadc6b650acf3c5a57019619ba9fa48}"
DEST="$(cd "$(dirname "$0")/.." && pwd)/app/libs"
TMP="$(mktemp -d)"
trap 'rm -rf "$TMP"' EXIT

mkdir -p "$DEST"
curl -fsSL -o "$TMP/libxray-android.zip" \
  "https://github.com/XTLS/libXray/releases/download/${VERSION}/libxray-android.zip"
echo "${SHA256}  $TMP/libxray-android.zip" | sha256sum -c -
unzip -q -o "$TMP/libxray-android.zip" -d "$TMP"
cp "$TMP/libxray-android/libXray.aar" "$DEST/libXray.aar"
echo "libXray ${VERSION} -> $DEST/libXray.aar"
