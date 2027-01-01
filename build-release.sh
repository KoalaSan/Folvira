#!/usr/bin/env bash
# Builds a signed Folvira APK from a persistent, explicitly provisioned key.
# Does not publish or create credentials.
set -euo pipefail

cd "$(dirname "${BASH_SOURCE[0]}")"
for var in ANDROID_KEYSTORE_FILE ANDROID_KEYSTORE_PASSWORD ANDROID_KEY_ALIAS ANDROID_KEY_PASSWORD FOLVIRA_SIGNER_SHA256; do
    [[ -n "${!var:-}" ]] || { echo "Missing required signing configuration: $var" >&2; exit 1; }
done
[[ -f "$ANDROID_KEYSTORE_FILE" ]] || { echo "Configured keystore unavailable" >&2; exit 1; }
[[ "$FOLVIRA_SIGNER_SHA256" =~ ^[0-9a-fA-F]{64}$ ]] || { echo "Invalid expected SHA-256 certificate fingerprint" >&2; exit 1; }
SDK="${ANDROID_HOME:-${ANDROID_SDK_ROOT:-}}"
[[ -n "$SDK" ]] || { echo "Set ANDROID_HOME or ANDROID_SDK_ROOT" >&2; exit 1; }
APKSIGNER="$SDK/build-tools/37.0.0/apksigner"
AAPT="$SDK/build-tools/37.0.0/aapt2"
test -x "$APKSIGNER" && test -x "$AAPT"
keytool -list -keystore "$ANDROID_KEYSTORE_FILE" -storepass:env ANDROID_KEYSTORE_PASSWORD -alias "$ANDROID_KEY_ALIAS" >/dev/null

# Real project tests, not only the app module (which currently has no unit-test sources).
bash gradlew --no-daemon -PfolviraUnsignedProductionValidation=false :core:testDebugUnitTest :ui:testDebugUnitTest :app:assembleRelease

apk=app/build/outputs/apk/release/app-release.apk
test -f "$apk"
version="$(sed -n 's/^version=//p' version.properties)"
code="$(sed -n 's/^build=//p' version.properties)"
[[ "$version" =~ ^[0-9]+\.[0-9]+\.[0-9]+(-(alpha|beta)\.[0-9]+)?$ ]]
[[ "$code" =~ ^[1-9][0-9]*$ ]]

mkdir -p dist
asset="Folvira-$version.apk"
cp "$apk" "dist/$asset"
python3 scripts/verify-release.py --apk "dist/$asset" --expected-cert "$FOLVIRA_SIGNER_SHA256" --version-name "$version" --version-code "$code" --apksigner "$APKSIGNER" --aapt "$AAPT" --write-metadata
echo "Verified signed artifact: dist/$asset. Publication requires an explicit action."
