# Boox launcher

A replacement home screen for a Boox Note Air6 C, written in Kotlin. The owner is learning Kotlin in this repo, so say why when you pick a pattern or a library, and keep the code plain.

The app is in `app/`. The design is in `design/launcher/`: a canvas of artboards, the scripts that build them, and the YAML files the app reads.

## Read first

- `design/launcher/README.md` is the source of truth for the design. It covers the decisions, the cell grid, the type roles, the fonts catalogue, the device notes and the open questions.
- `design/launcher/yaml/` holds what the app reads at run time: `text.yaml` (every string), `config.yaml` (every setting, including the dashboard presets' look and the widget sizes), `type.yaml` (type roles, logo, font catalogue rules) and `taxonomy.yaml` (notebook naming).
- `design/launcher/project/` holds the artboards as published. The C3 boards are the current design. Pages before C3 are history.
- `design/launcher/STATUS.md` is where the work stands in full: what is done and what the owner has seen on the tablet, what is in progress, what is left, suggestions, parked items and the owner's to-dos.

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

The `Makefile` at the repo root lists its targets with `make` or `make help`. Every target is declared `.PHONY` and has `## ` and a one-line description after it, which `help` reads. `make test` and `make build` need no tablet, `make push-quick` skips the tests, and `make logs` shows the launcher's last crash.

Every push runs `.github/workflows/apk.yml`: the unit tests, the debug build, and a prerelease named `apk-<branch>` that holds the APK, replaced on each push, at `https://github.com/goldstar-ti/boox/releases/tag/apk-<branch>`. The owner installs from there on the tablet when away from the computer (22 Dec 2026), so push after every change and check the run is green (`gh run list`). The APK is signed with the owner's debug key (repository secret `DEBUG_KEYSTORE_B64`, the base64 of `~/.android/debug.keystore`; the run stops if the APK's certificate is any other), so it installs over a copy from `make push`; removing the app instead would delete the diary pages.

It uses the Windows `adb.exe` (serial `653f09af`; over wireless debugging adb lists it as `adb-653f09af-...._adb-tls-connect._tcp`, and over network adb by its address, such as `192.168.1.20:5555`; `scripts/find-tablet.sh` accepts all three, asking a device listed by address for its serial), because the Linux `adb` fights its server, and copies the APK to a Windows path first. `JAVA_HOME`, `ADB` and `TABLET_SERIAL` override its defaults, which live in `scripts/common.sh`. Installing does not change the Home role.

## How to work

- Update this file and `design/launcher/STATUS.md` in the same commit as the change, so neither is stale. Keep the detail in STATUS.md and only the summary here.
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
- Black and white first. Rules are 2 device pixels at the least. Every line under the header is one of the five kinds in `config.yaml` under `launcher.rules` (group, frame, row, empty, part): a component asks for a kind by what the line stands for and never picks a width or a dash of its own. A widget reads its border, header, lines and margins from `LocalWidgetLook` (`ui/widgets/WidgetLook.kt`): the default (`launcher.dashboard.style`) names those kinds, and only the owner, in a dashboard's widget panel, changes them per widget (22 Dec 2026). The rail has no strokes and no rule stands between two views. See "Rules: five kinds of line" in the design README. Every colour is a swatch of the colour system in `config.yaml` (`launcher.colours`), except the logo's identity colours in `type.yaml`. The greys are drawn without their slate tint unless `tint_greys` is on, and `eink.colour: none` draws everything without colour.
- Notebooks take the most room on Home. The rail is on the right for a right-handed stylus.
- Text and chrome scale separately.
- The header was chosen on 15 Dec 2026 from a board the owner drew by hand ("portrait header"). The logo is on the left at 3.5 cells. The date, the items and a large clock are one run packed to the right, standing on the bottom edge of a band 3 cells high, with grey slashes between them and one light rule under the items. There is no black header rule. It is drawn on the two "C3 Header as chosen" boards and specified under "Header, as chosen" in the design README. Its settings are in `config.yaml` under `launcher.header`. The C3 screen boards still draw the earlier header.
- Type is Roboto Flex with ten roles (Menu, for the rail menus, was added on 17 Dec), each a set of axis values in `type.yaml`. The logo in the header is the Mux wordmark (micro sign and mark), a vector drawing. The owner chose the wordmark over the mark alone.

## Writing style

For board text, YAML comments, docs, commit messages and replies to the owner:

- Australian English spelling.
- Headings and labels use literal wording that names what is under them. No metaphors.
- No emojis. Plain, direct sentences.

## Where the work stands

The full account, feature by feature, is in `design/launcher/STATUS.md`. In short, on 17 Dec 2026:

- Built and installed on the tablet (build `29bcdba`, 21 Dec 09:04, with the secure-settings grant): the cell grid and the nine type roles; the header (the framed header is the default, `header.style: framed`; `light` is the band drawn on 15 Dec); the rail with Home, Today, Tasks and Diary, and its paging; the Notebooks view; New notebook; the app groups and All apps; Today, Tasks and Diary on μx data, with ticking; Home's μx widgets; the header search; the colour system; the Onyx SDK calls on the rail (`eink/Onyx.kt`); and the diary page written with the pen (`ui/diary/InkView.kt`).
- Seen by the owner: Home, Today, Tasks, Diary and New notebook in both orientations (screenshots of 16 Dec). The diary pen page writes, and Undo and Clear work (21 Dec).
- Built and installed on 21 Dec, not tried: the New button at the foot of the rail opens a New menu (`rail.new_button`): Task and Inbox line (`ui/newtask`, sent to μx with the `create` and `capture` routes in `mux.local.yaml`), Notebook, Quick note, Event (the calendar app's new event screen) and Diary page. Not yet tried on the tablet: the search, paging by rail, keys and swipe, pinning, the group layouts, ticking a task against the real server, the rail menus, the pen page and the colour change. STATUS.md lists every check, and where each feature is in the code.
- Built and installed on 17 Dec at 15:17, not tried: the top of the rail is `launcher.rail.top` in `config.yaml`, a list of menus (`rail.menus`) and shortcuts (`launcher.shortcuts`): Light presets, Refresh modes, Calendar memo, Claude, Duet, Apps and Tools (wireless debugging, Shizuku, NaviBall, Developer options). Tune, Light and Clean are gone. `settings/RailCheck.kt` checks the lists as the files load. "Rail menus and shortcuts" in the design README says where every package and action was read from. Wireless debugging needs `make grant-secure-settings` once per install.
- Built and installed on 17 Dec at 16:54, for the owner to judge: the five kinds of line, the rail without strokes and level with the widgets' strips, and no rule between two views. The owner liked the first look and asked for the framed header to run to the screen's right edge, over the rail, with no slashes between items and a search field that is a magnifying glass alone (no stroke, no words), on the line of the Wi-Fi and Bluetooth icons. That is built too.
- Built and installed on 17 Dec at 17:06, for the owner to compare: `launcher.rail.start` in `config.yaml`. `strips` (the default) keeps the rail level with the widgets' strips and runs the view title's words, such as "Synced 12:03. Saved copy.", to the screen's right edge; `title` raises the rail one row so Light is level with the title's text. Change the value and `make push` to switch.
- Built and installed on 17 Dec at 17:50, for the owner to judge: the rail menus are an ink panel with paper words, 22 dp at weight 500 (the Menu type role), a grey title such as "REFRESH MODE", no rules between rows, and the row that is on drawn on paper with a dot. The owner chose mock-up 4 of five.
- In progress on 22 Dec, branch `dashboards`: full screen (`launcher.immersive.system_bars`, on by default) is built; dashboards of configurable widgets are built (Home is a dashboard, the rail has Boards, editing on the tablet; `dashboard/`, `ui/dashboard/`, `launcher.dashboard` in `config.yaml`); the header banners A, B and C and the day timeline (seven forms of the E boards, down or across) are widgets too. Nothing of it has been tried on the tablet. See STATUS.md. On branch `d-boards` (stacked on `dashboards`): the eight D boards are preset full-screen dashboards in Boards (`dashboard/BoardPresets.kt`), with new widgets (capture, status, tasks due, waiting, important dates, habits, routine and timer, the control wheel that stands in for the rail, the notebook strip). Habits, routine and important dates need new optional keys in `mux.local.yaml` (`checkins:`, `lists.important_dates`). Each stacked branch has its own release `apk-<branch>`. On branch `patterns` (stacked on `d-boards`): background patterns, the simple GeoPattern kinds plus lines and dots, for a dashboard's background and a widget's backdrop and header (`pattern/`, `ui/pattern/`, `launcher.patterns` in `config.yaml`), off until the owner picks one. On branch `logo-editor` (stacked on `patterns`): the logo editor, ported from μx, on the rail's Tools menu (Edit the logo): versions with one live, the x's points, the micro sign, the tile, Light, Dark and One colour designs, an SVG background editor with joins, μx's checks and a sizes preview; stored in `logo.json` (`logo/`, `ui/logo/`, `launcher.logo_editor` in `config.yaml`). The header draws the live version. Also on `logo-editor` (22 Dec, evening): the editor's panel has the widget's title on its top strip with roll-up and close, and is tinted 20%; the selected widget is marked at its corners; new widgets (the μx logo, which pins, shows or hides the rail over a full-screen dashboard, the rail's three parts, an app list); All apps has no row rules and letters when sorted by name; the Boards title has a picker of every dashboard. Built later on 22 Dec, not tried: full-screen editing, background and border colours with opacity, a padding slider, the Date widget's own strftime lines, the ink-tone border fix, and the Refresh and Light buttons showing what the tablet reports (the refresh mode still does not change; logcat `Onyx` shows the before and after).
- In progress on 23 Dec, branch `indicators` (stacked on `logo-editor`): 46 indicators (`status/Indicators.kt`; words under `indicators` in `text.yaml`, settings under `launcher.indicators` in `config.yaml`) read by one `indicatorView(key)` (`ui/status/`), which the header's items and three new widgets use: Indicator, Indicators (a run, across or down, with its own list of items in `Placement.items`) and Header (the real header in a widget's cells). The editor picks an indicator by group, and the Indicators widget has rows to order its run. Some need a permission the owner grants by tapping the indicator (Nearby devices, precise location with Location on, Notification access); each shows "Tap to allow" until then. No indicator redraws the panel more than once a minute. `header.bluetooth_devices` is gone (the Bluetooth devices indicator replaces it). Claude installed it on 23 Dec at 11:34 and saw the header, the Indicators widget and the Header widget draw live readings; landscape Home looks right; the permission taps are not tried. The editor's Add panel and the widget panel's tabs now page when they are too long for the panel (they ran past its foot). See "Indicators" in the design README and STATUS.md.
- In progress on 17 Dec: a read and write API for the launcher is live in Mux (since 17 Dec); see μx parity below. Also open: whether the launcher can read or write the Boox calendar memo's strokes, and a Claude page.
- Merged on 23 Dec: pull requests #13 to #22, so `main` holds everything up to `indicators`. New work branches from `main`.
- In progress on 23 Dec, branch `mux-parity`: μx parity, milestone 0 of `docs/superpowers/specs/2026-12-23-mux-parity-design.md`. Built, checked by unit tests only: the launcher API's snapshot in place of a request for each list, a device token (`token` in `mux.local.yaml`), and an outbox that keeps ticks and Inbox lines until μx can be reached (`mux/MuxOutbox.kt`). They are off until `mux.local.yaml` has its `api` block (`make push` first, then `make push-mux-local`). Waiting on the owner: a Cloudflare API token that may edit Access, for a way past the gateway without the VPN app. The module list (`launcher.mux_modules`) and the μx menu on the rail are built (24 Dec); a module marked `web` has no row until the web page screen exists. The tablet has the `api` block since 24 Dec but is signed out of μx, so nothing has synced. Not started: the web page screen. See "μx parity" in STATUS.md.
- Stopped before any code: the Settings and appearance module (scope agreed on 16 Dec; see STATUS.md).
- Parked by the owner: clock ghosting and accent colours on the panel.

Facts a later chat needs:

- A cell is 31 device pixels, not 62. The Boox taskbar takes the bottom 126 px, so the grid has 75 rows in portrait and 55 in landscape; the widget rows on the boards still need fitting to that.
- The Mux address, routes, cookie name and any access token live in `mux.local.yaml` on the tablet only: fill `local/mux.local.yaml` (git-ignored, shape in `scripts/mux.local.example.yaml`) and run `make push-mux-local`. A new key in that file makes an older launcher refuse it, so install first (`make push`), then `make push-mux-local`.
- An access gateway stands in front of Mux. The tablet gets past it with the Cloudflare VPN app on; a service token in `mux.local.yaml` is the way in without the VPN.
- The Onyx SDK (`onyxsdk-device` 1.3.7, `onyxsdk-pen` 1.5.9 with `onyxsdk-base`) comes from Boox's own Maven server over plain HTTP; `settings.gradle.kts` limits that server to the SDK's group and `mmkv`. Every SDK call is copied from Onyx's demo, or read from the SDK's classes (setting a light's brightness), and fails softly. The manifest removes the permissions the SDK's libraries ask for and keeps `allowBackup` false.
- Mux sign-in makes one attempt per tap and never retries, since three wrong passwords lock the account.
- `LauncherApp.kt` calls `hiddenapibypass` at start, as Onyx's demo does. The SDK needs it.
- The diary pages written in the launcher are plain-text files in the app's own folder: Notes cannot open them and removing the app deletes them.
- `taxonomy.yaml` ships inside the app, so entries typed on New notebook are kept in the app's preferences.
- Many settings are loaded and not read yet. STATUS.md lists them.

## Suggested order for the app

Steps 1 to 6 and step 8 are done (14 to 16 Dec 2026). STATUS.md has the detail and the full list of what is left.

- Step 7, started 16 Dec: Today, Tasks and Diary, ticking a task, Home's μx widgets. The owner has seen the screens in both orientations. Next: try the controls on the tablet, then the Mux API (branch `mux-parity`).
- Step 9, started 16 Dec: the Onyx SDK. The refresh modes and light presets are rail menus (17 Dec); Tune, Light and Clean left the rail. Still waiting: the `eink` refresh settings (a full refresh every so many page turns and on return) and the app icon matcher, which needs the Tabler and Phosphor sets bundled in the app.
- Step 10, started 17 Dec: the diary page written with the pen. Next: try it on the tablet; then, if it works, export to PNG or PDF, more than one page a day, and pressure in the line.
- Step 11, 17 Dec: the rail menus and shortcuts are built; try them on the tablet. Still open: the Boox calendar memo's strokes and a Claude page.
- Step 12: make the launcher the Home app, then test a reboot and the Home button on the Boox taskbar.

Treat this order as a starting point. The owner decides.

## Questions the owner has not answered

- Dashboards (22 Dec): which widgets and layouts to keep; whether the D presets are close enough to the boards, the wheel's slots, and a μx source for Important dates; whether the header banners and timelines look right on the panel; whether the Boards button should stay on the rail when the system bars are shown (it does not fit in landscape then).

- The real taxonomy for notebook names: levels, entries, separator and date format.
- Which notes app holds the notebooks, and what Quick opens. The built-in Notes app can be listed, opened and asked to create a notebook, but only through undocumented routes.
- The layout and order of the app groups (Boox, Apps, System).
- The real list of pinned apps.
- Whether Mux should give the launcher a device token in place of the session cookie. The launcher API written on 17 Dec keeps the cookie.
- Whether the Bluetooth item should count connected devices, which needs the Nearby devices permission.
- Where the rail starts: `rail.start: strips` or `title`.
- Where a day's handwriting lives: the launcher's own page, the Notes notebook, or the Boox calendar memo.
- Whether the five kinds of line look right on the panel: the 2 pixel row rule, the dotted empty rows and the dashed parts (`launcher.rules`).
- Slate or neutral greys by default. The owner chose slate with a neutral set to compare; the app ships neutral (`tint_greys: false`).
- Fit Home above the Boox taskbar, as now, or try hiding the taskbar.
- Where the unused swatches go, if anywhere.
- Which of the UI and UX suggestions in STATUS.md to build, and in what order.
