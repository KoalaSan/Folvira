#!/usr/bin/env bash
# Production upgrade smoke test. Run ONLY on a new disposable Android emulator.
set -euo pipefail
candidate=${1:?candidate artifact directory}
serial=${2:-emulator-5554}
out=${3:-reports/upgrade}
mkdir -p "$out"
candidate="$(realpath "$candidate")"
out="$(realpath "$out")"
pkg=es.koalasan.folvira
old="$out/Folvira-0.1.1.apk"
new="$candidate/Folvira-0.1.2.apk"
old_sha=7c54dce6c13a59cfa9d6c35ba5f6d4da1909cf07b039eca8d5e472ad29717743
build_tools="${ANDROID_HOME:?}/build-tools/36.0.0"
adb_cmd=(adb -s "$serial")
shell() { "${adb_cmd[@]}" shell "$@"; }
wait_ready() {
    for _ in {1..40}; do
        if [[ "$(shell getprop sys.boot_completed 2>/dev/null | tr -d '\r' || true)" == 1 ]] &&
            shell pm list packages --user 0 >/dev/null 2>&1; then return 0; fi
        sleep 2
    done
    echo "Emulator package manager never stabilized" >&2; return 1
}

[[ "$serial" =~ ^emulator-[0-9]+$ ]]
[[ "$(shell getprop ro.kernel.qemu | tr -d '\r')" == 1 ]]
[[ "$("${adb_cmd[@]}" emu avd name | tr -d '\r' | sed -n '1p')" == folvira-upgrade-ci ]]
wait_ready
if shell pm path "$pkg" | grep -q '^package:'; then
    echo "Refusing to touch an existing installation, use a fresh emulator" >&2
    exit 1
fi

curl --proto '=https' --proto-redir '=https' --fail --location --retry 3 \
    'https://github.com/KoalaSan/Folvira/releases/download/v0.1.1/Folvira-0.1.1.apk' -o "$old"
printf '%s  %s\n' "$old_sha" "$old" | sha256sum --check
(cd "$candidate" && sha256sum --check SHA256SUMS.txt)
python3 - "$candidate" <<'PY'
import hashlib, json, pathlib, sys, zipfile
root = pathlib.Path(sys.argv[1])
apk = root / "Folvira-0.1.2.apk"
manifest = json.loads((root / "update.json").read_text())
assert manifest == {"packageName":"es.koalasan.folvira","versionCode":3,"versionName":"0.1.2","apkName":apk.name,"sha256":hashlib.sha256(apk.read_bytes()).hexdigest()}
with zipfile.ZipFile(apk) as archive:
    assert archive.testzip() is None
    names = archive.namelist()
    assert not any(path.endswith((".jks", ".keystore", "/password.txt")) for path in names)
print("Candidate update manifest, artifact hashes and APK ZIP integrity verified")
PY

certs() { "$build_tools/apksigner" verify --print-certs "$1" | sed -n 's/^Signer #[0-9]* certificate SHA-256 digest: //p' | sort; }
old_cert="$(certs "$old")"
new_cert="$(certs "$new")"
[[ -n "$old_cert" && "$old_cert" == "$new_cert" ]]
printf 'Matching signing certificate(s):\n%s\n' "$new_cert" > "$out/signing.txt"
"$build_tools/aapt2" dump badging "$old" > "$out/old-package.txt"
"$build_tools/aapt2" dump badging "$new" > "$out/new-package.txt"
grep -F "package: name='$pkg' versionCode='2' versionName='0.1.1'" "$out/old-package.txt"
grep -F "package: name='$pkg' versionCode='3' versionName='0.1.2'" "$out/new-package.txt"

# Root only on the disposable Google APIs emulator, to create a synthetic private marker.
# No user files or history are ever read. It proves the app sandbox survived the upgrade.
# The runner may still perform its own post-boot adb work; retry the root transport.
for _ in {1..20}; do
    if [[ "$(shell id -u 2>/dev/null | tr -d '\r' || true)" == 0 ]]; then break; fi
    "${adb_cmd[@]}" root || true
    timeout 15 "${adb_cmd[@]}" wait-for-device || true
    sleep 2
done
[[ "$(shell id -u | tr -d '\r')" == 0 ]]
wait_ready
"${adb_cmd[@]}" install --user 0 "$old"
# Resolve the real launcher component from the APK, not a package-only shell intent.
activity="$(sed -n "s/^launchable-activity: name='\([^']*\)'.*$/\1/p" "$out/old-package.txt" | sed -n '1p')"
new_activity="$(sed -n "s/^launchable-activity: name='\([^']*\)'.*$/\1/p" "$out/new-package.txt" | sed -n '1p')"
[[ -n "$activity" && "$new_activity" == "$activity" ]]
launch() {
    local evidence="$1"
    for _ in {1..20}; do
        if shell am start -W --user 0 -n "$pkg/$activity" -a android.intent.action.MAIN -c android.intent.category.LAUNCHER > "$evidence" 2>&1 && grep -F 'Status: ok' "$evidence"; then
            cat "$evidence"; return 0
        fi
        sleep 2
    done
    cat "$evidence"; shell dumpsys package "$pkg" > "$out/launch-failure-package.txt"; return 1
}
wait_ready
launch "$out/old-start.txt"
shell am force-stop "$pkg"
shell dumpsys package "$pkg" > "$out/old-installed.txt"
uid="$(sed -En 's/^[[:space:]]*(userId|appId)=([0-9]+).*$/\2/p' "$out/old-installed.txt" | sed -n '1p')"
[[ "$uid" =~ ^[0-9]+$ ]]
first="$(sed -n 's/^[[:space:]]*firstInstallTime=//p' "$out/old-installed.txt" | sed -n '1p' | tr -d '\r')"
[[ -n "$first" ]]
marker="/data/user/0/$pkg/files/qa_upgrade_marker"
shell "mkdir -p /data/user/0/$pkg/files && chown $uid:$uid /data/user/0/$pkg/files && printf folvira-synthetic-upgrade-marker > $marker && chown $uid:$uid $marker && chmod 600 $marker && restorecon $marker"
marker_before="$(shell "sha256sum $marker" | tr -d '\r')"
[[ -n "$marker_before" ]]

# Real signed update: no uninstall, no clear, no downgrade or test signature.
"${adb_cmd[@]}" install -r --user 0 "$new" | tee "$out/upgrade-install.txt"
grep -F 'Success' "$out/upgrade-install.txt"
shell dumpsys package "$pkg" > "$out/new-installed.txt"
grep -F 'versionCode=3' "$out/new-installed.txt"
uid_after="$(sed -En 's/^[[:space:]]*(userId|appId)=([0-9]+).*$/\2/p' "$out/new-installed.txt" | sed -n '1p')"
first_after="$(sed -n 's/^[[:space:]]*firstInstallTime=//p' "$out/new-installed.txt" | sed -n '1p' | tr -d '\r')"
[[ "$uid_after" == "$uid" && "$first_after" == "$first" ]]
[[ "$(shell "sha256sum $marker" | tr -d '\r')" == "$marker_before" ]]
wait_ready
launch "$out/new-start.txt"
sleep 2
shell "pidof $pkg" | grep -E '[0-9]+'
printf 'PASS: signed 0.1.1 -> 0.1.2 installation -r, matching certificate, package and version; UID, first installation time and synthetic private marker preserved.\n' | tee "$out/result.txt"
