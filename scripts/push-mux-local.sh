#!/usr/bin/env bash
# Puts mux.local.yaml in the launcher's private folder on the tablet.
#
# Usage: scripts/push-mux-local.sh [file]
#   file   the filled copy, local/mux.local.yaml by default
#
# The file holds the Mux address and its access token, so it never goes in the repo
# (see scripts/mux.local.example.yaml). run-as writes it as the launcher itself, into
# a folder no other app can read. run-as works on debug builds, which is what
# run-on-tablet.sh installs. The launcher reads the file when it starts.
#
# ADB and TABLET_SERIAL override the defaults, as in run-on-tablet.sh.

set -euo pipefail

ADB="${ADB:-/mnt/c/Users/$USER/AppData/Local/Android/Sdk/platform-tools/adb.exe}"
TABLET_SERIAL="${TABLET_SERIAL:-653f09af}"
APP_ID="com.tifunction.xo.muxlauncher"
ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
FILE="${1:-$ROOT/local/mux.local.yaml}"

fail() { echo "Error: $*" >&2; exit 1; }

[ -f "$FILE" ] || fail "no file at $FILE. Copy scripts/mux.local.example.yaml there and fill it in."
grep -q '\[' "$FILE" && fail "$FILE still has a [placeholder] in it."
python3 -c "import sys, yaml; yaml.safe_load(open(sys.argv[1]))" "$FILE" || fail "$FILE is not valid YAML."
# shellcheck source=find-tablet.sh
source "$ROOT/scripts/find-tablet.sh"
find_tablet

echo "Copying the file into the launcher's private folder"
"$ADB" -s "$TABLET_SERIAL" shell "run-as $APP_ID sh -c 'mkdir -p files && cat > files/mux.local.yaml && chmod 600 files/mux.local.yaml'" < "$FILE"
"$ADB" -s "$TABLET_SERIAL" shell "run-as $APP_ID ls -l files/mux.local.yaml" | tr -d '\r'

echo "Restarting the launcher so it reads the file"
"$ADB" -s "$TABLET_SERIAL" shell am force-stop "$APP_ID"
"$ADB" -s "$TABLET_SERIAL" shell am start -n "$APP_ID/.MainActivity" | tr -d '\r' | tail -1
