# Prompt for Claude Code: build the chosen header

Written on 15 Dec 2026 for the owner to paste into Claude Code on their own machine, on top of the `step-4-cell-grid` work. Everything below the line is the prompt.

---

Update the header on Home to the design the owner chose on 15 Dec 2026. I am learning Kotlin, so say why when you pick a pattern, and keep the code plain.

## Read first

1. `design/launcher/README.md`, the section "Header, as chosen". It has the rows, the anatomy of an item, and the source of each item.
2. `design/launcher/project/C3-header-portrait-dzl0.dc.html` and `C3-header-landscape-5gzl.dc.html`. Header 7, the last one on each board, is the design. Read them, do not edit them.
3. `design/launcher/yaml/config.yaml` under `launcher.header`, and `design/launcher/yaml/text.yaml` under `header`.
4. The code this replaces: `ui/home/Header.kt`, `ui/home/HomeLayout.kt`, `ui/home/HomeScreen.kt`, `ui/status/StatusState.kt` and `settings/ConfigSettings.kt`.

## Before any Kotlin

The design work is on the branch `cow/sharp-einstein-ibd0ud`, or on `main` if that pull request has merged. Merge it into the branch that holds the step 4 code. Where both sides changed `CLAUDE.md` or the design README, keep the facts from both. Keep `grid.cell_px: 31`.

`config.yaml` now has a `launcher.header` section. The parser runs in strict mode, so `shippedFilesParse` fails until a matching class exists. Do step 1 first and get the tests green before going on.

## Steps

1. Settings. Add a `HeaderConfig` class to `ConfigSettings.kt` that mirrors `launcher.header` key for key, and add it to `LauncherConfig`. `widths` is a `Map<String, Int>`. Add a test that the two item lists only hold known keys and that every listed key has a width.

2. Rows. Change `HomeLayout` so both orientations use the same rows, counted from `firstRow`: the header band on rows `firstRow` to `firstRow + 2`, the header rule on `firstRow + 3`, the search field on `firstRow + 4` and `firstRow + 5`, then one clear row. The band runs from column 2 to the column before the gutter in front of the rail (56 in portrait, 76 in landscape). The search field starts at column 2 and is 20 cells wide in portrait and 28 in landscape.

3. Packing. Write a small pure function, with no Compose in it, that takes the item keys, the widths and the band's last column, and returns the first column of each item so that the last item ends on the band's last column. Give it unit tests, including a list that is too wide for the band: in that case drop items from the front of the list until the rest fits with at least one clear cell after the date. A pure function is used here because it can be tested without a device.

4. The band. Replace `IdentityBlock` and `ClockBlock` with:
   - the logo at column 2, as now;
   - the date at column 6, 8 cells wide, when `header.date` is true;
   - one composable per item, each placed with `Modifier.cell` at the column the packing function gave, 3 rows tall.

5. An item. Two lines in the `title` role at 13 dp, line one at weight 700. The clock is one line in the `clock` role. With `header.align: "top"` the top of the capitals on line one, and of the clock's digits, sits on the top edge of the band. On the boards that takes an offset of minus 3 dp for a two-line item and minus 5.5 dp for the clock. Start from those numbers and check them with the grid overlay (`grid.show_overlay`). Text starts 8 dp to the right of the item's left edge. Keep `"bottom"` working as the header is built now.

6. The divider. `header.divider` is drawn as text in front of every packed item except the first (unless `divider_before_first` is true): size, weight and colour from the settings, centred on the item's left edge and on the 25 dp of text height. An empty string draws nothing.

7. Values. Add to `StatusState.kt`, in the style of `rememberBatteryPercent`:
   - Battery charge. `BatteryManager.getIntProperty(BATTERY_PROPERTY_CHARGE_COUNTER)` is in microampere-hours. Show it in mAh with a thousands separator through `header.battery_charge`. `Integer.MIN_VALUE` or a value of zero or less means the tablet does not report it, and line two is then empty. Support `battery_second: "current_ma"` and `"none"` too. Read the value when the minute changes and when the battery broadcast arrives, so the item adds no redraws of its own.
   - Wi-Fi. On or off from `WifiManager`, connected or not from `ConnectivityManager`. Add `ACCESS_WIFI_STATE` and `ACCESS_NETWORK_STATE` to the manifest. Do not read the network name.
   - Bluetooth. On or off from the adapter, kept current with `BluetoothAdapter.ACTION_STATE_CHANGED`. Line two stays empty. Check the Android reference for whether either call needs a permission on API 31 and later. If one does, stop and tell me. Do not add `BLUETOOTH_CONNECT` and do not build the device count: `header.bluetooth_devices` is for a later step.
   - Storage. Free and total space of the data directory from `StatFs`, in whole GB.

   Unregister every receiver and callback when the composable leaves the screen.

8. Items with no source yet: `next`, `notebook`, `tasks`, `light`, `refresh`, `inbox`, `timer` and `sync`. Skip them before packing, without an error. `status.clock: false` and `status.battery: false` skip those two as well.

9. Every string comes from `text.yaml` and every number above from `config.yaml`. Leave the header rule as it is drawn now: black, and as wide as the band.

## Build and hand over

Build and run the unit tests with the command in `CLAUDE.md`. Fix what fails. Do not install on the tablet: I build and install myself.

Finish with a list of what I should check on the tablet:

- portrait and landscape, with the capitals on the top edge of the band;
- the grey slashes in each refresh mode;
- the mAh number against `adb shell dumpsys battery`, which prints it as "Charge counter";
- Wi-Fi and Bluetooth lines after switching each off and on;
- which listed items were skipped.
