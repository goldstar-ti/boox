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
# ADB and TABLET_SERIAL override the defaults in common.sh.

set -euo pipefail

# shellcheck source=common.sh
source "$(dirname "${BASH_SOURCE[0]}")/common.sh"
find_tablet

if [ "${1:-}" = "--revoke" ]; then
    "$ADB" -s "$TABLET_SERIAL" shell pm revoke "$APP_ID" android.permission.WRITE_SECURE_SETTINGS
    echo "Taken away. The Wireless debugging shortcut opens Developer options again."
else
    "$ADB" -s "$TABLET_SERIAL" shell pm grant "$APP_ID" android.permission.WRITE_SECURE_SETTINGS
    echo "Granted. The Wireless debugging shortcut now turns it on and off."
fi
