# Prompt for Claude Code: build the chosen header

Written on 15 Dec 2026 for the owner to paste into Claude Code on their own machine, on top of the `step-4-cell-grid` work. Everything below the line is the prompt.

---

Update the header on Home to the design the owner chose on 15 Dec 2026. I am learning Kotlin, so say why when you pick a pattern, and keep the code plain.

## Read first

1. `design/launcher/README.md`, the section "Header, as chosen". It has the rows, the anatomy of an item, the clock, the rule, and the source of each item.
2. `design/launcher/project/C3-header-chosen-portrait.dc.html` and `C3-header-chosen-landscape.dc.html`. These two boards are the design on the cell grid. `Artboard-c66n.dc.html` is my hand drawing that they were made from. Read them, do not edit them.
3. `design/launcher/yaml/config.yaml` under `launcher.header`, `design/launcher/yaml/text.yaml` under `header`, and `logo.height_cells` in `design/launcher/yaml/type.yaml`.
4. The code this replaces: `ui/home/Header.kt`, `ui/home/HomeLayout.kt`, `ui/home/HomeScreen.kt`, `ui/status/StatusState.kt`, `settings/ConfigSettings.kt` and `settings/TypeSettings.kt`.

## Before any Kotlin

The design work is on the branch `cow/sharp-einstein-ibd0ud`, or on `main` if that pull request has merged. Merge it into the branch that holds the step 4 code. Where both sides changed `CLAUDE.md` or the design README, keep the facts from both. Keep `grid.cell_px: 31`.

Two settings changes break the build until the classes follow, because the parser runs in strict mode. Do step 1 first and get the tests green before going on.

## Steps

1. Settings.
   - Add a `HeaderConfig` class to `ConfigSettings.kt` that mirrors `launcher.header` key for key, and add it to `LauncherConfig`. `widths` is a `Map<String, Int>`.
   - `logo.height_cells` is now 3.5, so `LogoConfig.heightCells` becomes a `Double`. Round to whole pixels where the height in pixels is worked out.
   - Add a test that the two item lists only hold known keys and that every listed key has a width.

2. Rows. Change `HomeLayout` so both orientations use the same rows, counted from `firstRow`: the header band on `firstRow` to `firstRow + 2`, one clear row, the search field on `firstRow + 4` and `firstRow + 5`, then one clear row. The band runs from column 2 to the column before the gutter in front of the rail (56 in portrait, 76 in landscape). The search field starts at column 2 and is 20 cells wide in portrait and 28 in landscape.

3. Packing. Write a small pure function, with no Compose in it, that takes the item keys, the widths and the band's last column, and returns the first column of each item so that the last item ends on the band's last column. The run may not start before column 8, which leaves the logo its 5 cells and one clear column. If the list is too wide, drop items from the left, but never `date` or `clock`. Give it unit tests, including a list that is too wide. A pure function is used here because it can be tested without a device.

4. The band. Replace `IdentityBlock` and `ClockBlock` with:
   - the logo at column 2, its top on the top edge of the band. At 3.5 cells it hangs half a cell into the clear row, so give it a box 4 rows tall and align it to the top;
   - one composable per item of the run, each placed with `Modifier.cell` at the column the packing function gave, 3 rows tall.

5. An item. Two lines in the `title` role at 13 dp with a 16 dp line, line one at weight 700. With `header.align: "bottom"` the lower edge of the second line's box is on the bottom edge of the band, with no offset. Text starts 8 dp to the right of the item's left edge. The date is the exception: its text is set flush right and ends 8 dp before its right edge. Keep `"top"` working: it hangs the capitals of line one on the top edge of the band.

6. The clock. One line, set flush right in its 9 cells, with size, weight and tracking from `header.clock_size`, `clock_weight` and `clock_tracking`, and tabular figures. Its baseline is on the bottom edge of the band. `LText` takes a size and a weight already. Add tracking to it in the same way.

7. The divider. `header.divider` is drawn as text in front of every item of the run except the first (unless `divider_before_first` is true): size, weight and colour from the settings, centred on the item's left edge, and spanning the 25 dp from the top of the capitals on line one to the baseline of line two. The clock's divider sits at that same height. An empty string draws nothing.

8. The rule. With `header.rule: "items"`, draw one stroke of `size.rule` in `header.rule_colour` on the top edge of the clear row under the band, from the left edge of the first item of the run to the left edge of the clock. `"band"` keeps the black header rule as built, under the whole band. `"none"` draws nothing.

9. Values. Add to `StatusState.kt`, in the style of `rememberBatteryPercent`:
   - Battery charge. `BatteryManager.getIntProperty(BATTERY_PROPERTY_CHARGE_COUNTER)` is in microampere-hours. Show it in mAh with a thousands separator through `header.battery_charge`. `Integer.MIN_VALUE`, or a value of zero or less, means the tablet does not report it, and line two is then empty. Support `battery_second: "current_ma"` and `"none"` too. Read the value when the minute changes and when the battery broadcast arrives, so the item adds no redraws of its own.
   - Wi-Fi. On or off from `WifiManager`, connected or not from `ConnectivityManager`. Add `ACCESS_WIFI_STATE` and `ACCESS_NETWORK_STATE` to the manifest. Do not read the network name.
   - Bluetooth. On or off from the adapter, kept current with `BluetoothAdapter.ACTION_STATE_CHANGED`. Line two stays empty. Check the Android reference for whether either call needs a permission on API 31 and later. If one does, stop and tell me. Do not add `BLUETOOTH_CONNECT` and do not build the device count: `header.bluetooth_devices` is for a later step.
   - Storage. Free and total space of the data directory from `StatFs`, in whole GB.

   Unregister every receiver and callback when the composable leaves the screen.

10. Items with no source yet: `next`, `notebook`, `tasks`, `light`, `refresh`, `inbox`, `timer` and `sync`. Skip them before packing, without an error. `status.clock: false` and `status.battery: false` skip those two as well.

11. Every string comes from `text.yaml` and every number above from `config.yaml` or `type.yaml`.

## Build and hand over

Build and run the unit tests with the command in `CLAUDE.md`. Fix what fails. Do not install on the tablet: I build and install myself.

Finish with a list of what I should check on the tablet:

- portrait and landscape against the two "C3 Header as chosen" boards, with the grid overlay on (`grid.show_overlay`);
- the light rule and the grey slashes in each refresh mode;
- ghosting around the clock after the minute changes;
- the mAh number against `adb shell dumpsys battery`, which prints it as "Charge counter";
- Wi-Fi and Bluetooth lines after switching each off and on;
- which listed items were skipped.
