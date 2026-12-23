#!/usr/bin/env bash
# Builds the launcher, installs it on the tablet and opens it.
#
# Usage: scripts/run-on-tablet.sh [--skip-tests]
#   --skip-tests   install without running the unit tests first
#
# The unit tests run by default. They read the shipped YAML files, so a YAML change the
# app cannot read stops here, before a build that would crash goes onto the tablet.
#
# Run it from WSL, from any folder. It uses the Windows adb.exe, because a Linux adb
# and the Windows adb server stop each other. Installing does not change which app is
# the Home app.
#
# Each of these can be set before the command to override the default:
#   JAVA_HOME      a JDK 17
#   ADB            the Windows adb.exe, as a WSL path
#   TABLET_SERIAL  the tablet's serial, as "adb devices" lists it over USB. Wireless debugging works too

set -euo pipefail

JAVA_HOME="${JAVA_HOME:-$HOME/tools/jdk-17.0.21.1+2}"
ADB="${ADB:-/mnt/c/Users/$USER/AppData/Local/Android/Sdk/platform-tools/adb.exe}"
TABLET_SERIAL="${TABLET_SERIAL:-653f09af}"
APP_ID="com.tifunction.xo.muxlauncher"
export JAVA_HOME

# The repo root is the folder above this script, wherever it is run from.
ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
APK="$ROOT/app/build/outputs/apk/debug/app-debug.apk"

run_tests=true
for arg in "$@"; do
    case "$arg" in
        --skip-tests) run_tests=false ;;
        *) echo "Unknown option: $arg" >&2; echo "Usage: $0 [--skip-tests]" >&2; exit 2 ;;
    esac
done

fail() { echo "Error: $*" >&2; exit 1; }

[ -x "$JAVA_HOME/bin/java" ] || fail "no JDK at $JAVA_HOME. Set JAVA_HOME to a JDK 17."
[ -f "$ADB" ] || fail "no adb.exe at $ADB. Set ADB to the Windows adb.exe."

echo "Checking the tablet is connected"
# shellcheck source=find-tablet.sh
source "$ROOT/scripts/find-tablet.sh"
find_tablet

tasks=(:app:assembleDebug)
if $run_tests; then
    echo "Testing and building"
    tasks=(:app:testDebugUnitTest "${tasks[@]}")
else
    echo "Building (tests skipped)"
fi
(cd "$ROOT" && ./gradlew -q "${tasks[@]}") \
    || fail "the build or a unit test failed, so nothing was installed. A failing settings test usually means a YAML file has a key the Kotlin classes do not know yet."

# adb.exe is a Windows program, so it needs the APK at a Windows path.
echo "Installing"
win_temp="$(cmd.exe /c 'echo %TEMP%' 2>/dev/null | tr -d '\r')"
[ -n "$win_temp" ] || fail "could not find the Windows temp folder."
temp_apk="$(wslpath "$win_temp")/muxlauncher-debug.apk"
cp "$APK" "$temp_apk"
trap 'rm -f "$temp_apk"' EXIT
installed="$("$ADB" -s "$TABLET_SERIAL" install -r "$win_temp\\muxlauncher-debug.apk" 2>&1 | tr -d '\r' || true)"
echo "$installed" | tail -1
# A wireless connection can drop part way through, so say so plainly rather than stop on adb's own words.
echo "$installed" | grep -q '^Success' \
    || fail "the install did not finish. If the tablet has left adb devices, the connection dropped: Cloudflare tunnel disabled? Then run this again."

echo "Opening the launcher"
"$ADB" -s "$TABLET_SERIAL" shell input keyevent KEYCODE_WAKEUP
# Stop the running copy first, so the new build starts fresh. Clearing the crash log means
# any crash shown below comes from this start.
"$ADB" -s "$TABLET_SERIAL" shell am force-stop "$APP_ID"
"$ADB" -s "$TABLET_SERIAL" logcat -b crash -c
"$ADB" -s "$TABLET_SERIAL" shell am start -n "$APP_ID/.MainActivity" | tr -d '\r' | tail -1

# A crash on start happens within a second or two. If the app is gone, show why.
sleep 3
if ! "$ADB" -s "$TABLET_SERIAL" shell pidof "$APP_ID" >/dev/null 2>&1; then
    echo "Error: the launcher stopped after opening. The crash log says:" >&2
    "$ADB" -s "$TABLET_SERIAL" logcat -d -b crash | tr -d '\r' | grep -E "Exception|Error|Caused by" | head -10 >&2
    exit 1
fi

echo "Done: the launcher is running on the tablet"
