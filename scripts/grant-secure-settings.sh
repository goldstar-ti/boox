#!/usr/bin/env bash
# Lets the launcher turn wireless debugging on and off (the Wireless debugging shortcut).
#
# Usage: scripts/grant-secure-settings.sh [--revoke]
#
# The shortcut writes an Android global setting, which needs WRITE_SECURE_SETTINGS. Android
# gives that to no ordinary app; adb can grant it to an app whose manifest asks for it, and
# the grant lasts until the app is removed. With it the launcher can change any secure or
# global setting on the tablet, so grant it only if you want the shortcut. --revoke takes
# it away again. Without the grant the shortcut opens Developer options.
#
# ADB and TABLET_SERIAL override the defaults, as in run-on-tablet.sh.

set -euo pipefail

ADB="${ADB:-/mnt/c/Users/$USER/AppData/Local/Android/Sdk/platform-tools/adb.exe}"
TABLET_SERIAL="${TABLET_SERIAL:-653f09af}"
APP_ID="com.tifunction.xo.muxlauncher"
ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"

fail() { echo "Error: $*" >&2; exit 1; }

# shellcheck source=find-tablet.sh
source "$ROOT/scripts/find-tablet.sh"
find_tablet

if [ "${1:-}" = "--revoke" ]; then
    "$ADB" -s "$TABLET_SERIAL" shell pm revoke "$APP_ID" android.permission.WRITE_SECURE_SETTINGS
    echo "Taken away. The Wireless debugging shortcut opens Developer options again."
else
    "$ADB" -s "$TABLET_SERIAL" shell pm grant "$APP_ID" android.permission.WRITE_SECURE_SETTINGS
    echo "Granted. The Wireless debugging shortcut now turns it on and off."
fi
