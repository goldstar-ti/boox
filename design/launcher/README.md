# Boox launcher: design files

Working files for a replacement home screen on a Boox Note Air6 C. Nothing here is app code yet. The folder holds a design canvas, the scripts that build it, and two draft YAML files the Kotlin app is meant to read.

## The canvas

- Title: Boox launcher
- Link: https://claude.ai/artifact/8DyU7pJ2viHbQ7BayDZVL7
- Slug: `3a7fb1f9-ee13-406e-947d-f6e9011a9c44`

The canvas is private, so the link opens only for its owner. It has four pages. "Screenshots" holds pictures the owner takes on the tablet, on boards made by hand on the canvas. "Concepts" holds the three concepts, the GLM look and the two sheets. "C2 Mux home" holds concept C taken forward, with its Today and plan and Diary and review screens (add `#page-c2` to the link). "C3 Cell grid" holds the same screens rebuilt on a fine cell grid, with a component sheet (`#page-c3`).

| Board | File | Size |
|---|---|---|
| A Mux panels, portrait | `project/Main.dc.html` | 992 x 1323 |
| B Split desk, portrait | `project/B-portrait.dc.html` | 992 x 1323 |
| C Mux as launcher, portrait | `project/C-portrait.dc.html` | 992 x 1323 |
| A, B and C in landscape | `project/A-landscape.dc.html` and so on | 1323 x 992 |
| A in GLM look, portrait and landscape | `project/GLM-portrait.dc.html`, `project/GLM-landscape.dc.html` | as above |
| Type sheet, 21 families | `project/Type.dc.html` | 1323 x 1500 |
| Icons sheet, ten treatments and the match tables | `project/Icons.dc.html` | 1323 x 1500 |
| C2 Mux home, portrait, 3 columns | `project/C2-portrait.dc.html` | 992 x 1323 |
| C2 Mux home, landscape, 5 columns | `project/C2-landscape.dc.html` | 1323 x 992 |
| C2 Today and plan, portrait, 2 + 1 | `project/C2-today-portrait.dc.html` | 992 x 1323 |
| C2 Today and plan, landscape, 2 + 3 | `project/C2-today-landscape.dc.html` | 1323 x 992 |
| C2 Diary and review, portrait, 2 + 1 | `project/C2-diary-portrait.dc.html` | 992 x 1323 |
| C2 Diary and review, landscape, 3 + 2 | `project/C2-diary-landscape.dc.html` | 1323 x 992 |
| C3 Home, portrait, 60 x 80 cells | `project/C3-home-portrait.dc.html` | 992 x 1323 |
| C3 Home, landscape, 80 x 60 cells | `project/C3-home-landscape.dc.html` | 1323 x 992 |
| C3 Today and plan, portrait | `project/C3-today-portrait.dc.html` | 992 x 1323 |
| C3 Today and plan, landscape | `project/C3-today-landscape.dc.html` | 1323 x 992 |
| C3 Diary and review, portrait | `project/C3-diary-portrait.dc.html` | 992 x 1323 |
| C3 Diary and review, landscape | `project/C3-diary-landscape.dc.html` | 1323 x 992 |
| C3 Components on the cell grid | `project/C3-components.dc.html` | 992 x 1323 |
| C3 New notebook, name from the taxonomy | `project/C3-new-notebook.dc.html` | 992 x 1323 |
| C3 Type, Roboto Flex roles and axes | `project/C3-type.dc.html` | 992 x 1323 |
| C3 Fonts, variable families by type | `project/C3-fonts.dc.html` | 992 x 1323 |
| C3 Header options, portrait | `project/C3-header-portrait.dc.html` | 992 x 1323 |
| C3 Header options, landscape | `project/C3-header-landscape.dc.html` | 1323 x 992 |
| Screenshot, the first one from the tablet | `project/Artboard-cfgd.dc.html` | 800 x 600 |
| C3 Header dividers, portrait (the owner's copy on the Screenshots page) | `project/C3-header-portrait-dzl0.dc.html` | 992 x 1323 |
| C3 Header dividers, landscape (the owner's copy on the Screenshots page) | `project/C3-header-landscape-5gzl.dc.html` | 1323 x 992 |
| Portrait header, drawn by hand by the owner: the chosen header (a copy taken on 15 Dec 2026) | `project/Artboard-c66n.dc.html` | 1690 x 463 |
| C3 Header as chosen, portrait (the owner's drawing on the cell grid, Screenshots page) | `project/C3-header-chosen-portrait.dc.html` | 992 x 1323 |
| C3 Header as chosen, landscape | `project/C3-header-chosen-landscape.dc.html` | 1323 x 992 |

Frames are 992 x 1323 because that is the measured viewport of the tablet at its default density, with 1 px equal to 1 dp.

## Folder layout

```
design/launcher/
  project/         the canvas files as published (canvas.json, the generated artboards and the boards the owner made by hand)
  tools/
    match_icons.py   matches apps to Tabler and Phosphor icons, writes icons.json
    icons.json       the matches and the path data the boards embed
    build_boards.py  writes the generated artboards into project/
    font_catalogue.py  reduces a Google Fonts catalogue to the variable families by type
    fonts_sample.json  the snapshot the Fonts board draws, made by font_catalogue.py
  yaml/
    text.yaml        every string the launcher draws
    config.yaml      every setting, matching the tweaks on the canvas
    taxonomy.yaml    the levels, entries, pattern and presets notebook names are built from
    type.yaml        Roboto Flex: the ten type roles and every axis value of each, the logo, the font catalogue
  prompts/
    update-header.md   a prompt for Claude Code that builds the chosen header in the app
```

`project/ds/` is in `.gitignore`. On the canvas it holds an installed copy of the GLM Android app design system (its tokens and stylesheet). That system describes a private app, so the copy stays on the canvas and out of this public repo. The two GLM boards link to it and render unstyled without it.

## Rebuilding the boards

The artboards are generated. Edit `tools/build_boards.py`, never the `.dc.html` files, because a rebuild overwrites them. An edit made on the canvas itself has to be carried into the generator before the next rebuild, or it is lost.

```bash
python3 design/launcher/tools/build_boards.py design/launcher/project
```

To change which icon an app gets, or to move to newer icon sets, fetch the two packages and run the matcher first.

```bash
mkdir -p /tmp/icons/tabler /tmp/icons/phosphor
```

```bash
cd /tmp/icons/tabler && npm pack @tabler/icons@3.58.0 && tar xzf tabler-icons-3.58.0.tgz
```

```bash
cd /tmp/icons/phosphor && npm pack @phosphor-icons/core@2.1.1 && tar xzf phosphor-icons-core-2.1.1.tgz
```

```bash
python3 -I design/launcher/tools/match_icons.py /tmp/icons/tabler/package /tmp/icons/phosphor/package design/launcher/tools/icons.json
```

## Republishing from Claude Code

Ask Claude Code to publish the files in `design/launcher/project/` to the canvas with the slug above, as a patch. A patch changes only the files sent, so the installed design system under `project/ds/` on the canvas stays in place.

## Decisions so far

- Notebook first. Recent notebooks take the most room on every concept.
- High density. Lists page; nothing scrolls. Row counts drop when chrome grows so a page always fits.
- Black and white first. Colour appears only as an accent swatch, and the default accent is black. Every colour on screen is a swatch of the colour system in `yaml/config.yaml`, apart from the logo's identity colours (see "Colour" under C3).
- Rules are 2 px at the least. 1 px reads too light on the panel.
- Right-handed by default, with the rail on the right. A setting moves it left.
- Text size and chrome size scale separately.
- Every string comes from `yaml/text.yaml`, every setting from `yaml/config.yaml`.
- The launcher draws its own clock and battery in the header. Both can be hidden.
- Kotlin, most likely with Jetpack Compose and its animations switched off.

## Preferences from canvas review

Notes left on the canvas on 13 Dec 2026. They record what to keep. Each applies only to the board it was left on unless the line says it was carried further.

- The black Mux bar on B (the mux wordmark, section tabs, and the Desk, Split and Mux switch) is the preferred heading style for Mux areas.
- The open Notebooks header on A and B (title in caps, outlined tabs, pager on the right, no black band) is the preferred section header. Carried to C for Notebooks and Pinned apps, so open headers mark device content and black bands mark Mux widgets. The "Device" tag C used to draw is gone.
- Concept C shows two header fields together: a search over notebooks and apps, and the Mux add field. As built (16 Dec 2026), the search field in the header searches notebook titles and app names. While it holds anything, its results take the place of the screen: notebooks on the left (with their folder), apps on the right, each paged. Every word typed must appear in the name, and a name that starts with the query comes first. Opening a result or pressing Back clears it.
- On A in landscape, the single Mux column with Capture to Inbox sitting between Day and Tasks due is a keeper. It handles long titles well.
- A list that ends just above a bordered field drops its last separator, since the field's border closes the list.
- On A in landscape, the header sits on the body's two columns, so the search field is exactly as wide as the Mux panel under it.
- On A and B, the header has three parts of one height: the date, a three-row block (week, day of year, year), and a stack with the time on one row and the battery under it. Each runs from the date's cap top to its baseline. The stack was chosen over scaling the clock and battery up. C keeps a two-row block and a side-by-side clock and battery, sized to its lowercase wordmark.
- On C in portrait, the body is three columns. Notebooks is a 3 by 4 widget (12 per page) with its tabs on a line under the title and pager, and the pinned apps sit under it at the bottom left in two columns of ten. Mux widgets fill the other two columns with 26 rows each, so rows line up across them. Plan and Diary are sample widgets added to fill the height. The header's second line uses the same columns: search over Notebooks, the add field and its button over the Mux columns.
- C in portrait was the favourite, so it moved to a page of its own as C2, with a landscape partner. C2 in landscape has five columns: Notebooks (3 across, 5 down, 15 per page), Pinned apps in a standalone column with all 20 apps, and three Mux columns of three widgets and 20 rows each. Its header is one line, with the wordmark and clock over the two device columns and search, the add field and the buttons each over one Mux column. The apps column has no title, since the list explains itself, and the All apps button heads it. The apps list has 16 px of clear space on each side, Notebooks stays 280 px wide, and the Mux columns are 251 px each. Review, Plan and Diary are sample widgets.
- The C2 rail is 50 px wide, and its accent button reads "Note" under the plus. It has three places: Home, Today and Diary.
- C2 screens use vertical splits. Each screen is cut into equal column units, three in portrait (293 px) and five in landscape (238 px), and holds two views with one vertical rule between them. Today and plan is 2 + 1 units in portrait and 2 + 3 in landscape. Diary and review is 2 + 1 in portrait and 3 + 2 in landscape. A view has an open title line with its own pager.
- Every screen component is a widget that takes whole units, so one widget serves several sizes. Plan runs as a week summary with tomorrow's list at 1 unit and as seven day lists at 3 units. Today's page is 2 units wide. Entries shows date and page count at 1 unit, and adds the first line at 2 units. Review is one column of four widgets at 1 unit and two columns at 2 units.
- Columns on one screen hold the same number of widgets and rows (four and 26 in portrait, three and 20 in landscape), so rows share one height. The diary page is sized as a number of rows plus the strips its column lacks, which keeps that true beside it.
- Sample widgets on these screens, not taken from Mux: Overdue, Habits, Unscheduled, Someday, Today's page, the calendar, Entries, On this day, Prompts, Weekly review, This week, Carried over, Next week.
- On C in landscape, the header sits on the body's three columns. The search field ends on the right edge of Notebooks, the add field is as wide as the Day, Inbox and Duties column, and the Add, Timer and Edit canvas buttons together are as wide as the Tasks, Waiting and Projects column. The buttons grow to fill their column, so no filler button is needed.

Standing rule for every board, left on 14 Dec 2026:

- Headings and labels use literal wording that names what is under them. No metaphors and no vague transitions. "Folder contents" replaced "Where it lands", and "After create" replaced "Then". Check a new heading against this before it goes on a board or into `yaml/text.yaml`.

## The three concepts

| | What it is | Gain | Cost |
|---|---|---|---|
| A Mux panels | A native launcher. Mux appears as native panels (Day, Tasks, Inbox capture) fed by a small read-only summary and cached for offline use | Fastest and cleanest on e-ink. Works with no network. One visual language | Needs a summary endpoint in Mux, and each new Mux feature needs a panel |
| B Split desk | Native notebooks and apps in one pane, the live Mux web app in the other | All of Mux with no new endpoint | A web view refreshes less cleanly, needs the network, and has two visual languages side by side |
| C Mux as launcher | The Mux Home canvas is the home screen. Notebooks and apps are widgets the Android shell supplies | One place for everything. Layout is edited in Mux | Home depends on a web app loading. Device widgets need a bridge between the shell and the page |

Recommended base: A, with B's live pane kept as an optional second page.

## Tweaks and config keys

Each artboard exposes tweaks in the canvas editor. `yaml/config.yaml` carries the same values.

| Tweak | Config key | Range |
|---|---|---|
| Display font, Text font | `type.display`, `type.text` | the 21 families on the Type sheet |
| Text scale | `size.text_scale` | 0.8 to 1.5 |
| Chrome scale | `size.chrome_scale` | 0.8 to 1.5 |
| Rules | `rules.frame`, `rules.group`, `rules.row`, `rules.empty`, `rules.part` | width 2 to 8 device pixels; line solid, dashed or dots; pitch in cells |
| Icons | `icons.show` | icon and word, icon, word, monogram and word |
| Icon set | `icons.set`, `icons.phosphor_weight` | Tabler, Phosphor regular, bold, fill |
| Icon stroke | `icons.tabler_stroke` | 1 to 2.5 |
| Accent | `look.accent` | black, red, blue on the boards. In `config.yaml` a swatch name, such as carbon_ink, terracotta_clay or fjord_blue |
| Hand | `look.hand` | right, left |
| Status | `status.show` | on, off |

## Icons

Two sets are bundled, both MIT licensed.

- [Tabler Icons](https://github.com/tabler/tabler-icons) 3.58.0. 5,579 outline icons on a 24 px grid, drawn as strokes, so stroke weight is a setting.
- [Phosphor Icons](https://github.com/phosphor-icons/core) 2.1.1. 1,512 icons in six weights on a 256 px grid, drawn as filled shapes.

The launcher picks an icon for each app in this order, and the first hit wins.

1. Override. Your choice for that package in `icons.overrides`.
2. Role. A short table maps a role (notes, reader, gallery and so on) to an icon in each set. An app gets its role from its package name, from the standard categories it declares to Android, or from its label.
3. Brand. Tabler `brand-*` and Phosphor `*-logo` icons, for apps named after a brand the set draws.
4. Name. The label, or its singular, is an icon name.
5. Tag. The label is one of an icon's search tags. The icon listing that tag earliest wins.
6. Monogram. Two letters in a block when nothing matched.

`tools/match_icons.py` is a working prototype of that order. The Icons sheet shows its result for 20 sample apps in both sets.

Other treatments on the Icons sheet, for apps you would rather not map: the app's own colour icon, greyscale, one-bit threshold, the Android 13 themed monochrome layer where an app ships one (`AdaptiveIconDrawable.getMonochrome()`), a wordmark, or your own label.

## Clock and battery

Both sit in the header beside the date. On A and B the time sits on one row with the battery under it (`status.layout: stacked`), and the rows of the small date block are set by `status.date_rows`. On the device the clock can listen for the system's minute tick and redraw only its own rectangle with a fast partial update, which avoids a full-page flash. `status.clock_update` can slow that to every five minutes or to wake only.

## Device notes: Boox Note Air6 C

Specifications from the maker's listing: 10.3 inch Kaleido 3 panel, 1860 x 2480 at 300 ppi in black and white, 150 ppi in colour, Android 16. The colour system the owner supplied on 16 Dec 2026 gives the panel as E Ink Kaleido 3 on Carta 1200, with 4,096 colours.

In the app since 16 Dec 2026 (`eink/Onyx.kt`), each call copied from Onyx's demo app and not yet run on the tablet:

- Clean: `EpdController.repaintEveryThing(UpdateMode.GC)`, from `EpdDemoActivity`.
- Refresh mode: `Device.currentDevice().getAppScopeRefreshMode()` and `setAppScopeRefreshMode(UpdateOption)`, from `RefreshModeDemoActivity`. The options are `NORMAL`, `FAST_QUALITY`, `REGAL`, `FAST` and `FAST_X`, and they apply to this app only.
- Light: `BrightnessController.getBrightnessType` and `getBrightnessProvider`, then `isLightOn` and `toggle` on each part of the light, from `FrontLightFactory` and its light models.
- The SDK is `com.onyx.android.sdk:onyxsdk-device:1.3.7` (6 Nov 2026) from `http://repo.boox.com/repository/maven-public/`. It reflects on Boox's additions to Android, so the app calls `HiddenApiBypass.addHiddenApiExemptions("")` at start, as the demo does. The demo's README names older versions than its own build file; the build file and the server are the ones to trust.
- `applyApplicationFastMode`, listed below from the docs, is not in `EpdController` 1.3.7.

From the Onyx SDK documentation. Apart from the calls above, none of this is in the app. What has been measured on the device is under "Measured on the device" below.

- Update modes per view: `DU`, `DU_QUALITY`, `GU`, `GC`, `ANIMATION`, `ANIMATION_QUALITY`, `REGAL`, `REGAL_D`. `GU_FAST` and `GC_4` are marked deprecated.
- `EpdController.setViewDefaultUpdateMode(view, UpdateMode.GU)` sets a view's mode. `EpdController.invalidate(view, UpdateMode.GC)` forces one full refresh, which suits a Clean button.
- `EpdController.applyApplicationFastMode(...)` switches an app into and out of fast mode. `setWebViewContrastOptimize(webView, true)` raises contrast in a web view, relevant to a live Mux pane.
- `FrontLightController` reads and sets the front light.
- The pen SDK (`TouchHelper`, `RawInputCallback`) gives low-latency raw drawing on a view. That would allow a small scratch strip on the home page. It is not drawn on the canvas.
- Gradle: `com.onyx.android.sdk:onyxsdk-device` and `onyxsdk-pen`, from the Boox Maven repository. The docs disagree on the current pen version, so check before pinning one.

From reviews and Boox pages, taken from search summaries because the pages themselves could not be opened from the build environment. Treat these as leads to confirm on the tablet.

- System refresh modes on the Air6 C are reported as Regal, Speed and a newer Smooth. Other Boox material names HD, Balanced, Fast and Ultrafast.
- E Ink Center offers dark colour enhancement and a light colour filter, and lets a per-app mode override the system mode.
- Per-app optimisation covers DPI, refresh frequency, contrast enhancement, image smoothing, dark colour enhancement and text boldness.

Sources

- [Onyx Android demo and SDK docs](https://github.com/onyx-intl/OnyxAndroidDemo), in particular [EPD screen update](https://github.com/onyx-intl/OnyxAndroidDemo/blob/master/doc/EPD-Screen-Update.md), [EPD update mode](https://github.com/onyx-intl/OnyxAndroidDemo/blob/master/doc/EPD-Update-Mode.md), [EpdController](https://github.com/onyx-intl/OnyxAndroidDemo/blob/master/doc/EpdController.md) and [Onyx pen SDK](https://github.com/onyx-intl/OnyxAndroidDemo/blob/master/doc/Onyx-Pen-SDK.md)
- [Boox Note Air6 C product page](https://shop.boox.com/products/noteair6c)
- [Notebookcheck hands-on review](https://www.notebookcheck.net/Boox-Note-Air6-C-hands-on-review-Colorful-ePaper-tablet-with-Android-multitasking.1447785.0.html)
- [MakeUseOf review](https://www.makeuseof.com/boox-note-air-6c-review/)
- [eWritable: Boox Note Air6 C](https://ewritable.net/brands/boox/tablets/boox-note-air6-c/) and [Boox firmware 4.2](https://ewritable.net/brands/boox/firmware/4-2/)

## Mux integration

Mux is a separate web app kept in its own repository. This folder names its modules only in general terms and holds no address for it. `mux.url` in `config.yaml` is a placeholder.

As built (16 Dec 2026). The launcher reads the task lists Mux already serves as JSON, and changes nothing in Mux. Mux's own Diary, Notes and Reviews modules were not built yet; the screens switch to them when they are. Mux's Today module was built after, and on 16 Dec 2026 the Day, Tomorrow and week widgets switched to it: its day route gives today's timed and any-time entries with their state (to do, now, done, missed) and whether the day has been ended, and its coming route gives the following days that have something due or planned. The Day widget puts the tablet's calendar and Mux's entries in one time order and drops a calendar event with the same title and start as a Mux entry, since Mux can read the same calendar. The week widget shows Mux's coming days as Coming. Ticking still goes through the task routes, not Today's. Mux has no API tokens: the launcher signs in once with Mux's own form (one attempt per tap, since three wrong passwords lock the account) and keeps only the session cookie, which lasts 90 days and renews with use. The address, the routes, the form's field names, the cookie name and any access token live in `mux.local.yaml` in the app's private folder on the tablet, never in this repo. An access gateway stands in front of Mux and lets some networks through and not others: the tablet on its own is stopped. With the Cloudflare VPN app on and connected, the tablet gets through (16 Dec 2026); without it, the launcher needs a service token, sent as two headers. Test what the tablet sees with `curl` from `adb shell`, not from a computer. `scripts/mux.local.example.yaml` shows its shape and `scripts/push-mux-local.sh` puts it on the tablet. The last copy of every list is saved, so the widgets work offline and show when they last synced. The tick box on a task row closes the task in Mux with the resolution "done", and a second tap reopens it; both routes are in `mux.local.yaml` under `actions`. Mux refuses to close an item that needs a note or a file as proof, and the launcher then says to close it in μx. Projects, goals and milestones are not ticked from the launcher (`mux.no_tick_kinds`), so a mis-tap cannot close a container.

Screens as built, decided by the owner on 16 Dec 2026:

- The rail has four places: Home, Today, Tasks and Diary.
- Tasks: the Mux lists Tasks, Waiting, Someday, Projects and Duties, each paged by tapping its strip.
- Today: Day (the tablet's calendar for today with the tasks picked or due today), Duties, Tasks and Overdue, then a Plan view of Tomorrow, This week and Unscheduled (and Someday in landscape). Inbox, Habits and Focus from the C3 board have no source yet and are left off.
- Diary: the handwritten diary on the left and the week's calendar events on the right, in place of the Review view. A diary page is one Boox notebook per day, found by its name, which `diary.notebook_pattern` in `config.yaml` sets ("Diary 2026-12-16" by default). Today's page shows that notebook's thumbnail, and Write opens it or makes it. The month marks the days that have a page, and Entries lists this month's pages.
- Writing the diary on the Diary screen (17 Dec 2026, `diary.write_in: launcher`, built and not yet run on the tablet). Today's page is a surface the pen writes on, in place of the thumbnail. It uses `TouchHelper` from Onyx's pen SDK (`onyxsdk-pen` 1.5.9), copied from the pen demo: the tablet draws the line under the pen itself and hands the app each finished stroke. If `TouchHelper` cannot be opened, the page draws from Android's ordinary stylus events, which is slower. Under the page are Undo, Clear (two taps), Today and Notes; the pen's eraser end takes whole strokes. There is one page a day. A tap on a day in the month, or on an Entries row, shows that day's page, or opens it in Notes if it was written there.
  - The pages are the launcher's own files, one a day (`2026-12-17.ink`, plain text: a size line, then one line of points for each stroke), in the app's folder on the tablet's storage (`Android/data/com.tifunction.xo.muxlauncher/files/diary`). Boox Notes cannot open them, they are not searched or recognised as text, and they are not synced or backed up. Removing the app removes them; installing over it does not. Nothing outside Notes can write a Notes notebook, so a page is written either here or there. `write_in: notes` brings back the earlier screen.
  - The pen SDK needs `onyxsdk-base`, which brings about twenty libraries (RxJava, Retrofit, MMKV, data binding and others) and nearly doubles the debug APK, from 30 MB to 53 MB. Its manifest asks for five more permissions, which the launcher's manifest removes. `mmkv` 1.0.19 is only on Boox's HTTP server, so `settings.gradle.kts` allows that one module from it. `easypermissions` is left out, since it drags in the old support libraries, which clash with AndroidX. Three of the libraries ship their own copy of `libc++_shared.so` and the build keeps the first, as the demo's build does (demo issue 144 is about this).
  - Demo issue 145 (13 Dec 2026, Note Air6 C, firmware 4.3.1) is about a class in the firmware that cannot load its native library. It says the library the SDK itself uses is on the tablet, so it is not a reason to expect `TouchHelper` to fail.
  - To check on the tablet: that the pen writes without lag, that the line the tablet draws and the line redrawn afterwards match, that the rest of the screen (clock, buttons, rail) still updates while the page is up, since raw drawing holds the screen still, that Undo and Clear show at once, and that a page written in one orientation reads properly in the other.
- Calendar events come from the Android calendar provider (`READ_CALENDAR`, asked once).

- Panels (concept A). Mux exposes one small read-only summary: today's events, tasks due, inbox count, and a capture endpoint. The launcher caches the last copy and shows when it synced.
- Live pane (concept B). The launcher hosts the Mux web app in a web view beside the native pane.
- Mux as home (concept C). The launcher is a thin shell around the Mux Home canvas and injects device widgets.

## Parked

- Bringing the GLM app into the launcher in some form. Noted, with no design yet.
- A raw-drawing scratch strip on the home page.

## Measured on the device

Checked with adb on 14 Dec 2026. Firmware 4.3.1 (built 16 Oct 2026), Android 16, SDK 36. The build fingerprint still names an Android 13 base.

### Screen

- 1860 x 2480 pixels at density 300, so an app sees 992 x 1323 dp, with a smallest width of 992 dp. This confirms the artboard size. The panel itself measures about 319 dpi, but Android lays out at 300.
- The system font scale is set to 0.7. Text sized in `sp` is drawn at 70 % of its size, so the type roles in `type.yaml` need to be sized in `dp`, or divided by the font scale, to keep the sizes on the boards.
- The Boox taskbar along the bottom is 126 px (67 dp) tall.

### Default Home app

- The Home app is the standard Android role `android.app.role.HOME`. Its holder is the Boox launcher, `com.onyx`. The standard Android screen for choosing the Home app is present.
- Test: a third-party launcher already on the tablet was made the role holder, and the Home key then opened it. It kept the role through sleep and wake. The role was then given back to `com.onyx`.
- The launcher therefore needs only the usual `HOME` and `DEFAULT` intent categories. No workaround was needed on this firmware.
- Not tested: whether the choice survives a reboot, whether the Home button on the Boox taskbar follows it (only the standard Home key was sent), and making the choice by hand in Settings.

```bash
adb shell cmd role get-role-holders android.app.role.HOME
adb shell cmd role add-role-holder android.app.role.HOME <package>
```

### Boox Notes app

Package `com.onyx.android.note`, version 46313, a system app. Boox publishes no documentation for it. What follows was read from the app's manifest and code, then tried with adb. Any Notes update can change it.

- The app has no app-drawer entry. It opens from the Notes tab of the Boox home screen. Its library screen cannot be opened from another app.
- On Android 11 and later the launcher needs `<queries><package android:name="com.onyx.android.note" /></queries>` in its manifest to see the app.

List notebooks. The app shares its notebook table through a content provider with no permission:

```
content://com.onyx.android.sdk.note.ContentProvider/NoteModel
```

| Column | What it held on the device |
|---|---|
| `uniqueId` | The notebook's ID, 32 hex characters. Used to open it. |
| `parentUniqueId` | The folder's ID. `NULL` for a notebook in the root folder. |
| `title` | The name shown in Notes. |
| `type` | 1 for every notebook. No folders existed, so a folder's row was not seen. |
| `pageCount` | The number of pages. |
| `createdAt`, `updatedAt` | Milliseconds since 1970. |
| `status` | 1 in use, 0 in the recycle bin, 2 deleted for good (`FolderStatus`). The library shows only 1. |
| `favorite` | 1 for a favourite, 0 otherwise (`NoteFavoriteMode`). The library's Favourites view lists 1 across every folder. |
| `thumbnailRes` | A custom cover, if one was chosen. Empty means the library uses its cached page image. |

`type` is 0 for a folder and 1 for a notebook. A row in the root folder has `parentUniqueId` NULL. The library sorts by `updatedAt`, newest first, by default. These values were read from the Notes code on 16 Dec 2026 and the launcher reads the table from its own process.

Thumbnails. The library's page images are PNG files under `/sdcard/.noteCache/thumbnail/`, one per notebook, named by `uniqueId`. Another app reads them through the same provider, read-only: `content://com.onyx.android.sdk.note.ContentProvider/NoteThumbnail/<uniqueId>` (`NoteShapeDatabaseContentProvider.openFile`). The launcher's tiles use it.

Daily memo. The PNG files under `/sdcard/note/memo/<yyyyMMdd>/` come from the Boox calendar's daily memo in `com.onyx.mail`, not from Notes. Not used.

Open a notebook. Start the activity by its component name and pass the notebook's `uniqueId`:

| Part | Value |
|---|---|
| Component | `com.onyx.android.note/.note.ui.OpenNoteByDocIdActivity` |
| `note_document_id` | String, the notebook's `uniqueId`. Required. |
| `note_title` | String. Optional. |
| `position` | Integer. Optional. |

In the code, `OpenNoteIntentsKt.noteDocIdFromIntent` reads the ID, and the app's own `RouterUtils` opens notes the same way. On the tablet a notebook opened in the editor with its pages unchanged.

Create a notebook. Start the editor by its component name with a JSON description of the new notebook:

| Part | Value |
|---|---|
| Component | `com.onyx.android.note/.note.ui.ScribbleActivity` |
| `OPEN_NOTE_BEAN` | String, JSON: `{"title":"<name>","create":true}`, with `"parentUniqueId":"<folder id>"` added to place it in a folder |
| `CREATE_NOTE_INTENT_ID` | String, any new random ID |

This copies the app's own `StartNewNoteAction` and `RouterUtils.createNoteActivity`. The JSON is read with fastjson, so the keys are the bean's public field and setter names. On the tablet, the request opened the Notes app's own new notebook screen with the name already filled in, and with Page layout, a template picker, and Create and Cancel buttons. Pressing Create made the notebook in the root folder with the given title. Notes gave it its own `uniqueId` and opened it in the editor.

So the launcher can choose the name and the folder. The template and the page layout are chosen on the Notes screen, which costs one tap. The bean also has fields for background, page size and scene (`setBkGroundRes`, `setPageRect`, `setActiveScene`). Whether they set the type and template, or skip that screen, has not been read or tested.

Quick note. The action `com.onyx.intent.action.QUICK_NOTE` starts `CreateQuickNoteActivity`. Its code saves any open notebook and builds the new title itself, from a prefix and the folder. It was not run.

### Calendar, tasks and reminders

- Calendar. The standard Android calendar provider (`CalendarContract`) holds the owner's Google calendars, kept in sync by the Google account. A launcher reads it with the `READ_CALENDAR` permission. It reads the local copy, so it works without a network. This suits the Day widget.
- Tasks and reminders. The tablet has no Boox task or reminder app, and no provider for either. The Boox clock app has alarms and timers only.
- Google Tasks and Google Calendar reminders are not in the calendar provider. The one route found is the Google Tasks web API, which needs a sign-in and the network. Keep reminders were not checked.

## Open questions to settle on the device

1. Default Home app: settled. See "Measured on the device". Still to check: after a reboot, and with the Home button on the Boox taskbar.
2. Boox Notes: settled for listing, opening, creating, the recycle bin, folders, favourites and thumbnails. See "Measured on the device". Still to find out: whether the bean can set the type and template.
3. Which refresh modes the SDK accepts on this model, and how Regal behaves on a page with thumbnails.
4. Whether a minute clock drawn with a partial update leaves visible ghosting between full refreshes.
5. How the muted Kaleido colour renders the red and blue accents at rule weight.
6. Whether text in carbon ink (#191919) reads as black on the panel, and how a grey looks with its tint kept (`tint_greys: true`).

## C3: the cell grid

C2 cut the screen into three or five column units, which left little room to give a widget with long titles more width. C3 replaces the units with one grid of square cells.

- One cell is 31 device pixels, 16.53 dp (the panel is density 300, so 1 dp is 1.875 pixels). The panel is 1860 x 2480 pixels, so the grid is exactly 60 x 80 cells in portrait and 80 x 60 in landscape, and a component keeps its size in cells when the tablet turns. The artboards draw the cell at 16.5 px and leave the spare 2 x 3 px as padding.
- Every component is placed by column, row, width and height in cells. In the generator that is `at(column, row, width, height)`.
- Strokes are drawn inside the cells a component takes. A widget has no stroke of its own on top, each row carries its top stroke inside its two cells, and the bottom stroke sits over the last row. A widget of a strip and n rows is exactly 2 + 2n cells tall.
- A list row and a widget strip are 2 cells tall (33 dp), and widgets stack with no cells between them, so rows meet the same lines in every widget on the screen. A tall widget can stand beside two short ones and still line up.
- Column gutters are 1 cell. The rule between two views stands in a gutter cell.
- Each board has a Grid tweak that draws the cells over the screen. The component sheet has it on.
- The Boox taskbar covers the bottom 126 px of the screen, which is 4 rows. The app puts the grid above it, so on the tablet the grid is 75 rows tall in portrait and 55 in landscape, not 80 and 60. The header and rail fit. The widget rows on the boards (rows 12 to 79 in portrait, 10 to 59 in landscape) do not, and are still to be fitted to the shorter grid.

Fixed rows:

| Part | Portrait rows | Landscape rows |
|---|---|---|
| Clear for the system bar | 1 to 2 | 1 to 2 |
| Identity block (logo, date, clock) | 3 to 5 | 3 to 5 |
| Search, add field, button group | 7 to 8 | 4 to 5 |
| Header rule | 9 | 6 |
| View titles | 10 to 11 | 8 to 9 |
| Widgets | 12 to 79, 34 rows | 10 to 59, 25 rows |
| Rail | columns 58 to 60 | columns 78 to 80 |

Component sizes, width x height in cells:

| Component | Size |
|---|---|
| Rail button | 3 x 3 |
| New note button | 3 x 5 |
| Rail page count | 3 x 2 |
| Button, field, tab | any width x 2 |
| Arrow button | 2 x 2 |
| Tick box, inline icon | 1 x 1 |
| Rail and app icon | 1.5 x 1.5, centred in its button or row |
| View title | any width x 2 |
| Widget | any width x (2 + 2 per row) |
| Calendar | 14 wide, so a day is 2 x 2 |
| Notebook tile | 6 x 10: thumbnail 6 x 8 (3:4), caption 6 x 2 |
| App row | any width x 2 |
| App group | any width x (2 + 2 per app): title row, then app rows |
| New notebook group | 20 x 2: New, Pen, Text, Infinite, Quick with shared strokes |
| Identity block | 3 tall. In portrait the clock's rule stands on a column edge chosen per screen |
| Header rule | any width x 1 |

What changed against C2:

- Widget widths follow their content. Tasks is 17 to 20 cells wide and Day 13 to 14, where both were one unit before. No title is cut on any C3 screen. Diary excerpts in the Entries widget still end in an ellipsis when long, by design.
- Rows per column went from 26 to 34 strips and rows in portrait, and from 20 to 25 in landscape.
- The header controls sit over body columns: search, the add field and one button group (Add, Timer, Edit canvas) with shared strokes.
- View pagers are plain arrow buttons with no box, so nothing boxed touches the widget strip under them.
- Rail buttons are squares of 3 x 3 cells with a 1.5 cell icon.
- Today and plan in portrait shows widgets of three widths in one view: 14 and 20 over a band of three at 11.
- Home in landscape gained a Device panel under the apps (sample), and shows 12 notebooks per page with larger thumbnails.
- These boards have no chrome scale tweak, since the cell fixes every size. Text scale still applies.

### Rules: five kinds of line (17 Dec 2026)

The owner asked on 17 Dec 2026 for the rail's strokes and the upright rule between two views to go, and for lines that vary in weight and type, used the same way everywhere. Until then every line was one solid stroke of 4 device pixels, so a full screen of empty widget rows read as a wall of bars.

The rule the app follows: the weight says how much a line holds together, and the line type says what it stands for. A component never picks a width or a dash of its own. It asks for one of five kinds, and `config.yaml` (`launcher.rules`) says how each looks.

| Kind | Line | Width | Stands for | Where |
|---|---|---|---|---|
| `group` | solid | 6 px | the start of a group in a list with no box | the Boox, Apps and System titles |
| `frame` | solid | 4 px | the edge of a box or a control | widgets, thumbnails, tabs, the New group, fields, the rail menu, tick boxes |
| `row` | solid | 2 px | a row that holds something | widget rows, app rows, search results, rail menu rows |
| `empty` | round dots, one every half cell | 4 px | a row with nothing in it | the blank rows of every widget |
| `part` | dashes, one every half cell | 2 px | a division inside one box or control | between the New group's buttons, the weeks of the month, over the tools under the diary page |

Widths are in device pixels, which settles the old question of 2 dp or 2 device pixels: the frame stays at the 4 px it was drawn at, and a row is 2 px, the least the panel shows well.

What it draws on:

- Tables in print use a heavy rule to open a table and a light one inside it, and no upright rules at all. The same order is used here: group, frame, row.
- Interface guides ask for fewer borders: where space or a filled block already parts two things, a line between them is noise. That is why the rail has no strokes (the clear space between its two groups and the black selected button do the work) and why no rule stands between two views (the widgets' own frames mark the edge).
- A line type should carry one meaning. Dashes for a boundary that is softer than a frame, and dots for a place where something can go, are how planners and forms use them. Half a cell between dots lines the dots of every row up under each other, as on Japanese dotted paper.

The rail's first button stands level with the widgets' black strips, two rows under the header. That leaves landscape room for exactly the seven top buttons it has, with no clear cell between them and Home. An eighth would not fit.

Where the rail starts is a setting, `launcher.rail.start` (17 Dec 2026), because the owner wanted to compare two ways of lining up the top right of a screen:

| Value | Rail's first button | View title on the first row |
| --- | --- | --- |
| `strips` (default) | Level with the widgets' black strips, two rows under the title | Runs on over the rail to the screen's right edge, so its words end flush with the rail and the header |
| `title` | One row higher, its top level with the title's text | Ends one cell before the rail |

With `title` the rail gains a row, so landscape has one clear cell under the top buttons. The rail starts on a whole cell, so its top sits about 8 device pixels under the top of the title's capitals.

Not done: the boards still draw the old strokes; the header keeps its own (`header.frame_stroke`, and its light rules at the frame's width).

### Rail menus and shortcuts (17 Dec 2026)

The owner took Tune, Light and Clean off the rail (Tune and Clean are on the Boox toolbar) and asked for menus, a Calendar memo button, Claude and Duet, and buttons for wireless debugging, Shizuku and the NaviBall.

The top of the rail is now a list in `config.yaml` (`launcher.rail.top`). An entry is a menu or a shortcut.

- A shortcut (`launcher.shortcuts`) is one thing to do: open an app or one of its screens, open a link in an app, run one of an app's own shortcuts, open an Android settings screen, send an action to an app, flip a switch another app owns, turn an Android global setting on or off, set a front light preset, set the refresh mode, or open a launcher screen. The comment above `shortcuts` in `config.yaml` lists the kinds.
- A menu (`launcher.rail.menus`) is an icon and a list of shortcuts. A tap on its button opens the list beside the rail, level with the button; a tap on a row runs it and closes the list; a tap anywhere else, or Back, closes it. The owner chose the look from five mock-ups on 17 Dec 2026 (number 4, without its dashed lines and with a dot in place of the tick): an ink panel 14 cells wide with paper words in the Menu role (22 dp, weight 500), a grey title in capitals over a grey row rule (`text.yaml` `rail_menu_titles`, `rail.menu_title_colour`), rows 3 cells tall with no rule between them, and the row that is on (a switch, the refresh mode in use, Off while the light is off) drawn on paper, inset a quarter cell, with a dot at its right (`shortcuts.on_mark`). Before this the panel was paper with black rows and a rule under each.
- Words are in `text.yaml` under `rail_menus` and `shortcuts`. Loading stops on a menu row that is not a shortcut, a kind the app does not have, a missing word or a missing icon.

As shipped: Light (Bright, Soft, Custom, Off), Refresh (the five modes; the button shows the one in use), Memo, Claude (open, New chat, Artifacts, Code, Usage), Duet (open, Text Claude, Talk to Claude), Apps (Pinned apps, All apps) and Tools (Wireless debugging, Start Shizuku, Open Shizuku, NaviBall, Developer options). The apps screen has a Pinned tab.

Where each value came from. None was guessed; each was read on the tablet on 17 Dec 2026 and can change with an update.

| Shortcut | Read from |
|---|---|
| Calendar memo | The launcher activity of the Boox calendar app, `com.onyx.mail`. |
| Claude links | The paths the Claude app's manifest says it opens: `/new`, `/artifacts`, `/code`, `/settings/usage`. Neither Claude nor Duet lets another app list chats. |
| Duet's Text Claude and Talk to Claude | The app's own shortcut ids (`dumpsys shortcut`). Android opens these only for the Home app, so until the launcher holds that role they open Duet. |
| NaviBall | An exported receiver of `com.onyx.floatingbutton` with the actions `enable` and `disable`; its state is the global setting `floating_button_status_key`. Tried with `adb`: both work. |
| Start Shizuku | An exported receiver of the Shizuku app with a start action. Not tried. |
| Wireless debugging | The global setting `adb_wifi_enabled`. Writing it needs `WRITE_SECURE_SETTINGS`, granted once with `make grant-secure-settings`. Without the grant the row opens Developer options. |
| Developer options | Android's documented settings action. |

Front light. Bright and Soft are the launcher's own presets (`eink.front_light.presets`, a brightness and a warmth from 0 to 100), set through the SDK's `setIndex` and `getMaxIndex`, read from the SDK's classes. They are not the values behind Bright and Soft in the Boox control centre, which the SDK does not expose. Custom turns the light on at what the tablet last had.

Not built: the EinkWise panel's own choices (HD, Speed, Smooth, the colour modes, high contrast). The SDK lets an app set its own refresh mode, which the Refresh menu does; how those five modes line up with HD, Speed and Smooth is not known, and no way to open or drive EinkWise from another app has been found yet. A screen that lists every app's openable activities, as Activity Launcher does, is not built either: a shortcut to one is added by hand in `config.yaml`.

### Dashboards and the widget look (22 Dec 2026)

The owner asked for dashboards built on the tablet from widgets, for the components of the "Boox launcher header banner directions" canvas (headers A, B and C; the day timelines of the E boards; the D dashboards), for the existing screens as resizable widgets, and for each widget to have its own border, header, divider lines, line thickness and margins. Answers of 22 Dec: edit on the tablet; Home becomes a dashboard and more dashboards are on the rail (Boards); immersive means both hiding the system bars and letting a dashboard hide the header and rail.

- A dashboard is a set of placements: a widget's kind, its top left cell and its size in cells, counted from the dashboard's own top left, so it keeps its shape when the header is hidden. Portrait and landscape are laid out apart. Widgets take whole cells, stay inside the area and never overlap; a widget has a smallest size (`launcher.dashboard.widgets`).
- Home starts as the Home drawn before (`HomeBody`), as widgets, so turning it into a dashboard changes nothing on the screen until the owner edits it. "Start again from the first Home" brings that back.
- The widget look replaces the rule that a component never picks its own line. A component still asks for a kind of line by what it stands for, and the default look (`launcher.dashboard.style`) names those kinds, so nothing changes until the owner changes a widget. On a dashboard the owner may then change, per widget: the border (shown or hidden, solid, dashed or dotted, 2 to 8 pixels), the header (black strip, open title over a rule, or none, and its title), the row lines and the empty rows (each the same three choices), the margin between the border and the ends of the lines (`insets`, in cells: 0 runs them to the border), and the padding of the words. A line is never thinner than 2 pixels.
- Editing: press and hold an empty cell, Edit on the Boards title, or Edit dashboard in the New menu. Only an outline follows the pen while a widget is moved or resized, so the panel redraws a frame and not the widgets; the widget moves when the pen lifts, and only where it fits. Nothing animates.
- Whole pages as widgets (Today, Tasks, Diary) are laid out inside the widget's cells as on their own screen; a widget at least `page_wide` cells wide takes the landscape layout.
- The header banners draw at their 1x form up to 7 cells tall and their 3x form from 8. The day timeline draws the E boards' forms (lines, stack, hours, day line, dial, diagonal, winding) in either direction where a direction applies; its hours and which entries go on which line are under `launcher.dashboard.timeline`.

### Full screen (22 Dec 2026)

`launcher.immersive.system_bars`, on by default, hides the status bar and the Boox taskbar with the platform's insets controller; a swipe in from the edge shows them for a moment over the screen. The grid then has every row: 80 in portrait and 60 in landscape, with no rows kept clear at the top. With the bars shown the rail in landscape no longer has room for the Boards button.

### The D boards as dashboards (22 Dec 2026)

The eight D boards are preset dashboards, full screen (`chrome: none`) and laid out on the whole grid: 60 x 80 cells in portrait and 80 x 60 in landscape. One board pixel is taken as one dp, so a board's 31 px cell is one cell. The presets are written in Kotlin (`dashboard/BoardPresets.kt`), as Home's is, because they are layouts and not settings; a unit test checks that every widget fits, keeps its smallest size and overlaps no other. The Boox system bar strip at the foot of each board is not part of the dashboard.

- Each preset is added to Boards once. A preset the owner deletes is not added again; "Start again from the preset" puts back the preset's layout for the orientation on screen.
- The D boards' parts are widgets that any dashboard can use: Clock (Pill form), Date (Long and Short forms), Capture, Status, Tasks due, Waiting, Important dates, Habits, Routine, Control wheel, Notebooks strip, Panel, and the day timeline in its E0 and E1 forms, whose line heads are pills with counts.
- The black column of D4 is the Tone option, which every widget has: on ink, a widget draws paper on ink, one cell in from its edges when it is wide enough. A blank Panel fills the gaps, since widgets may not overlap.
- The control wheel's buttons are set in `config.yaml` under `launcher.dashboard.wheel`: `ring` (clockwise from `start_angle`), `bar` (the diagonal) and `ends` (the two larger buttons). A slot is a screen, a rail menu, a shortcut, one of back, next, page, new or chrome, or empty. A dashboard with a wheel has no corner arrow; the wheel's Chrome button shows the header and rail. A menu opened from the wheel stands beside the button.
- The μx widgets read lists by key (`launcher.dashboard.lists`) and the check-ins from the `checkins` routes of `mux.local.yaml`. With no data a widget says so in words from `text.yaml`; it never shows sample content.

### Background patterns (22 Dec 2026)

The owner asked for μx's background patterns in the launcher, the simple kinds only. μx draws faint SVG patterns with the GeoPattern library, chosen per canvas and per widget (a "backdrop": kind, colour, strength).

Where they go, all off until the owner picks one:

- A dashboard's background: the Dashboard panel of the dashboard editor. It shows between the widgets only; each widget stands on paper, so no background runs under words.
- A widget's backdrop and its header: the Pattern tab of the widget panel, with "Pattern on: Widget or Header". A pattern on the black strip takes a lighter default colour (`colour_on_ink`), since a dark one would not show on the ink.
- Each choice is the kind (a grid of small framed previews, paged if they do not fit), the colour (every swatch of the colour system), the strength and the spacing (cells from one sign or line to the next), and for lines the direction. It is stored with the dashboard (`background`) or with the widget's look (`style.backdrop`, `style.headerPattern`) in `dashboards.json`.

The kinds. Eight are GeoPattern's (`lib/pattern.js` of GeoPattern 1.2.3, MIT licence, copyright 2014 Jason Long and Brandon Mills, https://github.com/btmills/geopattern); the shapes, their proportions and their lattice are ported from its code. Lines and dots are the launcher's own. Left out as too busy: plaid, tessellation, mosaic squares, nested squares, overlapping circles, overlapping rings, concentric circles and octagons.

| Kind | GeoPattern function | Drawn as |
|---|---|---|
| Plus signs (`plusSigns`) | `geoPlusSigns` | GeoPattern's plus (arms a third of its width) on its lattice, at 0.4 of its size, filled |
| Crosses (`xes`) | `geoXes` | The same plus turned an eighth, on GeoPattern's lattice, at 0.4 of its size, filled |
| Sine waves (`sineWaves`) | `geoSineWaves` | GeoPattern's curve as a 2 px line, a period of 8 gaps |
| Hexagons | `geoHexagons` | The edges of GeoPattern's honeycomb |
| Triangles | `geoTriangles` | The edges of GeoPattern's rows of triangles |
| Squares | `geoSquares` | The edges: a grid, on the cell grid at whole cells |
| Diamonds | `geoDiamonds` | The edges: two sets of diagonal lines |
| Chevrons | `geoChevrons` | The zigzag edges between rows of chevrons |
| Lines | (the launcher's) | Parallel lines across, down, rising or falling |
| Dots | (the launcher's) | A dot at every crossing of a square grid, as on dotted paper |

Made for e-ink: GeoPattern gives each of its 36 shapes its own fill (light or dark) and opacity from a hash, a patchwork that on the panel would be a noise of greys under the words. Here every shape is one ink, the chosen swatch, at one strength. GeoPattern's tiled kinds fit edge to edge, so one fill would be a flat grey: they are drawn by their edges, which GeoPattern also strokes. Its plus signs and crosses overlap their neighbours, so they are drawn smaller to stand apart. Two levels of ink were considered and not used: alternating fills would put a checkerboard of greys under the words.

How it is drawn: one repeat of the pattern is drawn once into a small picture of whole pixels, without anti-aliasing so the copies meet with no seam, and a `ShaderBrush` repeats it over the area at the chosen strength. Every line is `patterns.line_px` (2 px, the panel's least) wide. A pattern behind words (a widget's backdrop and its header) is never drawn stronger than `patterns.text_cap` (0.4), and the panel offers no step above it there.

Settings are under `launcher.patterns` in `config.yaml`; words under `patterns` in `text.yaml`. The geometry is `pattern/Pattern.kt` (tested), the look `pattern/PatternLook.kt`, the drawing `ui/pattern/PatternDraw.kt`, the panels and where patterns are laid `ui/dashboard/DashboardPatterns.kt`.

### Logo editor (22 Dec 2026)

Ported from μx's logo editor, for editing the logo on the tablet. Edit the logo on the Tools menu opens it over the whole screen. The geometry and the checks are μx's; the words are in `text.yaml` under `logo_editor`, the limits in `config.yaml` under `launcher.logo_editor`.

- **Versions.** The identity is built from the code and `type.yaml` (its micro sign is thickened by `logo.mu_weight`, as the header always drew it) and is never stored. The owner's versions are kept in `logo.json` in the app's folder, with the id of the live one. The identity and the live version are locked: Duplicate makes a copy to change. Make live runs the checks first: any stop refuses, warnings ask. Back to the identity makes the identity live and keeps the versions.
- **The model.** Three designs, Light, Dark and One colour, each a tile, a background, the x and the micro sign. One colour follows Light unless it is turned into a design of its own. The x is three parts of points on the 64 unit grid, each point with a corner radius: the through line (open, stroked 15.4 wide with round ends in the identity) and the two held lines (closed and filled). With the held lines kept a pair, the second is the first turned half a turn about (32, 32). Points stay on the grid and the through line must rise from bottom left to top right; a move that breaks either is refused.
- **Colours.** A colour is a logo role (through, held, micro sign, tile), a swatch from `launcher.colours`, or a colour read from an imported file. No colour wheel: the swatches are the launcher's colour system. Roles turn into colours by the ground the logo is drawn on and `type.yaml` `logo.colour`: with `ink`, the `logo.ink` swatch on paper and the paper on a black block; with `full`, the three identity colours on either. The tile role is the ground, so a tile in that role draws nothing in the header. The background is SVG; its colours are written as the swatches' `config.yaml` values and drawn through the palette, so they go grey with the rest when the panel shows no colour.
- **Which design the header draws.** Light on paper (the light header, banners A and B), Dark on a black block (the framed header's logo block, banner C), One colour whenever `eink.colour` is none. The header draws the logo without its tile unless the tile has a colour of its own, in the box x 0 to 56.5 and y 7.5 to 56.5 it always used (7.5 to 56.5 both ways without the micro sign, `logo.form: mark`), grown only when a design reaches more than a unit past it.
- **Checks** (μx's guards). Stops: a part with too few or too many points (2 to 32 for a line, 3 to 32 for a shape), a point off the grid or the micro sign far off it, a through line that does not rise, and a gap between the through line and a held line of `gap_stop` or less. Warnings: a gap under `gap_warn`, a through line more than `angle_warn` degrees off 45, the x reaching outside 7.5 to 56.5, a part under `contrast_mark` or the micro sign under `contrast_mu` against the tile (WCAG contrast ratio, opacity mixed in), and the micro sign within half a unit of the x. Light and Dark are always checked; One colour when it is its own design. With `logo.colour: full` the identity's lime through line on paper is under 3:1, so Light shows a contrast warning; the identity is still live, since the checks only stop a version going live.
- **Background.** SVG elements on the 64 grid, read and written by the launcher's own small reader (`logo/Svg.kt`), which knows only elements, attributes and text, so an imported file cannot fetch anything or expand entities. Only μx's allowed elements and attributes are kept; `style`, `class`, any `javascript:` value and any `url()` that does not point inside the file are dropped, and an id nothing uses is removed. An import larger than `import_max_kb` is refused, and its drawing is scaled to fit the grid and centred. Export writes the open design as an SVG in the stage's frame, every colour as drawn.
- **Joins.** Join, Cut out and Keep overlap use Android's own path engine, `Path.op`, and read the result back with `Path.getPathIterator`, which keeps curves; Skia's conics become cubic curves (handles `4w / (3 (1 + w))` of the way to the control point). The result is stored as SVG path data like any other shape, so a joined background exports and imports unchanged. Only filled outlines join; the result takes the lowest shape's paint and place.
- **On the panel.** Nothing scrolls and nothing animates. A drag shows the change as it goes and saves it, with one Undo step, when the pen lifts. Points snap to `snap`; the minus and plus buttons move by `nudge`, `size_step` or `percent_step`. Rows of buttons are 3 cells tall. A path drawn by hand keeps the points that matter (the Ramer-Douglas-Peucker thinning, `pen_tolerance`).

### App groups

Home lists apps in three groups: Boox (apps that ship with the tablet), Apps (installed by the owner) and System (settings, keyboards, launchers). A group is a title row with its name, a count and an arrow, followed by app rows. The title row opens the group in full. Landscape stacks the three groups in the apps column above the Device panel. Portrait puts Boox on the left and Apps over System on the right. Group rules, hand-picked members and rows per orientation are in `yaml/config.yaml` under `apps.groups`. App names on the boards are placeholders.

As built (16 Dec 2026). The launcher counts the apps opened from it and keeps the count in its own preferences; Android's usage figures would need a permission the owner grants by hand. `apps.sort_all` orders the All apps screen by name, by the last opened, or by the most opened. A group with more apps than its rows shows the apps `apps.group_order_when_cut` puts first: with `pinned`, the packages in `apps.pinned` in that order, then the most used; with `most_used`, the most used. A group that fits shows all its apps by name. `apps.group_layout: collapsed` shows only the group titles, each opening its group. `tabs` shows one group at a time: the tabs stand side by side over both columns in portrait and one to a row in landscape, and the chosen group's apps fill the space under them. Tapping the chosen tab again opens the whole group.

### New notebook and the taxonomy

Under the notebook tiles, a New group offers Pen, Text, Infinite and Quick. Pen, Text and Infinite open the New notebook screen with the type set. Quick skips naming and uses `quick_pattern`. The rail's Note button is unchanged.

The New notebook screen builds a name from four levels, one tap each: Area, Topic, Kind and Stamp. As built on 16 Dec 2026, the screen shows the type and template for information only, since Notes picks them on its own screen after the launcher hands over the name and folder. The notebook goes in the folder at Area / Topic if Notes has it, and in the root folder if not. The name field at the top updates as levels are picked. Below the levels are the type, template, folder and what happens after Create, then presets and recent names that fill every level in one tap, then the contents of the folder the notebook is saved in, sorted by name. Levels, entries, the pattern, date formats and presets are in `yaml/taxonomy.yaml`, and every entry there is a generic sample. As built, Recent names lists the last 12 names made on the screen, and a tap fills every level from one. With `allow_new_on_screen`, the Area, Topic and Kind lists each end in a New row: the name row becomes a field for the new entry, and Add keeps it and picks it. The app cannot write `taxonomy.yaml`, which ships inside it, so typed entries are kept on the tablet and listed after the file's entries; copy them into the file to keep them for good. New topic waits until an area is picked, since a topic belongs to an area. After create stays "open": the only route that creates a notebook opens the Notes screen.

Not settled: which notes app holds the notebooks. Boox publishes no API for the built-in Notes app, but its code shows routes to list, open and create notebooks from another app, and all three worked with adb (see "Measured on the device"). A new notebook can be given its name and folder. The type and template are still picked on the Notes app's own screen, one tap after the launcher hands over.

### Type: Roboto Flex, ten roles

Every C3 board is set in Roboto Flex. The earlier pages keep Oswald and Inter Tight as drawn.

Text on screen belongs to one of ten roles: Clock, Heading, Subheading, Title, Body, Meta, Label, Numeral, Menu and Button. Menu was added on 17 Dec 2026 for the rows of a rail menu and is not on the boards. A role carries a size, line height, tracking, capitals and a value for each of the thirteen axes (wght, wdth, opsz, GRAD, slnt, XTRA, XOPQ, YOPQ, YTLC, YTUC, YTAS, YTDE, YTFI). `yaml/type.yaml` holds all of it, with ranges and step sizes.

| Role | Size | wght | wdth | Used for |
|---|---|---|---|---|
| Clock | 31 | 700 | 100 | Header clock |
| Heading | 16 | 700 | 66 | View titles, capitals |
| Subheading | 12 | 650 | 74 | Widget strips, capitals |
| Title | 13 | 520 | 88 | Row titles, notebook and app names |
| Body | 13 | 420 | 88 | Running text, fields |
| Meta | 11 | 420 | 90 | Counts and dates in rows, with a taller lowercase (YTLC 530) |
| Label | 10 | 650 | 78 | Rail labels and tags, capitals |
| Numeral | 14 | 650 | 66 | Times, calendar days |
| Menu | 22 | 500 | 88 | Rows of a rail menu, paper on ink |
| Button | 12 | 620 | 88 | Buttons and tabs |

How the boards do it, as a guide for the app:

- Weight goes through `font-weight`. Optical size follows the font size. The other eleven axes go through `font-variation-settings`, which reads one custom property per axis, so a role is a handful of custom properties.
- Classes that already mean a role carry it (`.h3` is Subheading, `.lbl` is Heading, `.b3` is Button). Markup that sets its font inline gets a `ty-` class from `tag_roles()` in the generator when a board is written.
- In Compose the same thing is one `FontVariation.Settings` per role, built from `type.yaml`.

The Type screen (`C3-type.dc.html`, reached from Tune) lists the roles, shows every setting of the picked role with a bar for its place in the range and two step buttons, and previews every role under it. The logo is listed first as a drawn mark, since no axis changes it. Values move one step per tap, which suits the panel better than a slider that redraws while dragged.

Board tweaks under Type move groups of roles at once: Grade (all roles), Display weight and Display width (Clock, Heading, Subheading, Label, Numeral), Text weight and Text width (Title, Body, Meta, Button), and X height (YTLC for the text roles).

### Colour

The owner supplied a colour system for the Note Air6 C on 16 Dec 2026: twelve greys and eight muted accents, each with a name and a use. It is in `yaml/config.yaml` under `launcher.colours`. Every colour the app draws is one of these swatches, picked by name in a setting. The one exception is the logo drawn in the identity's three colours (`logo.colour: full`).

| Grey | Colour | L* | Drawn as | Use in the colour system |
|---|---|---|---|---|
| canvas_white | #FFFFFF | 100 | #FFFFFF | Page background and open negative space |
| paper_tint | #EAEFF4 | 94 | #EEEEEE | Subtle card backgrounds and alternating table rows |
| frost_slate | #DCE2EA | 90 | #E1E1E1 | Hover states, grouped headers and soft panel fills |
| mist_slate | #CDD5DF | 85 | #D4D4D4 | Dot grids, subtle fills and inactive containers |
| cloud_steel | #BCC6D3 | 79 | #C5C5C5 | Secondary grid lines, checkboxes and light borders |
| silver_steel | #AAB5C4 | 73 | #B4B4B4 | Ruled notebook lines and structural dividers |
| fog_pewter | #96A2B3 | 66 | #A1A1A1 | Disabled labels, muted icons and chart grid lines |
| pewter_grey | #828FA1 | 59 | #8E8E8E | Captions, axis markers and midtone shading |
| storm_ash | #6E7B8D | 51 | #7A7A7A | Metadata text, timestamps and medium callout borders |
| graphite_slate | #5A6778 | 43 | #666666 | Secondary body text, subheadings and medium strokes |
| obsidian_slate | #343E4B | 26 | #3D3D3D | Primary UI icons, heavy borders and dark accents |
| carbon_ink | #14191F | 9 | #191919 | Primary body text, fine handwriting and crisp linework |

| Accent | Colour | L* | Without colour | Use in the colour system |
|---|---|---|---|---|
| fjord_blue | #4E7A9E | 50 | #767676 | Primary links, active tabs and primary stylus ink |
| eucalyptus_sage | #5B8773 | 53 | #7E7E7E | Completed tasks, positive status and secondary tags |
| deep_teal | #47828A | 51 | #797979 | Informational callouts, charts and reference markers |
| warm_ochre | #C49A45 | 66 | #A0A0A0 | Text highlighter strokes and priority badges |
| terracotta_clay | #B56555 | 52 | #7B7B7B | Deadlines, alerts and high contrast callout borders |
| dusty_plum | #856382 | 46 | #6E6E6E | Margin annotations and cross reference tags |
| sandstone_taupe | #9C846C | 57 | #888888 | Warm neutral dividers, timeline tracks and card accents |
| sunlit_wash | #EFE4C8 | 91 | #E5E5E5 | Marker background fills and soft highlight shading |

L* is CIE lightness, from 0 for black to 100 for white. It matches the lightness the colour system gives each grey.

How the app draws them:

- Black and white first. The greys carry a slight slate tint, and the panel can show a tint only through its colour layer, at 150 ppi. With `tint_greys: false`, the default, each grey is drawn as the neutral grey of the same lightness (the "Drawn as" column), which the panel shows at its full 300 ppi. `tint_greys: true` keeps the tint; check text on the panel before relying on it.
- An accent keeps its colour unless `eink.colour` is `none`, which draws every swatch as its neutral grey (the "Without colour" column for the accents).
- What each setting colours, and the swatch it names:
  - `colours.ink`, carbon_ink: text, icons, rules, and the black blocks (the ends of the framed header, a selected button, a widget's strip, today on the month).
  - `colours.paper`, canvas_white: the screen, and text and icons on a black block.
  - `look.accent`, carbon_ink: the fill of New note on the rail, Write on Diary and Create on New notebook. Text on it is the ink or the paper, whichever stands out more against it, so a light accent such as sunlit_wash stays readable. terracotta_clay and fjord_blue are the nearest to the red and blue on the boards.
  - `header.divider_colour`, storm_ash at `divider_opacity` 0.5: the slashes between the header's items. The boards draw #808080, and storm_ash is the nearest swatch.
  - `header.rule_colour`, cloud_steel: the light rule under the run, and the stroke under the search field. The boards draw #BFBFBF, and cloud_steel is the nearest swatch.
  - `grid.overlay_colour`, cloud_steel: the cell lines that `grid.show_overlay` draws.
  - `logo.ink` in `yaml/type.yaml`, carbon_ink: the logo in one colour on paper. On the framed header's black block it is drawn in paper. The identity's three colours under `logo.full` are kept as they are: they are not swatches. `eink.colour: none` still draws them as neutral greys.
- The other swatches are loaded and not used yet.
- A name that is not a swatch stops the app as the files load, with the key in the message, and the unit tests catch it before the app reaches the tablet.
- In Kotlin, `settings/Palette.kt` turns a name into the colour to draw, and `ui/LauncherColours.kt` holds the colours the components use. No component names a colour of its own.

The boards still draw in black, white and the greys above. Carbon ink, drawn as #191919, is a step lighter than the black the app drew before, so check text on the panel.

### Header

The C3 header follows a version the owner drew by hand on the C2 Today and plan board. The logo is the Mux wordmark from the owner's identity canvas: a light micro sign in front of the switch mark, which together read "mux". The owner chose the wordmark for the header over the mark alone (14 Dec 2026). It is drawn as vector paths, 3 cells high, in one ink. The `logoColour` tweak on each C3 board shows it in the identity's three colours. Beside it the date is bold, over a line with the week and the day of the year. The screen name is no longer in the header, since the rail marks the screen and the view titles name its parts. The clock is heavier, and in portrait the rule in front of it stands on the left edge of the field below (column 23 on Home, 17 on Today and Diary). The logo's form, height and colours are in `yaml/type.yaml` under `logo`. At 3 cells the micro sign's stroke is thin, so check it on the panel and raise `height_cells` if it breaks up. The chosen header draws the logo at 3.5 cells (see "Header, as chosen").

### Header options

The first screenshot from the tablet (15 Dec 2026) showed the header band mostly empty: in portrait the logo, date, clock and battery take 22 of its 55 cells. The owner asked for more items in it, with the logo either on the left and the items packed to the right, or in the centre with items on both sides. The two Header options boards draw three layouts, each with the controls and the header rule under the band:

1. Logo on the left, every item packed to the right.
2. Logo in the centre, items about the day on the left and items about the device on the right.
3. Logo and date on the left as built, the other items packed to the right.

An item takes whole cells, is 3 cells tall and stands behind a rule. Portrait fits 7 items in 44 cells. Landscape fits 10 in 65 cells, but only if the controls move under the band as in portrait, which costs one widget row of the 25. With the controls left in the band, landscape has 26 cells for items.

The portrait board lists the 14 items drawn or proposed. Date, clock, battery, Wi-Fi state, Bluetooth state and storage come from Android without a permission that asks the owner. The next event needs `READ_CALENDAR`. The last notebook comes from the Boox Notes list. Front light and refresh mode are Boox settings that have not been read on the tablet. Tasks due, inbox, timer and sync wait on a Mux summary. The Wi-Fi item shows the state only, because the network name needs the location permission.

The owner picked layout 3 with the slash dividers. The settings are under "Header, as chosen" below.

### Header dividers

The owner found the black rules between header items too strong, and thought the cause was their height: they were as tall as the logo, not the text. The owner copied the two Header options boards to the Screenshots page and asked for variations there. The generator now writes those two copies, under the file names the canvas gave them, as a divider study. Each shows layout 3 eight times, and only what stands between the items changes:

- As first drawn: black, full stroke, as tall as the logo.
- Grey #808080 at full stroke and at half stroke, as tall as the logo.
- Black at full stroke, then grey at full and half stroke, as tall as the text. Text height runs from the top of the capitals on line one to the baseline of line two, 25 px on the boards.
- Bullets in place of strokes, centred on the two lines.
- Slashes in place of strokes, as tall as the text. The owner liked this one (15 Dec 2026), moved the header rule up to stand right under the band with the controls below it, and asked for the items to hang from the top of the logo. The capitals of line one and the clock's digits now start on the logo's top edge, which leaves about a cell and a half clear over the rule. The owner then asked for no slash in front of the first item and for the slashes in grey #808080, and moved that header's caption up a row to clear the hung items.

Two things to check on the tablet about grey and a half stroke. A half stroke is 1 px, under the 2 px minimum of `size.rule` in `config.yaml`. The panel draws #808080 as a mid tone, which may look uneven in the fast refresh modes.

### Header, as chosen

On 15 Dec 2026 the owner first chose version 7 of the divider boards, and asked for a Bluetooth item and for a second battery value in place of the word "battery". Later the same day the owner drew the header by hand on a board of their own, "portrait header" (`project/Artboard-c66n.dc.html`), starting from version 7, and chose that drawing for both orientations. The two "C3 Header as chosen" boards put the drawing on the cell grid, with the Bluetooth item and the battery charge added. They are the reference for the app. The C3 screen boards (Home, Today, Diary, New notebook) still draw the earlier header and have not been redrawn.

What the drawing changed against version 7:

- The date joins the run of items. It is set flush right, so it ends just before the first slash.
- The text stands on the bottom edge of the band. It is no longer hung from the top.
- The clock is much larger and heavier, on the right edge of the band.
- The black header rule is gone. One light stroke runs under the items.
- The logo is about a fifth larger and hangs under the band.

Rows, the same in both orientations:

| Part | Rows | Columns |
|---|---|---|
| Header band: logo, date, items, clock | 3 to 5 | 2 to 56 in portrait, 2 to 76 in landscape |
| Clear, with the light rule on its top edge and the lower half-cell of the logo | 6 | |
| Search, add field, button group | 7 to 8 | as on the boards |
| Clear | 9 | |
| View titles | 10 to 11 | |
| Widgets | from 12 | |

In portrait the controls stay where they were. In landscape the controls leave the band and move to rows 7 to 8, so the view titles and widgets start 2 rows lower and the widgets lose one row of 25.

The band, left to right:

- The logo from column 2, 3.5 cells high (`logo.height_cells` in `type.yaml`). Its top is on the top edge of the band, and it hangs half a cell into row 6. It is a little over 4 cells wide, so it takes a box of 5 cells (columns 2 to 6). Column 7 stays clear, and the run starts no further left than column 8.
- The run: the date, the items and the clock, each a whole number of cells wide, packed so that the clock ends on the band's right edge. The cells between the logo and the date stay clear.

An item:

- Two lines in the `title` role at 13 dp with a 16 dp line. Line one is weight 700. The lower edge of line two's line box is on the bottom edge of the band, which puts its baseline about 3 dp above that edge.
- Text starts 8 dp to the right of the item's left cell edge. The date is the exception: its text is set flush right and ends 8 dp before its right cell edge.
- The divider is a slash at 27 dp, weight 300, colour #808080 (the app draws storm_ash, the nearest swatch: see "Colour"), centred on the item's left cell edge and on the height of the text (25 dp, from the top of the capitals on line one to the baseline of line two). The first item of the run, the date, has none.

The clock:

- One line at 56 dp, weight 900, width 100, tracking -0.03 em, with tabular figures. These are `clock_size`, `clock_weight` and `clock_tracking` under `launcher.header`. The `clock` role in `type.yaml` keeps the earlier 31 dp values for the screens not yet redrawn.
- It is 9 cells wide, set flush right, with its baseline on the bottom edge of the band.
- The slash in front of it is the same as the others and sits at the height of the items' text. Because the clock is set flush right and its width changes with the time, the slash is placed at least 4 dp clear of the first digit, so it never touches it (owner's request, 15 Dec 2026).
- Wi-Fi and Bluetooth are drawn as icons, not words, so each takes 3 cells (owner's choice, 15 Dec 2026). Wi-Fi shows connected, on but not connected, or off. Bluetooth shows on or off.
- Changes on 16 Dec 2026, from the owner's review on the tablet:
  - Storage is 5 cells wide, which closes the gap after its text.
  - The date's second line is shortened to "w51 • d350".
  - The slashes are drawn at half opacity (`divider_opacity: 0.5`).
  - The light rule under the run now carries on under the clock, to the end of the band.
  - The search field has no box. It has one stroke under it, the same colour and thickness as the rule under the run, and is 22% of the screen wide (`search_width: 0.22`): 18 cells in landscape and 13 in portrait. That is the narrowest the placeholder fits in portrait.

### Framed header (16 Dec 2026)

The owner drew a second header on 16 Dec 2026, and it is now the default (`launcher.header.style: framed`). `light` brings back the band above.

- A black frame spans the band, 4 rows tall (`frame_rows`). The logo stands in white on a black block at its left end, 5 cells wide. The clock stands in white on a black block at its right end, one cell wider than the clock.
- Between the blocks is a white part with a black line 3 dp thick (`frame_stroke`) along its top and bottom. The search field sits in it one cell after the logo's block, with its light underline half a cell above the frame's line. The run of items is packed to the right against the clock's block, in the top three rows.
- No rule under the run, and no slash in front of the clock: the frame and the clock's block do both jobs.
- Only the logo and the clock are white on black, so the small text and the grey slashes stay on white. The clock changes every minute, so check it for ghosting in the fast refresh modes.
- The micro sign of the logo is heavier, in both headers (`logo.mu_weight` in `type.yaml`, the owner's request): its outline is stroked 1.6 units wide on top of the drawing.

The rule:

- One stroke of `size.rule`, in #BFBFBF, which is black at a quarter strength (the app draws cloud_steel, the nearest swatch: see "Colour"). It lies on the top edge of row 6, right under the text.
- It runs from the left edge of the date to the slash in front of the clock. Nothing is drawn under the logo or the clock.
- `header.rule` can bring back the black rule under the whole band (`band`) or draw none (`none`).

Settings are in `config.yaml` under `launcher.header`: the item list for each orientation, the width of each item in cells, the alignment, the divider, the clock, the rule, the battery's second line, and whether Bluetooth counts connected devices. Strings are in `text.yaml` under `header`. A key in a list whose source is not built yet is skipped, so the lists can match the boards before every source exists. A list too wide for the band loses items from the left, after the date.

Portrait holds less than the drawing did once Bluetooth and the wider battery item are in: 47 of the 50 cells beside the logo with date, next event, tasks, Wi-Fi, Bluetooth, battery and clock. Light is left out of the portrait list for that reason. Landscape holds ten items in 68 of 70 cells.

Sources and what each needs:

| Item | Source | Needs |
|---|---|---|
| Date, clock | Device clock | Nothing |
| Battery, line one | The `ACTION_BATTERY_CHANGED` broadcast | Nothing |
| Battery, line two | `BatteryManager.getIntProperty`: `BATTERY_PROPERTY_CHARGE_COUNTER` is the charge left in microampere-hours, `BATTERY_PROPERTY_CURRENT_NOW` the current in microamperes | Nothing. Not read on the tablet yet |
| Wi-Fi | `WifiManager` for on or off, `ConnectivityManager` for connected | `ACCESS_WIFI_STATE` and `ACCESS_NETWORK_STATE`, which Android grants at install |
| Bluetooth, line one | `BluetoothAdapter` state and its `ACTION_STATE_CHANGED` broadcast | Nothing from Android 12 on, to be confirmed against the Android reference |
| Bluetooth, line two | A count of connected devices | `BLUETOOTH_CONNECT`, which Android shows the owner as Nearby devices. Off by default (`header.bluetooth_devices`) |
| Storage | `StatFs` on the data directory | Nothing |
| Next event | `CalendarContract`, and the timed entries of Mux's day. The first one today that starts from now on | `READ_CALENDAR`, asked at run time. Built 16 Dec 2026 |
| Last notebook | The Boox Notes list: its title over its pages and when it changed. A tap opens it | The route under "Boox Notes app". Built 16 Dec 2026 |
| Front light, refresh mode | Boox settings | Not read on the tablet yet |
| Tasks | Mux's Today module: the day's entries from the task list, open and done. Without it, the picked and due today lists | The Mux sign-in. Built 16 Dec 2026 |
| Sync | When the Mux lists last synced, and whether the saved copy is showing | The Mux sign-in. Built 16 Dec 2026 |
| Inbox, timer | A Mux summary | Not built |

Notes on the battery's second line. A device that does not report a property returns `Integer.MIN_VALUE`, and the line is then left empty. The sign and the unit of the current differ between devices, so check the number against `adb shell dumpsys battery` before trusting it. The charge counter can be checked the same way: `dumpsys battery` prints it as "Charge counter". Read both values on the clock's minute tick, so the item adds no redraws of its own.

Notes on the Bluetooth count. Android has no single public call that lists every connected device of every kind, so the count is left for a later step and the first build shows line one only.

Three things to check on the tablet. The rule is a light grey at 2 px and the slashes a mid grey, and either may look faint or uneven in the fast refresh modes. The clock at weight 900 redraws a large black area each minute, so watch for ghosting around it. The owner's drawing does not load Roboto Flex, so the clock's width there is that of a stand-in font: in Roboto Flex at weight 900 the clock fills its 9 cells.

### Framed header, changes of 17 Dec 2026

The owner asked for four changes after seeing the rail without strokes:

- The frame runs to the screen's last column, over the rail, which now starts lower down. The clock's block ends on the screen's right edge. In portrait the clock's block is columns 51 to 60 and the run ends on column 50.
- No slash between the items (`header.divider: ""`). The slash settings are kept, so a character there brings it back.
- The search field has no stroke under it and no words in it. It is a magnifying glass and whatever is typed. The strings `search_placeholder` and `search_placeholder_local` stay in `text.yaml` and are not read.
- The magnifying glass is the size of the Wi-Fi and Bluetooth icons (`icons.size`) and stands on their line.

What is written about these four points under "Framed header (16 Dec 2026)" describes the header before this.

### Indicators (23 Dec 2026)

The indicators are small readings of the tablet: the header's items and the Indicator and Indicators widgets all show them. There are 46. The catalogue is `status/Indicators.kt` (key, group, icon, the permission it needs, and whether the header draws it as an icon or as two lines); each key's words are in `text.yaml` under `indicators` (name, two lines, short form and a description for a screen reader), the groups' names under `indicator_groups`. One function, `indicatorView(key)` in `ui/status/Indicator.kt`, gives an indicator's icon, words, on or off, and tap, so the header and a widget never disagree. An indicator that is on is drawn in ink; one that is off is drawn in the grey the header uses for the slashes (`header.divider_colour`).

| Group | Keys | Where the value comes from | Permission |
|---|---|---|---|
| Time | `clock`, `date`, `next`, `alarm` | the launcher's clock and calendar; `AlarmManager.getNextAlarmClock` | none |
| μx and notes | `tasks`, `sync`, `inbox`, `notebook` | the μx data the launcher already reads; `inbox` counts the list named `inbox` in `mux.local.yaml`; the last notebook in Notes | none |
| Power | `battery`, `charging`, `battery_charge`, `battery_current`, `battery_temp`, `battery_voltage`, `battery_health`, `battery_cycles`, `battery_saver` | `ACTION_BATTERY_CHANGED`, `BatteryManager` (charge time, current, cycles), `PowerManager.isPowerSaveMode` | none |
| Network | `wifi`, `wifi_signal`, `wifi_speed`, `internet`, `vpn`, `metered`, `data_saver`, `airplane`, `ip_address` | `ConnectivityManager` network callbacks, `WifiInfo`, `restrictBackgroundStatus`, `Settings.Global.AIRPLANE_MODE_ON` | none |
| Network | `wifi_name` | `WifiInfo.getSSID` | precise location, and Location switched on |
| Bluetooth | `bluetooth` | `BluetoothAdapter` state | none (its second line is left blank without Nearby devices) |
| Bluetooth | `bluetooth_devices` | devices connected through the A2DP and headset profiles | Nearby devices (`BLUETOOTH_CONNECT`) |
| Sound | `dnd`, `ringer`, `volume`, `headphones` | `NotificationManager.currentInterruptionFilter`, `AudioManager` | none |
| Screen | `light`, `refresh`, `rotation_lock`, `screen_timeout` | the Onyx calls the rail uses, `Settings.System` | none |
| Device | `storage`, `memory`, `uptime`, `location`, `keyboard`, `usb_debugging`, `wireless_debugging`, `system` | `StatFs`, `ActivityManager.getMemoryInfo`, `SystemClock`, `LocationManager`, `InputManager`, `Settings.Global`, `Build` | none |
| Notifications | `notifications` | `status/NotificationCounter.kt`, a notification listener | Notification access |

**Granting a permission.** An indicator whose permission is missing shows its icon and "Tap to allow".

- Nearby devices and Location: tap the indicator and choose Allow. For the Wi-Fi name, Location must also be switched on; with the permission held and Location off, a tap opens Location settings.
- Notification access: tap the indicator. It opens Settings > Notification access, where the launcher is switched on. Until then the indicator says "Not reported".

**Taps.** `launcher.indicators.taps` in `config.yaml` names what a tap on each indicator runs: a rail menu (Light and Refresh open theirs) or a shortcut under `launcher.shortcuts` (Android's own settings screens, the calendar's alarms and so on). An indicator that is not listed does nothing. `settings/IndicatorCheck.kt` stops the load on a key that is not in the catalogue, a missing width or words, or a tap that runs nothing.

**Once a minute.** No indicator redraws the panel more than once a minute. A state that changes (Bluetooth, Wi-Fi on or off, Aeroplane mode, Data saver, the ringer) is read from the broadcast or callback that announces it; a value that drifts (current, temperature, signal, memory, storage, uptime, the notification count) is read once a minute. Wi-Fi signal is a level from 0 to 4, split at the dBm figures under `launcher.indicators.signal_dbm`, so a small change in the raw figure does not redraw it.

**Widths.** Every indicator has a width under `launcher.header.widths`: 3 cells for an icon, 5 for short words, 6 to 9 for longer ones. `header.items_portrait` and `items_landscape` may name any key; a list too wide for the band loses items from the left, after the date. `header.bluetooth_devices` is gone: Bluetooth devices is its own indicator.

**Three widgets** (on the dashboard editor's Add list):

- *Indicator*: one indicator. Options: Indicator (the group first, then the indicator; it starts as Battery), Form (icon; icon and words; two lines, which starts as the header draws that indicator) and Align (left, centre, right). Its smallest size is 2 by 2 cells.
- *Indicators*: a run of indicators. Options: Form (as the header, or every item as an icon, icon and words, or two lines), Direction (across or down) and Align. The Options tab also lists the run's slots: pick one, change its indicator, move it earlier or later, remove it, or add one. A new widget starts with `launcher.dashboard.indicators.start`. An item takes `icon_cells` across (or `icon_rows` down) as an icon, and as words its header width, but at least `words_cells` across (`words_rows` down). Items that do not fit are left out from the first, as the header drops its items (`packHeaderRun`).
- *Header*: the real header, framed or light (Style; it starts as `header.style`), drawn by the same code as the screen's header inside the widget's cells. It has no padding to set. Its search field takes the keyboard as the screen's does.

Not tried on the tablet. A rail menu opened from an item of a Header widget may open a few cells off, since the header does not know where the widget stands on the screen.

### Browse (26 Dec 2026)

The owner forgets the names of things, so the header search alone was not enough. They asked for one page that holds everything on the tablet and can be grouped, filtered, sorted and drilled into, by time, kind and subject, with pictures where an item has one.

The research of 18 Dec found this is faceted browsing, as Flamenco, mSpace, Stuff I've Seen, Datasette, Obsidian Bases and Anytype do it, and that no app covers Boox Notes, the apps, the calendar and μx together. The page follows their rules:

1. Every value has its count, and no value is offered that would list nothing.
2. The picks so far are a trail; a tap on one removes it.
3. Picks inside one facet are "or"; across facets they are "and". So a facet's counts are worked out as if that facet had no picks.
4. Words typed in the header's search field narrow the page and keep the picks.
5. The order of the facets can be changed.
6. When is always offered and Newest is the default sort.
7. A facet is offered only when the items have from 2 to `max_values` (30) values in it.
8. A view is a saved set of facets, picks, sort, layout and rows or tiles.

There is no library: a few hundred items are counted with Kotlin's `groupingBy` and `filter`.

| Part | Where |
|---|---|
| The button, left of the search glass | `SearchField` in `ui/home/Header.kt`; icon `browse.icon` (Tabler filter, Phosphor funnel) |
| Items, facets, counts, views, tags | `browse/` (no Android in it; tested in `BrowseTest.kt` and `SourcesTest.kt`) |
| One reader per source | `browse/Sources.kt`, read on screen by `ui/browse/BrowseItems.kt` |
| The page, its layouts and panels | `ui/browse/BrowseScreen.kt`, `BrowseParts.kt`, `BrowsePanels.kt` |
| Settings | `launcher.browse` in `config.yaml`; `assign` in `taxonomy.yaml`; words under `browse` and `browse_*` in `text.yaml` |
| Saved views and hand tags | `views.json` and `tags.json` in the app's `files/browse` folder, which an install over the top keeps |

Sources: notebooks in use (Notes), apps and settings shortcuts, pictures, μx items from the saved lists, calendar events from `calendar_days_back` to `calendar_days_ahead`, and the launcher's diary pages. Pictures (27 Dec) are read from Android's media store, which needs the photos permission, asked once. A picture's kind comes from its folder (`picture_kinds`: screenshot, calendar memo page, else picture), and folders under `leave_out` (templates, screensavers, wallpapers) are left out. Documents are the next step; they need all files access.

The three layouts, switched by the buttons under the title:

- **Groups**: the first facet's values with counts on the left, the items on the right.
- **Columns**: one column of values for each facet in the view, as many as leave the items `item_min_cells` wide, with arrows to move a column left or right; the items on the right.
- **Table**: the first facet down the side, the second across, a count in each cell. A tap on a count lists those items under the table; a tap again clears it.

The "Group by" row lists the view's facets in ink, then the others worth offering. A tap on one in the view makes it the first (what Groups groups by); a tap on another adds it; press and hold on one in the view takes it out.

Area and Topic: notebooks take theirs from their folder (or a name built by New notebook in the root folder). Everything else takes them from the rules under `assign` in `taxonomy.yaml`, and the owner can set them by hand. The order of precedence: by hand, the item's own, the first matching rule. Tags add up from all three.

Press and hold on an item opens its menu: Open, Area, Topic, Tags, Pin, Hide and Details. Pin on an app pins it the launcher's way, so it shows in Pinned on Home too; pinning anything else is kept in `tags.json`. A hidden item leaves every view but Hidden.

### Fonts: variable families by type

The Fonts screen (`C3-fonts.dc.html`, reached from the Family row on the Type screen) picks the family for a role, a group of roles or all of them.

- Source: the Google Fonts catalogue at `https://fonts.google.com/metadata/fonts`. The launcher keeps the Latin families with two or more axes, leaves out colour and symbol fonts, and groups the rest by the catalogue's type: Sans serif, Serif, Handwriting, Display, Monospace.
- Left column: the types with counts, filters (Weight, Width, Optical size, Slant, Grade, three or more axes, custom axes), the sort order, the state of the catalogue and the families already on the device.
- Middle column: one page of 33 families, each name drawn in its own face, with its axis tags.
- Right column: the picked family's axes with their ranges, a sample, details, and where to use it.
- Settings are in `yaml/type.yaml` under `catalogue`. A role can carry its own `family`.

The numbers on the board come from the catalogue file itself, a copy dated 10 Dec 2026 that the owner supplied: 567 variable families out of 1,961 (Sans serif 294, Serif 104, Handwriting 80, Display 64, Monospace 25). `tools/font_catalogue.py` reduces that file to `tools/fonts_sample.json`. The copy itself is not in the repository. The tool also reads the npm package `google-font-metadata` for a machine that cannot reach fonts.google.com, which lags the catalogue by months.

What the catalogue file holds, and what the launcher does with it:

| Field | Use |
|---|---|
| `family`, `displayName` | The name. `displayName` is set for 135 families whose shown name differs. |
| `category` | The five types on the Fonts screen. Values are `Sans Serif`, `Serif`, `Handwriting`, `Display`, `Monospace`. |
| `classifications`, `stroke` | Finer tags. A family can be Sans Serif by category and Display by classification. `Symbols` marks barcode and waveform fonts, hidden by default. |
| `axes` | `tag`, `min`, `max`, `defaultValue` per axis. Empty for a static family. |
| `fonts` | One key per static style (`400`, `400i`). Italic is read from here: the file has no `ital` axis. |
| `popularity`, `trending`, `defaultSort` | Ranks, 1 first. `popularity` drives the Most used sort and breaks ties. |
| `dateAdded`, `lastModified` | The Newest sort and the Updated row. |
| `size` | File size in bytes. Median 0.26 MB for variable families, up to 51 MB for CJK families. |
| `subsets`, `primaryScript` | Latin only: a family with no `latin` subset is hidden, and so is one made for another script that carries basic Latin as well (the Noto and Anek script families). |
| `colorCapabilities` | 13 variable families carry colour glyphs, hidden. |
| `axisRegistry` (top level) | 56 axes with a display name, range, default, `precision` (the step, as a power of ten) and named stops. The screen takes axis names from here. |

Which families are listed, as the owner chose (`catalogue` in `yaml/type.yaml`, mirrored by `RULES` in `tools/font_catalogue.py`):

| Rule | Setting | Left |
|---|---|---|
| Has axes | `variable_only: true` | 567 |
| Two or more axes (404 have a weight axis and nothing else) | `min_axes: 2` | 154 |
| Latin: a `latin` subset and no other `primaryScript` | `latin_only: true` | 106 |
| No colour fonts, no symbol fonts | `hide_colour`, `hide_symbols` | 96 |

The 96 are Sans serif 50, Serif 17, Display 22, Monospace 7 and Handwriting 0. No handwriting family has two axes, so that type is empty until `min_axes` is lowered. Italics are not used, so the screen has no italic filter. `fonts_sample.json` lists the 96 names by type under `by_type`.

To settle on the device:

- Where the app gets the full variable TTF for a family. The stylesheet API serves WOFF2 to browsers, and Android's `Typeface` wants TTF or OTF. Candidates are the family download manifest on fonts.google.com, the Developer API with a key, or the google/fonts repository.
- Families other than Roboto Flex have fewer axes. The Type screen then lists only the axes the family has.
