# Sourced by common.sh. find_tablet sets TABLET_SERIAL to the name adb knows the tablet by now.
#
# Over USB adb names the tablet by its serial, 653f09af. Over wireless debugging it names it
# adb-653f09af-<random>._adb-tls-connect._tcp, and after a reconnection sometimes
# "adb-653f09af-<random> (2)._adb-tls-connect._tcp", with a space. Either matches, so the scripts
# work both ways. After "adb tcpip" or "adb connect" it names it by address, such as
# 192.168.1.20:5555, which does not say whose it is, so each such device is asked for its serial.
# Columns are split on the tab adb puts after the name, since the name can hold a space.
# Needs ADB, TABLET_SERIAL and fail from common.sh.

find_tablet() {
    local listed address
    listed="$("$ADB" devices 2>/dev/null | tr -d '\r' | awk -F'\t' -v s="$TABLET_SERIAL" '
        NR > 1 && $2 == "device" && ($1 == s || index($1, "adb-" s "-") == 1) { print $1; exit }')"
    if [ -n "$listed" ]; then
        TABLET_SERIAL="$listed"
        return
    fi
    # The time limit is there because a device adb still lists can have stopped answering. adb must
    # not read the loop's input, or it swallows the addresses still to be tried.
    while IFS= read -r address; do
        if [ "$(timeout 5 "$ADB" -s "$address" shell getprop ro.serialno </dev/null 2>/dev/null | tr -d '\r')" = "$TABLET_SERIAL" ]; then
            TABLET_SERIAL="$address"
            return
        fi
    done < <("$ADB" devices 2>/dev/null | tr -d '\r' | awk -F'\t' '
        NR > 1 && $2 == "device" && $1 ~ /^[0-9.]+:[0-9]+$/ { print $1 }')
    if "$ADB" devices 2>/dev/null | tr -d '\r' | grep -q "$TABLET_SERIAL.*unauthorized"; then
        fail "the tablet is connected but has not allowed USB debugging. Tap Allow on the tablet."
    fi
    fail "tablet $TABLET_SERIAL is not connected. Cloudflare tunnel disabled? With the VPN app on, the tablet can drop off adb. Otherwise check the cable, or that wireless debugging is on."
}
