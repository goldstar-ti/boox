#!/usr/bin/env bash
# Shows the launcher's last crash on the tablet.
#
# Usage: scripts/show-crash.sh
#
# run-on-tablet.sh clears the crash log each time it opens the launcher, so this is a crash
# since the last install. The tablet also clears the log when it restarts.
#
# ADB and TABLET_SERIAL override the defaults in common.sh.

set -euo pipefail

# shellcheck source=common.sh
source "$(dirname "${BASH_SOURCE[0]}")/common.sh"
find_tablet

crash="$(last_crash)"
if [ -n "$crash" ]; then
    echo "$crash"
else
    echo "No launcher crash in the tablet's log since the last install or restart."
fi
