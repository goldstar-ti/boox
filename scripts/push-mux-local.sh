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
# ADB and TABLET_SERIAL override the defaults in common.sh.

set -euo pipefail

# shellcheck source=common.sh
source "$(dirname "${BASH_SOURCE[0]}")/common.sh"
FILE="${1:-$ROOT/local/mux.local.yaml}"

[ -f "$FILE" ] || fail "no file at $FILE. Copy scripts/mux.local.example.yaml there and fill it in."
# A placeholder is a word in capitals in square brackets; a list of names in brackets is not one.
grep -q '\[[A-Z]' "$FILE" && fail "$FILE still has a [placeholder] in it."
python3 -c "import sys, yaml; yaml.safe_load(open(sys.argv[1]))" "$FILE" || fail "$FILE is not valid YAML."
find_tablet

echo "Copying the file into the launcher's private folder"
"$ADB" -s "$TABLET_SERIAL" shell "run-as $APP_ID sh -c 'mkdir -p files && cat > files/mux.local.yaml && chmod 600 files/mux.local.yaml'" < "$FILE"
"$ADB" -s "$TABLET_SERIAL" shell "run-as $APP_ID ls -l files/mux.local.yaml" | tr -d '\r'

echo "Restarting the launcher so it reads the file"
"$ADB" -s "$TABLET_SERIAL" shell am force-stop "$APP_ID"
"$ADB" -s "$TABLET_SERIAL" shell am start -n "$APP_ID/.MainActivity" | tr -d '\r' | tail -1
