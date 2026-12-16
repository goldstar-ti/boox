# Boox launcher

A replacement home screen for a Boox Note Air6 C, written in Kotlin. The owner is learning Kotlin in this repo, so say why when you pick a pattern or a library, and keep the code plain.

There is no app code yet. The repo holds the design: a canvas of artboards, the scripts that build them, and the YAML files the app will read.

## Read first

- `design/launcher/README.md` is the source of truth for the design. It covers the decisions, the cell grid, the type roles, the fonts catalogue, the device notes and the open questions.
- `design/launcher/yaml/` holds what the app reads at run time: `text.yaml` (every string), `config.yaml` (every setting), `type.yaml` (type roles, logo, font catalogue rules) and `taxonomy.yaml` (notebook naming).
- `design/launcher/project/` holds the artboards as published. The C3 boards are the current design. Pages before C3 are history.

The canvas is at https://claude.ai/artifact/8DyU7pJ2viHbQ7BayDZVL7 and opens only for the owner. Its slug is `3a7fb1f9-ee13-406e-947d-f6e9011a9c44`.

## Commands

Rebuild every artboard after a change to the generator:

```bash
python3 design/launcher/tools/build_boards.py design/launcher/project
```

Regenerate the fonts snapshot from a saved copy of `https://fonts.google.com/metadata/fonts`:

```bash
python3 -I design/launcher/tools/font_catalogue.py /path/to/fonts.json design/launcher/tools/fonts_sample.json
```

Check the YAML files parse:

```bash
python3 -c "import yaml,glob; [yaml.safe_load(open(f)) for f in glob.glob('design/launcher/yaml/*.yaml')]; print('ok')"
```

The icon matcher and its inputs are described in the design README under "Rebuilding the boards".

Build and test the app. It needs a JDK 17 and a Linux Android SDK, which on the owner's machine live in `~/tools` (see `local.properties`, which is not committed):

```bash
JAVA_HOME=$HOME/tools/jdk-17.0.21.1+2 ./gradlew :app:assembleDebug :app:testDebugUnitTest
```

Test, build, install on the tablet and open the app in one step. The unit tests run first, so a YAML change the app cannot read stops before it reaches the tablet (`--skip-tests` skips them). After opening, the script checks the app is still running and prints the crash if it is not:

```bash
scripts/run-on-tablet.sh   # or: make push
```

The `Makefile` at the repo root lists its targets with `make` or `make help`. Every target is declared `.PHONY` and has `## ` and a one-line description after it, which `help` reads.

It uses the Windows `adb.exe` (serial `653f09af`; over wireless debugging adb lists it as `adb-653f09af-...._adb-tls-connect._tcp`, and `scripts/find-tablet.sh` accepts either), because the Linux `adb` fights its server, and copies the APK to a Windows path first. `JAVA_HOME`, `ADB` and `TABLET_SERIAL` override its defaults. Installing does not change the Home role.

## How to work

- Update this file in the same commit as the change, so "Where the work stands" is never stale.
- Push after every commit. Open a pull request against `main`.
- Check once at the start of a chat whether the tablet is connected (`adb devices`). If it is not, ask the owner: "Cloudflare tunnel disabled?" The Cloudflare VPN app on the tablet stopped adb from seeing it on 16 Dec 2026. If it is, and a change touches the UI or UX, build the app and install it on the tablet. The owner checks the result on the tablet itself, not in screenshots.

## Rules that are easy to break

- The artboards are generated. Edit `tools/build_boards.py`, never a `.dc.html` file. A rebuild overwrites them.
- The owner edits boards by hand on the canvas. Before publishing a board, read the live file and carry any hand edit into the generator. `C2-today-portrait.dc.html` on the canvas has hand edits that the repo copy lacks, so do not publish that file.
- Publish to the canvas as a patch of the changed files only. `project/ds/` lives on the canvas and is in `.gitignore`. Do not commit it.
- This repo is public. Mux is a separate web app kept in its own repository. Name it only as "Mux" with general module names. Every string the app shows writes it "μx", never "Mux" or "mux" (owner's choice of 16 Dec 2026); keys, file names and code keep `mux`. Never write its address, and keep `mux.url` a placeholder. Sample content on boards and in YAML stays generic.
- No secrets in any file.
- Every string the app shows comes from `text.yaml`, and every setting from `config.yaml` or `type.yaml`. Do not hard-code either in Kotlin. Colours too: a component takes its colours from `LocalLauncher.current.colours`, never `Color.Black`, `Color.White` or a hex value of its own.

## Design constraints the app must keep

- Device: 1860 x 2480 pixels, Kaleido 3, Android 16. Artboards are 992 x 1323 in portrait and 1323 x 992 in landscape. Both orientations are designed.
- Layout is a cell grid: 60 x 80 cells in portrait, 80 x 60 in landscape, one cell 31 device pixels (16.53 dp). Components take whole cells.
- Nothing scrolls. Lists page. No animation.
- Black and white first. Rules are 2 device pixels at the least. Every colour is a swatch of the colour system in `config.yaml` (`launcher.colours`), except the logo's identity colours in `type.yaml`. The greys are drawn without their slate tint unless `tint_greys` is on, and `eink.colour: none` draws everything without colour.
- Notebooks take the most room on Home. The rail is on the right for a right-handed stylus.
- Text and chrome scale separately.
- The header was chosen on 15 Dec 2026 from a board the owner drew by hand ("portrait header"). The logo is on the left at 3.5 cells. The date, the items and a large clock are one run packed to the right, standing on the bottom edge of a band 3 cells high, with grey slashes between them and one light rule under the items. There is no black header rule. It is drawn on the two "C3 Header as chosen" boards and specified under "Header, as chosen" in the design README. Its settings are in `config.yaml` under `launcher.header`. The C3 screen boards still draw the earlier header.
- Type is Roboto Flex with nine roles, each a set of axis values in `type.yaml`. The logo in the header is the Mux wordmark (micro sign and mark), a vector drawing. The owner chose the wordmark over the mark alone.

## Writing style

For board text, YAML comments, docs, commit messages and replies to the owner:

- Australian English spelling.
- Headings and labels use literal wording that names what is under them. No metaphors.
- No emojis. Plain, direct sentences.

## Where the work stands

Done: the C3 design (Home, Today and plan, Diary and review, New notebook, Type, Fonts, a component sheet), the four YAML files, step 1 (the device checks with `adb`, recorded under "Measured on the device" in the design README), step 2 (the Android project, package `com.tifunction.xo.muxlauncher`) and step 3 (all four YAML files load into typed classes in `app/src/main/kotlin/.../settings`, strict, with unit tests that read the shipped files).

Step 4 is done for the header and rail: `ui/grid/CellGrid.kt` places components by column, row, width and height in cells, and `ui/home` draws the header (logo, date, clock, battery, search, rule) and the rail in both orientations, on the tablet. The nine type roles are mapped to Roboto Flex variation settings (`ui/type/LauncherType.kt`, font in `app/src/main/assets/fonts/`), which covers step 5. The rail's Back and Next turn the screen's main list (the notebooks on Home, the apps on All apps), its count shows that list's page, and the volume keys turn the same page when `paging.volume_keys` is on (`ui/screen/RailPaging.kt`); `paging.wrap` applies to them and to the view pagers. New note opens the New notebook screen as Pen, or makes a Quick notebook when `name_builder` is false. Light, the refresh mode and Clean call the Onyx SDK (16 Dec 2026, `eink/Onyx.kt`, built and unit-tested but not yet run on the tablet, which dropped off adb before the install): Light turns the front light on or off and is drawn selected while it is on, the refresh mode button steps this app through the SDK's five modes (normal, fast quality, Regal, fast, fast X) and names the one in use, and Clean does one full refresh. Tune does nothing yet. The SDK was `onyxsdk-device` 1.3.7 alone until the diary page added `onyxsdk-pen` and with it `onyxsdk-base` (17 Dec 2026); both come from Boox's own Maven server over plain HTTP (`settings.gradle.kts` limits that server to the SDK's group and `mmkv`), with `hiddenapibypass`, which `LauncherApp.kt` calls at start as Onyx's demo does. The manifest takes out the eight permissions the SDK's libraries ask for and keeps `allowBackup` false. Every SDK call is copied from the demo app and fails softly. The header's search field searches notebook titles and app names (`search/Search.kt`, tested; `ui/search/SearchScreen.kt`): while it holds anything, the results take the place of the screen, notebooks on the left and apps on the right, each paged. Every word must match; a label that starts with the query comes first. Opening a result or pressing Back clears the search. Not yet seen on the tablet.

The header is the band the owner drew on 15 Dec 2026 ("Header, as chosen" in the design README), in both orientations, checked on the tablet. `ui/home/HeaderRun.kt` packs the run to the right with a pure, tested function. The date, storage, Wi-Fi, Bluetooth, battery (with mAh) and clock items are live. Wi-Fi and Bluetooth are drawn as icons, 3 cells wide, and the slash before the clock keeps clear of its digits. On 16 Dec 2026 the owner tightened storage to 5 cells, shortened the week and day to "w" and "d", set the slashes to half opacity, ran the rule under the clock, and made the search field 22% of the screen wide with a light stroke under it in place of a box. The owner then drew a framed header (logo and clock in white on black blocks at the ends of a black frame, search and items on white between them). It is the default, `header.style: framed`, in `ui/home/FramedHeader.kt`; `light` brings back the band. The logo's micro sign is heavier (`logo.mu_weight`). The next event (calendar and Mux's day), last notebook (a tap opens it), tasks (today's open and done tasks in Mux) and sync (when the lists last synced) items are built (`ui/home/HeaderSources.kt`, tested); tasks and sync are left out when Mux is off or not set up. With every item built, the framed header's run is too wide for both lists in `config.yaml`, so the rule that drops items from the left after the date drops next in portrait and the notebook in landscape; the owner can shorten the lists. Front light, refresh mode, inbox and timer have no source and are skipped. Wi-Fi uses `ACCESS_WIFI_STATE` and `ACCESS_NETWORK_STATE`, which do not ask the owner. The Bluetooth device count (`header.bluetooth_devices`) is not built.

On 16 Dec 2026 Home gained the Notebooks view (`ui/home/NotebooksView.kt`): the Recent tab lists every notebook from the Boox Notes provider, newest first, 12 a page, with the thumbnail Notes made, and a tile opens its notebook. Pinned lists the Notes favourites and Folders browses one folder at a time. Notebooks in the Notes recycle bin are left out. Quick in the New group makes a notebook named by `quick_pattern`. Every screen shares `ui/screen/LauncherFrame.kt` (header, rail, content area from row 8), and the rail switches between Home, Today, Tasks and Diary (owner's choice of 16 Dec 2026: Tasks is a fourth place). The Tasks screen (`ui/tasks`) shows the Mux tracker lists (Tasks, Waiting, Someday, Projects, Duties), paged by tapping a widget's strip, with a saved copy for when the network is down. It signs in once with a native form (one attempt per tap, since three wrong passwords lock the account) and keeps only the session cookie. The Mux address, routes, cookie name and any access token live in `mux.local.yaml` on the tablet only: fill `local/mux.local.yaml` (git-ignored, shape in `scripts/mux.local.example.yaml`) and run `make push-mux-local` (which runs `scripts/push-mux-local.sh`). An access gateway stands in front of Mux and turns away a tablet on its own network. On 16 Dec 2026 the owner installed and turned on the Cloudflare VPN app on the tablet, which gets past it, so the access token values stay empty; a service token in that file is the way in without the VPN. The sign-in panel says which of three things went wrong: Mux refused the password, the gateway stopped the request, or Mux could not be reached. Ticking a task done is built (16 Dec 2026, not yet tried on the tablet): the box on a task row closes it in Mux with the routes under `actions` in `mux.local.yaml`, and a second tap reopens it. Kinds in `mux.no_tick_kinds` (projects, goals, milestones) cannot be ticked. When Mux says no, the view title says why in place of the sync time. Today (`ui/today`) and Diary (`ui/diary`) are built as described under "Mux integration" in the design README: calendar events from the tablet, Mux lists, and the handwritten diary as one Boox notebook per day named by `diary.notebook_pattern`. Checked on the tablet in portrait only. On 17 Dec 2026 the diary page became a page to write on in the launcher itself (`diary.write_in: launcher`; `notes` brings back the thumbnail and Write button): `ui/diary/InkView.kt` is a SurfaceView that takes the pen through `TouchHelper` in `onyxsdk-pen` 1.5.9, copied from Onyx's pen demo, and falls back to ordinary stylus events if that cannot be opened. Strokes are kept by `ink/Ink.kt` and `ink/InkStore.kt` (tested) as one text file a day in the app's own folder on the tablet's storage, which Notes cannot open and which is lost if the app is removed. Under the page are Undo, Clear (two taps), Today and Notes. One page a day; no export, no second page, no pressure in the line yet. Built and unit-tested, not yet run on the tablet: the pen has never been tried. What to check is listed under "Mux integration" in the design README. Calendar events show on the tablet, and the owner signed in to Mux on 16 Dec 2026 with the VPN on; the lists sync. On 16 Dec 2026 the Day, Tomorrow and week widgets on Today and Home switched to Mux's own Today module, which is now built: the routes under `today` in `mux.local.yaml` give the day's entries (picked and due tasks, duties, appointments, sittings) and the coming days. The Day widget merges them with the tablet's calendar, shows an event Mux also has once, marks done and missed entries, and says when the day is ended; the week widget became Coming. Without those routes the widgets are made from the lists as before. Installed and syncing on the tablet; the owner has not looked yet. A new key in `mux.local.yaml` makes an older launcher refuse the file, so install first (`make push`), then `make push-mux-local`.

Home's canvas of μx widgets is built (16 Dec 2026, `ui/home/HomeCanvas.kt`, not yet seen on the tablet): Day, Waiting and Duties beside Tasks, Projects and This week in portrait, three columns in landscape, each widget's height in proportion to its row count on the C3 Home boards. Inbox, Plan and Diary from the boards have no source and are left off. In landscape the canvas starts right of the apps column (`HomeBody.apps`).

The apps are built (16 Dec 2026, not yet seen on the tablet): `apps/AppGroups.kt` sorts the installed apps into the groups in `config.yaml` (members first, then the rules in order, then the rest group), with tests. Home shows the groups under the notebooks in portrait (Boox on the left, Apps and System on the right) and in a column beside them in landscape, each cut to `rows_portrait` or `rows_landscape` and the cells left. A group's title and All apps open `ui/apps/AppsScreen.kt`, every app by name, paged, with a tab per group. The System group also holds Keyboard and Launcher, which open those settings. Icons are grey unless `eink.colour` is `icons`. The launcher keeps its own count of the apps opened from it (`apps/AppOrder.kt`, tested), since Android's usage figures need a permission granted by hand. `sort_all` (name, recent, most used) orders the All apps screen. A group on Home with more apps than rows shows those `group_order_when_cut` puts first: the `pinned` packages, then the most used, or the most used only; a group that fits shows every app by name. `group_layout` collapsed shows the group titles only, and tabs shows one group at a time with its apps filling the space (tabs side by side in portrait, one a row in landscape; tapping the chosen tab again opens the group). Press and hold an app row pins it or unpins it (`pen.hold_action: pin_menu`, after `pen.hold_ms`); pinned rows say so, and apps pinned by hand follow `apps.pinned` (`apps/AppPins.kt`). With `paging.swipe` on, a sideways swipe of three cells turns the rail's page. Screens the rail has no button for open through `ui/screen/Navigator.kt`; Back closes them.

The New notebook screen is built (16 Dec 2026, `ui/newnotebook`, not yet seen on the tablet). Pen, Text and Infinite in the New group open it; Quick still makes a notebook at once, and `name_builder: false` makes every button act like Quick. One pick per level (Area, Topic, Kind, Stamp) builds the name with `notes/NameBuilder.kt`, which drops unpicked levels and fills `{n:02}` with the next free number in the folder. Presets fill the levels, and `@last` takes the last notebook made. The notebook is filed in the Notes folder at Area / Topic when that folder exists, and in the root folder when it does not, because the launcher cannot make Notes folders. Type and template are shown for information only: the create route passes the name and folder, and Notes asks for the rest. Recent names lists the last 12 names made with Create, under the presets, and a tap fills the levels from it. With `allow_new_on_screen`, each of Area, Topic and Kind ends in a New row that turns the name row into a field, and Add keeps the entry and picks it; taxonomy.yaml ships inside the app and cannot be written, so typed entries are kept in the app's preferences (`notes/NameMemory.kt`, tested) and listed after the file's own. Not built: After create other than opening Notes, because the only create route opens Notes' own screen.

Settings read since 16 Dec 2026 that were loaded but not used before: `notebooks.default_tab`, `status.show` (hides the clock and battery together), `status.clock_update` (minute, five minutes, on wake), `status.battery_form` (icon and percent, percent, words), `mux.sync_on_wake`, `paging.tasks_per_page`, `paging.swipe`, `pen.hold_ms`, `pen.hold_action` and `grid.show_overlay`. Still loaded and not used: the keys for the earlier boards (`home.concept`, `home.blocks`, `look.theme`, `look.units_*`, `look.invert_selected`, `type` in config.yaml, `size.chrome_scale`, `status.layout`, `status.date_rows`, `status.clock_refresh`), the Onyx SDK keys under `eink` (except `colour`, `front_light.show_in_rail`, and `home_refresh`, which only names the mode until the tablet reports it), `pen.side_button`, `pen.hover_preview`, `notebooks.source`, `notebooks.export_folder`, `notebooks.new_note_template`, `mux.mode`, `mux.panels`, `mux.capture`, `mux.web_contrast`, `mux.offline: hide` and `mux.url` (the real address is in `mux.local.yaml`).

Not done: nothing from the suggested order below except the owner's checks on the tablet. The launcher's own icons follow `icons.set`: Tabler as strokes, or Phosphor as filled shapes in `icons.phosphor_weight` (regular, bold and fill are in `tools/icons.json`; thin, light and duotone draw as regular). App rows show each app's own icon in grey: the matcher in `icons.match_order` (override, role, brand, name, tag, monogram) is not built in the app.

Found while building: a cell is 31 device pixels, not 62 (the docs said 62). The Boox taskbar takes the bottom 126 px, so the grid has 75 rows in portrait and 55 in landscape; the widget rows on the boards need fitting to that. Still untested on the tablet: Home after a reboot, refresh modes, clock ghosting and accent colours. The owner has chosen to leave the last three until later.

The owner's colour system for the Note Air6 C (16 Dec 2026, twelve greys and eight muted accents) is in `config.yaml` under `launcher.colours`, and every colour the app draws is one of its swatches, named in a setting, apart from the logo's identity colours: `colours.ink` and `colours.paper`, `look.accent`, `header.divider_colour`, `header.rule_colour`, `grid.overlay_colour` and `logo.ink` in `type.yaml`. `settings/Palette.kt` turns a name into the colour to draw (tested), loading stops on a name that is not a swatch, and `ui/LauncherColours.kt` holds the colours the components use. Greys are drawn as the neutral grey of the same lightness unless `tint_greys` is true, and `eink.colour: none` draws everything that way, whatever `tint_greys` says, the logo's identity colours (`logo.colour: full`) included. Text is carbon ink, drawn as #191919, a step lighter than the black drawn before. The slashes are storm ash at half opacity and the light rule is cloud steel, the swatches nearest the earlier #808080 and #BFBFBF. The accent stays carbon ink. The other swatches are loaded and not used. Installed on the tablet; the owner has not looked yet. Table and rules under "Colour" in the design README.

## Suggested order for the app

1. Done on 14 Dec 2026. Settle the device questions with `adb` (see "Open questions to settle on the device" in the design README): the real density and size, whether a third-party app can be the default Home app, and whether the Notes app can be opened or asked to create a notebook from another app.
2. Done on 15 Dec 2026. Create the Android project at the repo root with one `app` module: a Compose activity that declares the HOME and DEFAULT intent categories, with animations off.
3. Done on 15 Dec 2026. Load `text.yaml`, `config.yaml`, `type.yaml` and `taxonomy.yaml` into typed Kotlin classes, with a test that the shipped files parse.
4. Done for the header and rail on 15 Dec 2026. Build the cell grid as a layout that places components by column, row, width and height in cells, and draw the header and rail from the C3 Home board.
5. Done on 15 Dec 2026, as part of step 4. Map the nine type roles to Roboto Flex variation settings.
6. Done on 16 Dec 2026: the app list and app groups, the notebooks and the New notebook screen.
7. Started 16 Dec 2026: the Today, Tasks and Diary screens, and ticking a task done. Home's μx widgets are built too. Next: landscape checks on the tablet.
8. Done on 16 Dec 2026, unattended and not yet installed (the tablet was not connected): the rail's paging and New note button, the volume keys, the header search, the next, notebook, tasks and sync header items, app order by use and pinning, the collapsed and tabs group layouts, Recent names and typed entries on New notebook, Phosphor chrome icons, and the settings that were loaded but not read. Next: install with `make push` and check each on the tablet, in both orientations.
9. Started 16 Dec 2026: Light, refresh mode and Clean on the rail call the Onyx SDK. Next: install and try each on the tablet, and compare the five mode names with the E-Ink Centre's. Still waiting: Tune, the `eink` refresh settings (a full refresh every so many page turns and on return), and the app icon matcher, which needs the Tabler and Phosphor sets bundled in the app.
10. Started 17 Dec 2026: writing the diary page in the launcher with the pen. Next: install and try the pen on the tablet. Then, if it works: a way to get pages out (PNG or PDF), more than one page a day, and pressure in the line.

Treat this order as a starting point. The owner decides.

## Questions the owner has not answered

- The real taxonomy for notebook names: levels, entries, separator and date format.
- Which notes app holds the notebooks, and what Quick opens. The built-in Notes app can be listed, opened and asked to create a notebook, but only through undocumented routes.
- The layout and order of the app groups (Boox, Apps, System).
- The real list of pinned apps.
- Whether Mux should later give the launcher a small read-only summary or a device token, in place of the session cookie and the tracker lists.
- Whether the Bluetooth item should count connected devices, which needs the Nearby devices permission.
