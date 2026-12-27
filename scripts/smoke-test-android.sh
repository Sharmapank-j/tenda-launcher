#!/usr/bin/env bash
# Android runtime smoke test for a disposable emulator only.
set -euo pipefail
pkg=org.tenda.launcher
apk="${1:?Pass the path to the debug APK}"
[[ -f "$apk" ]] || { echo "APK missing: $apk" >&2; exit 1; }
adb wait-for-device
[[ "$(adb shell getprop ro.kernel.qemu | tr -d '\r')" == "1" ]] || { echo "Refusing to alter HOME role on a physical device." >&2; exit 1; }
work="$(mktemp -d)"
trap 'rm -rf "$work"' EXIT
adb shell getprop ro.build.version.sdk
adb shell getprop ro.product.cpu.abi
adb install -r "$apk"
adb shell cmd role add-role-holder --user 0 android.app.role.HOME "$pkg"
resolved="$(adb shell cmd package resolve-activity --brief --user 0 -a android.intent.action.MAIN -c android.intent.category.HOME)"
printf '%s\n' "$resolved"
[[ "$resolved" == *"$pkg/"* ]]
adb shell input keyevent KEYCODE_WAKEUP
adb shell wm dismiss-keyguard
adb shell am start -W -a android.intent.action.MAIN -c android.intent.category.HOME

dump_ui() {
    for _ in {1..6}; do
        adb shell uiautomator dump /sdcard/tenda-smoke.xml >/dev/null 2>&1 &&
          adb pull /sdcard/tenda-smoke.xml "$work/ui.xml" >/dev/null 2>&1 && return 0
        sleep 1
    done
    echo "Unable to get UI hierarchy" >&2
    return 1
}
# Find text or content description. Restrict search results to the app grid,
# so the Settings toolbar button cannot accidentally satisfy a search check.
point() {
    python3 - "$work/ui.xml" "$1" "$2" <<'PY'
import re, sys, xml.etree.ElementTree as ET
root = ET.parse(sys.argv[1]).getroot()
label, scope = sys.argv[2:]
nodes = root.iter('node') if scope == 'any' else (
    n for grid in root.iter('node') if grid.get('class') == 'android.widget.GridView'
    for n in grid.iter('node')
)
for n in nodes:
    if label not in (n.get('text'), n.get('content-desc')):
        continue
    if n.get('package') != 'org.tenda.launcher':
        continue
    match = re.fullmatch(r'\[(\d+),(\d+)\]\[(\d+),(\d+)\]', n.get('bounds', ''))
    if match:
        x1,y1,x2,y2 = map(int, match.groups())
        if x2 > x1 and y2 > y1:
            print((x1+x2)//2, (y1+y2)//2)
            sys.exit(0)
sys.exit(1)
PY
}
wait_point() {
    local label="$1" scope="$2" coords
    for _ in {1..8}; do
        if dump_ui && coords="$(point "$label" "$scope")"; then
            printf '%s\n' "$coords"
            return 0
        fi
        sleep 1
    done
    echo "Missing UI element: $label ($scope)" >&2
    return 1
}
tap_label() {
    local coords
    coords="$(wait_point "$1" "$2")"
    read -r x y <<< "$coords"
    adb shell input tap "$x" "$y"
}

wait_point "All apps" any >/dev/null
echo "PASS: APK installed and default HOME workspace rendered"
tap_label "All apps" any
wait_point "Library" any >/dev/null
tap_label "Search applications" any
adb shell input text Settings
coords="$(wait_point "Settings" grid)"
echo "PASS: App drawer and local search returned Settings"
read -r x y <<< "$coords"
adb shell input swipe "$x" "$y" "$x" "$y" 850
tap_label "Pin to Home" any
adb shell input keyevent KEYCODE_HOME
wait_point "All apps" any >/dev/null
wait_point "Settings" grid >/dev/null
echo "PASS: Search result pinned to workspace"
adb shell am force-stop "$pkg"
adb shell am start -W -n "$pkg/.HomeActivity"
wait_point "Settings" grid >/dev/null
echo "PASS: Pin persisted across process restart"
tap_label "Settings" grid
for _ in {1..12}; do
    foreground="$(adb shell dumpsys activity activities | grep -E 'topResumedActivity|mResumedActivity' || true)"
    if [[ "$foreground" == *"com.android.settings/"* ]]; then
        echo "PASS: Launcher opened system Settings"
        break
    fi
    sleep 1
done
[[ "$foreground" == *"com.android.settings/"* ]]
adb shell input keyevent KEYCODE_HOME
wait_point "All apps" any >/dev/null
echo "PASS: HOME navigation returned to Tenda"
crashes="$(adb logcat -b crash -d)"
if [[ "$crashes" == *"Process: $pkg,"* ]]; then
    printf '%s\n' "$crashes" >&2
    exit 1
fi
echo "PASS: No Tenda fatal crash during smoke test"
