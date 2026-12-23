# Sourced by the other scripts. Sets TABLET_SERIAL to the name adb knows the tablet by now.
#
# Over USB adb names the tablet by its serial, 653f09af. Over wireless debugging it names it
# adb-653f09af-<random>._adb-tls-connect._tcp. Either matches, so the scripts work both ways.
# Needs ADB and TABLET_SERIAL set, and a fail function.

find_tablet() {
    local listed
    listed="$("$ADB" devices 2>/dev/null | tr -d '\r' | awk -v s="$TABLET_SERIAL" '
        NR > 1 && $2 == "device" && ($1 == s || index($1, "adb-" s "-") == 1) { print $1; exit }')"
    if [ -n "$listed" ]; then
        TABLET_SERIAL="$listed"
        return
    fi
    if "$ADB" devices 2>/dev/null | tr -d '\r' | grep -q "$TABLET_SERIAL.*unauthorized"; then
        fail "the tablet is connected but has not allowed USB debugging. Tap Allow on the tablet."
    fi
    fail "tablet $TABLET_SERIAL is not connected. Cloudflare tunnel disabled? With the VPN app on, the tablet can drop off adb. Otherwise check the cable, or that wireless debugging is on."
}
