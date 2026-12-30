# Sourced by the other scripts, and by the Makefile for its Gradle targets. The one place that
# holds the JDK, the adb path, the tablet's serial and the app's id.
#
# Each of these can be set before the command to override the default:
#   JAVA_HOME      a JDK 17
#   ADB            the Windows adb.exe, as a WSL path
#   TABLET_SERIAL  the tablet's serial, as "adb devices" lists it over USB. Wireless debugging works too

export JAVA_HOME="${JAVA_HOME:-$HOME/tools/jdk-17.0.21.1+2}"
ADB="${ADB:-/mnt/c/Users/$USER/AppData/Local/Android/Sdk/platform-tools/adb.exe}"
TABLET_SERIAL="${TABLET_SERIAL:-653f09af}"
APP_ID="com.tifunction.xo.muxlauncher"
# The repo root is the folder above this file, wherever it is sourced from.
ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"

fail() { echo "Error: $*" >&2; exit 1; }

# shellcheck source=find-tablet.sh
source "$ROOT/scripts/find-tablet.sh"

# The launcher's last crash in the tablet's crash log, or nothing. The log holds every app's
# crashes, Kotlin ones and native ones, so each is read as a block and only ours are kept.
last_crash() {
    "$ADB" -s "$TABLET_SERIAL" logcat -d -b crash | tr -d '\r' | awk -v app="$APP_ID" '
        /FATAL EXCEPTION|\*\*\* \*\*\* \*\*\*/ { if (ours) last = block; block = ""; ours = 0 }
        { block = block $0 "\n" }
        index($0, "Process: " app ",") || index($0, ">>> " app " <<<") { ours = 1 }
        END { if (ours) last = block; printf "%s", last }'
}
