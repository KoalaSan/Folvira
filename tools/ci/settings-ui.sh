#!/usr/bin/env bash
set -euo pipefail
font=${1:?font scaling}
[[ "$font" == 1.0 || "$font" == 1.3 ]]
pkg=es.koalasan.folvira.debug
adb_cmd=(adb -s emulator-5554)
[[ "$("${adb_cmd[@]}" shell getprop ro.kernel.qemu | tr -d '\r')" == 1 ]]
[[ "$("${adb_cmd[@]}" emu avd name | tr -d '\r' | sed -n '1p')" == folvira-settings-ci ]]
mkdir -p reports/settings-ui
trap '"${adb_cmd[@]}" pull "/sdcard/Android/data/$pkg/files/suite-settings" reports/settings-ui/ || true; "${adb_cmd[@]}" exec-out screencap -p > reports/settings-ui/final.png || true; "${adb_cmd[@]}" shell uiautomator dump /sdcard/folvira-qa-window.xml >/dev/null 2>&1 || true; "${adb_cmd[@]}" pull /sdcard/folvira-qa-window.xml reports/settings-ui/final-window.xml || true; "${adb_cmd[@]}" logcat -d -s AndroidRuntime > reports/settings-ui/runtime-errors.txt || true' EXIT
apk="$(find app/build/outputs/apk/debug -name '*.apk' -print -quit)"
testapk="$(find app/build/outputs/apk/androidTest/debug -name '*.apk' -print -quit)"
test -n "$apk" && test -n "$testapk"
"${adb_cmd[@]}" install "$apk"
"${adb_cmd[@]}" install "$testapk"
# For this disposable emulator only: satisfy the inherited onboarding requirements without touching any user's device.
"${adb_cmd[@]}" shell appops set "$pkg" MANAGE_EXTERNAL_STORAGE allow
"${adb_cmd[@]}" shell pm grant "$pkg" android.permission.POST_NOTIFICATIONS
"${adb_cmd[@]}" shell settings put system font_scale "$font"
sleep 2
"${adb_cmd[@]}" shell am instrument -w -r -e class com.aiyu.findex.FolviraSettingsFlowTest "$pkg.test/androidx.test.runner.AndroidJUnitRunner" | tee reports/settings-ui/instrumentation.txt
grep -F 'OK (1 test)' reports/settings-ui/instrumentation.txt
"${adb_cmd[@]}" shell am instrument -w -r -e class com.aiyu.findex.FolviraCrashFlowTest "$pkg.test/androidx.test.runner.AndroidJUnitRunner" | tee reports/settings-ui/crash-instrumentation.txt
grep -F 'OK (1 test)' reports/settings-ui/crash-instrumentation.txt
"${adb_cmd[@]}" shell am instrument -w -r -e class com.aiyu.findex.FolviraUpdateSheetFixtureTest "$pkg.test/androidx.test.runner.AndroidJUnitRunner" | tee reports/settings-ui/update-sheet-instrumentation.txt
grep -F 'OK (1 test)' reports/settings-ui/update-sheet-instrumentation.txt
