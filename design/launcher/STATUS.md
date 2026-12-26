# Launcher status

Where the app stands on 17 Dec 2026, taken from the ten Claude Code chats of 14 to 17 Dec 2026 and checked against the repo, the open pull requests and the tablet on that day. CLAUDE.md keeps a short summary and points here. Update this file in the same commit as a change it describes.

Each feature is marked with what is known about it on the tablet:

- **Seen**: the owner has looked at it on the tablet.
- **Installed**: it is on the tablet, but nobody has tried it there.
- **Not installed**: it is in the code only.

The tablet has the build of `29bcdba`, installed by the owner with `make push` on 21 Dec 2026 at 09:04, with the secure-settings grant given the same morning. On the evening of 16 Dec the owner sent screenshots of Home, Today, Tasks, Diary and New notebook in both portrait and landscape; those screens count as seen, as they were then. Controls that need a tap, a key or a setting change have not been tried unless marked.

## In progress on 17 Dec 2026

From the afternoon chat of 17 Dec.

- **Rail menu look, asked for by the owner at about 17:05.** The menu's words were too small and did not stand out. Claude drew five mock-ups over the owner's 17:04 screenshot; the owner chose number 4, with no lines between the rows and a dot in place of the tick. Built and installed at 17:50: an ink panel 14 cells wide (`rail.menu_width`), a grey "REFRESH MODE" style title 2 cells tall over a grey rule (`rail.menu_title`, `rail.menu_title_colour: fog_pewter`, words in `text.yaml` `rail_menu_titles`), rows 3 cells tall (`rail.menu_row`) in the new Menu type role (22 dp, weight 500), and the row that is on drawn on paper with "•" at its right (`shortcuts.on_mark`, which was the word "on" after a switch). `ui/home/RailMenu.kt`; `settings/RailCheck.kt` checks every menu has a title. Checked by Claude in a portrait screenshot of the Refresh menu. Not checked: landscape, and the other menus.
- **Rules, asked for by the owner at about 16:40.** Built and installed at 16:49, and checked by Claude in screenshots of Home and Diary in portrait; the owner has not said what they think. The rail has no strokes and starts level with the widgets' black strips. The upright rule between two views is gone on Home, Today and Diary. Every other line is one of five kinds in `config.yaml` under `launcher.rules` (group, frame, row, empty, part), drawn by `ui/Rules.kt`; "Rules: five kinds of line" in the design README has the table and the reasons. `size.rule` is gone. Not checked: landscape, where the rail's seven top buttons now fit with no cell to spare; Today, Tasks, search, the rail menus and New notebook. The boards still draw the old strokes.
- **Framed header, asked for by the owner at about 16:52.** Built and installed at 16:54, and checked by Claude in a portrait screenshot of Home. The frame runs to the screen's right edge, over the rail. The slashes between items are off (`header.divider: ""`). The search field is a magnifying glass alone, with no stroke and no words, on the line of the Wi-Fi and Bluetooth icons. Not checked: landscape, and typing in the field.
- **Where the rail starts, asked for by the owner at about 17:00.** The owner could not choose between two mock-ups of the top right of Home, so it is a setting: `launcher.rail.start` in `config.yaml`. `strips` (the default) keeps the rail's first button level with the widgets' black strips and runs the view title on to the screen's right edge, so "Synced 12:03. Saved copy." ends flush with the rail and the header. `title` starts the rail one row higher, its top level with the title's text, and the title ends before the rail. Only a title on the screen's first row moves: Canvas on Home, Tasks, Plan on Today, This week on Diary, the apps screen and the right column of search (`ScreenArea.titleLastColumn` and `railFirstRow` in `ui/screen/LauncherFrame.kt`; `settings/RailCheck.kt` refuses any other value). Built and installed at 17:06 with `strips`, and checked by Claude in portrait screenshots of Home with each value. With `title` the button's top is about 8 device pixels under the top of the capitals, because the rail starts on a whole cell. Not checked: landscape. To switch, change the value and run `make push`.
- **Rail changes, asked for by the owner at 15:05.** Built and installed at 15:17 (`65dc45f`; see "Rail and paging" under Done). Not built: the EinkWise panel's own choices (HD, Speed, Smooth, the colour modes, high contrast), and a screen that lists an app's openable activities; a shortcut to one is added by hand in `config.yaml`.
- **App list entry, 17 Dec.** The manifest declared only the Home category, so the app was missing from the Boox app list and from Settings > Apps. A second intent filter with the LAUNCHER category now lists it as "muxlauncher", and the owner can pin a shortcut to the Boox home screen. Built and installed; the owner has not yet pinned it.
- **A launcher API in Mux.** The owner decided at 14:58 that the launcher stays Mux's native client on the tablet, rather than a separate Mux app, and asked for a read and write API in Mux. It is written on a branch in Mux's own repository: one snapshot read (the day, the coming days, counts, picks and every list), done, reopen, pick and unpick for an item, and capture to the Inbox. It is not deployed and has never run, because Claude was not allowed to restart Mux. The launcher still reads the old routes. Claude wrote a prompt for a session in the Mux repository that reviews, deploys and tests it. There is no device token: sign-in stays the form and the session cookie.
- **The Boox calendar memo.** It lives in the Boox calendar app, not in Notes, as one record a day. The rail's Memo button opens that app. The launcher can read the records through that app's provider, which needs no permission. Whether the strokes can be read or written is not known yet. If they can, the memo could be the one home for the diary.
- **A Claude page.** The rail has Claude and Duet menus. A full page could also send them a diary page, a notebook or text, host their widgets and list their notifications. Neither app lets another app read its chats. Not built.

## Indicators (23 Dec 2026, branch indicators)

- **The indicator catalogue and its settings** (step B). Built, checked by unit tests only; nothing on screen uses it yet. `status/Indicators.kt` lists the 46 indicators in groups (time, μx, power, network, Bluetooth, sound, screen, device, notifications) with each one's icon, the permission it needs (Nearby devices, precise location, Notification access) and whether the header draws it as an icon or as two lines. `status/IndicatorWords.kt` has the plain functions that turn a reading into words (signal level, durations, temperature, voltage, memory); text.yaml has `indicators` (name, two lines, short form and screen-reader words for each, and the state words) and `indicator_groups`. config.yaml has `launcher.indicators` (what a tap on each runs, the dBm for each Wi-Fi level), `launcher.dashboard.indicators.start`, a width for every indicator under `header.widths`, sizes for the indicator, indicators and header widgets, and fifteen shortcuts to Android's settings screens. `settings/IndicatorCheck.kt` stops the load on an unknown key, a missing width, a tap that runs nothing or an indicator without words. The Data saver indicator opens Data usage, as Android has no public action for its own screen.

- **The indicator readers** (step C). Built, checked by unit tests of the pure parts only (the notification count rule, the Wi-Fi name, link speed rounding, the Inbox fallback, the "when" words, the battery lines and the screen timeout words); nothing on screen uses them yet and none has run on the tablet. `indicatorView(key)` in `ui/status/Indicator.kt` gives a key's icon, two lines, short form, screen-reader words, on or off, whether it needs a permission, and a tap; a `when` on the key calls only the readers that key needs. The readers are in `ui/status/`: `PowerState.kt` (one battery reader, with the temperature, voltage, current, charge and time to full published once a minute, and Battery saver), `NetworkState.kt` (the default network, Wi-Fi with signal level and link speed published once a minute, Data saver, Aeroplane mode, and Bluetooth devices through the A2DP and headset profiles; the HID host profile is not public, so a Bluetooth keyboard shows under Keyboard instead), `SoundState.kt`, `DeviceState.kt` (including Light and Refresh, read as the rail reads them, and the notification count taken once a minute) and `Permissions.kt` (`rememberGranted`, `rememberAskFor`; the Wi-Fi name asks for precise and approximate location together, and a tap opens Location settings when the permission is held but Location is off). `status/NotificationCounter.kt` is the notification listener the manifest declares; the owner turns it on in Notification access. The manifest asks for Bluetooth connect and both location permissions. The tap takes the position a rail menu opens at (`IndicatorTap(column, row)`), as the caller knows where it drew the indicator. Added to text.yaml: `indicators.duration_seconds`, and `TextCatalogue.template` gives a string with its placeholders unfilled. The Inbox indicator reads a list named `inbox` in `mux.local.yaml` and says "Not reported" without one.

- **The header reads the catalogue, and its layouts take bounds** (step D). Built, checked by unit tests of the layouts and the key filter; not tried on the tablet. `HeaderItem` (`ui/home/Header.kt`) gets every item but the clock from `indicatorView`, so the header and the widgets say the same words; `BUILT_ITEMS` and the old item readers are gone. A header item with a tap now runs the indicator's tap (`launcher.indicators.taps`) at its own column and row, except the notebook item, which still opens its notebook. `light` and `refresh`, listed in `header.items_*` but never built before, now show (landscape lists Light). An icon item that is off (Wi-Fi off, Bluetooth off) is drawn in the grey of the slashes. `headerKeysFor` (`HeaderRun.kt`) is the plain filter. `FramedHeaderLayout.inBounds` and `LightHeaderLayout.inBounds` (`HomeLayout.kt`) lay a header out in any first and last column and first row, and `HeaderBlock` (`ui/home/HeaderBlock.kt`) draws the real header in those bounds; the screen's `LauncherFrame` calls it with the screen's bounds, so the screen header is unchanged. Step E puts it in a widget.
- **The Indicator, Indicators and Header widgets, their editor rows and the docs** (step E). Built, checked by unit tests of the pure parts only (Placement with and without `items`, the run's fitting and alignment, item sizes, every widget kind's size, name, options and help in the real YAML); not tried on the tablet. `ui/dashboard/IndicatorWidgets.kt` has `IndicatorWidget` (options Indicator, Form, Align), `IndicatorsWidget` (Form, Direction, Align, and its own run in `Placement.items`, empty meaning `launcher.dashboard.indicators.start`) and `HeaderWidget` (Style; it calls step D's `HeaderBlock` with the widget's cells; in `unpaddedKinds`). `ui/dashboard/IndicatorRun.kt` is the plain fitting rule: items that do not fit go from the start of the list by `packHeaderRun`'s rule, and Align moves the rest. The Options tab picks an indicator by group, then name (`IndicatorPicker`), and the Indicators widget has `IndicatorRows` to pick a slot, change it, move it earlier or later, remove it or add one. Four new settings under `launcher.dashboard.indicators` (`icon_cells`, `icon_rows`, `words_cells`, `words_rows`). The unused `header.bluetooth_devices` setting and its text `header.bluetooth_connected` are removed (the Bluetooth devices indicator took their place). README: new "Indicators" section. To try on the tablet: add each of the three widgets to a full-screen dashboard; an Indicators widget with every key; Nearby devices (tap Bluetooth devices, Allow), Location (tap Wi-Fi name, Allow, and switch Location on) and Notification access (tap Notifications, then switch the launcher on in Settings). Not built: the Indicator widget does not open the last notebook on a tap of the Notebook indicator, as the header's item does. The D boards' Status widget is unchanged.
- **Tried on the tablet by Claude, 23 Dec at 11:34 to 11:42** (build of this branch, installed over adb while the owner was away). The launcher starts; Home's header draws its items from the catalogue (date, Next, Wi-Fi, Bluetooth off in grey, battery with its charge in mAh). On a new test dashboard, "Dashboard 11" (the owner may delete it in its Dashboard panel), the Indicators widget drew live readings (battery 61% and 2,265 mAh, light 88% and warmth 75%, refresh mode Fast, 43 GB free of 53 GB), and the Header widget drew the framed header in 55 by 4 cells. In landscape, Home and the header (with storage and light added to the run) draw as before. Not tried: the permission taps, the Indicator widget on its own.
- **Two faults found on the tablet and fixed** (23 Dec). The Add panel listed every kind one a row and ran past the panel's foot, so the kinds added last (App list, Indicator, Indicators, Header and more) could not be reached: it now lists them in two columns when the panel is wide enough and a page at a time, with Previous, the page and Next at the foot (`AddPanel` in `ui/dashboard/DashboardEditor.kt`, the rule in `AddPanelLayout.kt`, tested). The Indicators widget's Options tab also ran past the foot, cutting off the Indicator list and the run's controls: every tab of the widget panel but Pattern (which pages its own kinds) is now cut into pages that fit, a setting never split, with the same pager at the foot (`PagedRows.kt`, `settingPages` tested). Words: `dashboard.add_previous`, `add_next`, `add_page` in `text.yaml`. Seen working on the tablet by Claude. Still to note: the panel's resize square stands over the right end of the pager's Next button; a tap on Next's left part works.

## Browse page (26 Dec 2026, branch browse)

Asked for by the owner on 17 Dec ("a page that has everything on my tablet ... like a pivot table or filter"); research and answers on 17 and 18 Dec; plan approved, then built on 26 Dec. "Browse" in the design README describes it.

- **Built and installed over adb on 26 Dec**, not yet seen by the owner. The button left of the header's search glass opens the page (drawn in reverse while it is open; a tap closes it). Claude tried it on the tablet in portrait: the page lists 117 items (13 notebooks, 53 apps, 2 settings, 49 calendar events); the Groups, Columns and Table layouts, a pick and its trail, Clear, tiles with notebook pictures, and the held item's menu and Details all drew without a crash. Not tried: landscape, typing in the search field on the page, Save view, Area, Topic, Tags, Pin, Hide, opening each kind of item, and the rail's Back and Next on the page.
- **Seen in that check:** no μx items and no diary pages were listed, as the tablet has no saved μx lists and no diary page written in the launcher. Far future calendar events come first under Newest, because an event's time is its start.
- **Settings:** `launcher.browse` in `config.yaml` (sources, facets, `max_values`, calendar days, `leave_out`, `picture_kinds`, widths, tile size, the default view and nine views), `assign` rules in `taxonomy.yaml` (generic samples), words in `text.yaml` under `browse`, `browse_kinds`, `browse_sources`, `browse_facets`, `browse_when`, `browse_layouts` and `browse_sort`. `SettingsParser.checkBrowse` stops the load on an unknown facet, source, layout or sort, a facet without words, a missing default view or a table with one facet; a saved view that fails the same check is left out.
- **Pictures (27 Dec).** Built; the owner asked for it on 27 Dec. A new source, `pictures`: every picture Android's media store lists (`media/DevicePictures.kt`, read on screen by `rememberPictures` in `ui/browse/BrowseItems.kt`; mapped by `pictureItems` in `browse/Sources.kt`, tested). Android asks for the photos permission (`READ_MEDIA_IMAGES`, in the manifest) the first time the page opens; if the owner says no, the page lists no pictures and Android does not ask again. A picture's kind comes from its folder (`browse.picture_kinds`: `Pictures/Screenshots/` is a screenshot, `note/memo/` a calendar memo page, any other a picture); its folder is the Folder facet; its time is when it was taken, else when it changed; tiles show its thumbnail and a tap opens it in the tablet's picture viewer. Folders under `browse.leave_out` are left out: `Notebook/Templates/`, `noteTemplate/`, `Screensaver/` and `Pictures/Resplash/` (the wallpaper app's downloads). A ninth view, Pictures, shows them as tiles grouped by kind. On the tablet on 27 Dec the media store listed 126 pictures: 69 templates, 6 screensavers, 1 note template and 30 wallpapers left out, which leaves 5 screenshots, 13 calendar memo pages, a sticker and a GIF. Not yet seen on the tablet: the permission question, the tiles and opening a picture.
- **Next steps in the plan:** PDFs and documents (all files access), with `leave_out` rules for template and wallpaper folders; a `project` field in the Mux launcher API, on a branch in the Mux repository for the owner to deploy, read into `MuxItem`; later, words inside PDFs and text files, text in screenshots, and Notes' recognised handwriting once its store is read from Notes' code.

## In progress on 22 Dec 2026

The owner asked for dashboards they build on the tablet from widgets, for the components on the "Boox launcher header banner directions" canvas (headers A, B and C, the day timelines E0 to E6, the D dashboards) and the existing screens as resizable widgets, each widget with its own border, header, divider lines, line thickness and margins, and for an immersive launcher. Answers of 22 Dec: immersive means both hiding the system bars and letting a dashboard hide the header and rail; dashboards are edited on the tablet; Home becomes a dashboard and more dashboards are on the rail. The owner installs from the GitHub release `apk-dashboards`, not over adb.

- **Dashboards.** Built, not tried on the tablet. Home is a dashboard when `launcher.dashboard.home` is on (the default): it starts as the Home drawn before (notebooks and apps, the Canvas title, the μx widgets, each where `HomeBody` put them; `dashboard/HomePreset.kt`) and changes only when the owner edits it. A new rail button, Boards, shows the owner's other dashboards one at a time, with arrows, Edit and New (`ui/dashboard/DashboardScreen.kt`). A dashboard is saved in `dashboards.json` in the app's folder (`dashboard/DashboardStore.kt`); its widgets are laid out apart for portrait and landscape, in cells from the dashboard's top left. A dashboard can be "Full screen": no header and no rail, with a small arrow in the top corner that brings them back until the next screen.
- **Editing a dashboard.** Press and hold an empty cell, Edit on the Boards title, or Edit dashboard in the New menu. Every widget gets a dashed outline; a tap selects one (marks just outside its four corners, so its own border or the lack of one shows, and a black square at its bottom right corner); a press held on a widget, in editing or on the dashboard, opens its panel. Drag the widget to move it and the square to resize it: only an outline follows the pen, solid where it fits and dotted where it does not, and the widget moves when the pen lifts. The bar has Add (every kind of widget), Widget (Place: move and size a cell at a time, remove; Header: strip, open or none, its title, the line under an open header; Lines: border, row lines and empty rows, each shown or hidden, solid, dashed or dotted, 2 to 8 pixels, then the margin between the border and the lines, and the padding; Options: the kind's own), Dashboard (name, header and rail or full screen, delete, or start Home again) and Done. The panel (`launcher.dashboard.panel`) has the widget's or the dashboard's title on its black top strip, which moves it and has a solid up triangle that rolls the panel up to that strip (a down triangle brings it back at its size) and a cross that closes it, and a black square at its bottom right that resizes it; it is tinted 20% ink so it reads as the editor, and each setting has an explanation from `dashboard_help` in `text.yaml`. Width, height and every opacity are sliders with minus, plus, a box to type in and Reset (`ui/widgets/SliderControl.kt`). Every change is saved at once and shows on the widget at once. `ui/dashboard/DashboardEditor.kt`; the rules for placing (inside the area, never over another, smallest size from `launcher.dashboard.widgets`) are in `dashboard/DashboardLayout.kt` and tested.
- **The widget look.** Every widget, on a dashboard or not, now takes its border, header, lines and margins from `LocalWidgetLook` (`ui/widgets/WidgetLook.kt`); the default, `launcher.dashboard.style` in `config.yaml`, names the kinds of line under `launcher.rules`, so screens other than dashboards look as before.
- **Widgets:** μx list (any list in `mux.local.yaml`), Day, Tomorrow, Coming, Title, Notebooks and apps (the apps go beside the notebooks only when the widget is 29 cells wide), Clock, Date, three whole pages as widgets (Today, Tasks, Diary; a page at least `page_wide` cells wide takes its landscape layout), the three header banners and the day timeline.
- **Header banners** (`ui/dashboard/HeaderBanner.kt`): A day line (logo, the timeline's day line, the header's items, a light rule under), B type only (heavy rule on top, the date and the time set large, small capitals for the week, counts and status), C black panel (paper on ink cells: logo, week and date, To do, Done, Wi-Fi, Bluetooth, Battery, time). Under 8 cells tall each draws its 1x form; from 8 its 3x form (A: the items and clock over a full-width day line with Today and what is to come; B: the day of the month huge and a strip of small capitals; C: a second band with the counts large, Next, and the battery as ten segments, and the time, date and week in a column). A banner draws its own rules, so the default border is left off; a border turned on in its panel is drawn.
- **Day timeline** (`dashboard/Timeline.kt`, tested; `ui/dashboard/TimelineWidget.kt` and `TimelineForms.kt`): the forms of the E boards, each an option of the widget: Lines (E0 down, E1 across), Stack (E3), Hours (E5), Day line (A), Dial (E2), Diagonal (E4) and Winding (E6). Lines, Stack, Hours, Day line and Winding run down or across. Further options: labels after or before the line, now as a bar or a line, the Coming footer (`timeline.coming_days`), and a list of the entries under the chart. Calendar events and μx's Today entries go on lines by `launcher.dashboard.timeline.channels`; a calendar event with the same title and start as a μx entry shows once; overdue tasks come from the overdue list. Labels that would collide are moved or left out. Checked by unit tests at every form, direction and option from 12 by 8 cells to 70 by 12; not seen on any screen. To check on the tablet: labels cut too early (their width is estimated), the horizontal Lines and Stack at small sizes, the dial's labels, and the diagonal's chips.
- **Background patterns.** Built, not tried on the tablet. μx's background patterns, the simple kinds only: plus signs, crosses, sine waves, hexagons, triangles, squares, diamonds and chevrons from GeoPattern, and lines and dots of the launcher's own, each in one ink at one strength for e-ink. A dashboard's background (the Dashboard panel; shown between the widgets only), a widget's backdrop and its header (a new Pattern tab in the widget panel). Each has a kind, picked from a grid of small previews, a colour (any swatch), a strength and a spacing; lines have a direction. Off until the owner picks one; patterns behind words are kept at `patterns.text_cap` or lighter. Stored in `dashboards.json` with defaults, so older files load. A widget's rows no longer paint paper behind themselves (only a row drawn in reverse does), so a backdrop shows behind them. `pattern/`, `ui/pattern/PatternDraw.kt`, `ui/dashboard/DashboardPatterns.kt`, `launcher.patterns` in `config.yaml`; "Background patterns" in the design README. Tested: each kind's tile, its seams, the plus signs and crosses standing apart, the look's defaults and cap, the JSON with and without patterns, the settings checks. Checked off the tablet by drawing every tile to a picture. To check on the tablet: whether the default strength (0.3 of storm ash) shows at all on the panel, the previews in the panel, and a pattern on a black strip.
- **The logo, the rail and the app list as widgets** (owner, 22 Dec, evening). Built and installed, not tried. New kinds in the Add list: μx logo (`logo`; a tap opens the Rail menu, `rail_mode`, under it: Pin the rail, Show the rail, Hide the rail), Rail: menus (`rail_top`, the buttons of `rail.top` with the live Light and Refresh names), Rail: screens (`rail_screens`), Rail: pages and New (`rail_nav`) and App list (`app_list`; every app by name with its letter, or the pinned apps; pages when they do not all fit). The rail widgets run down or across (the Direction option) and open their menus beside or under the button. Over a full-screen dashboard, a pinned rail stands at the right with the dashboard a cell short of it until it is hidden; a shown rail lies over the dashboard until the next screen or Back (`Navigator.railPinned`, `railShown`; `ui/screen/LauncherFrame.kt`). For now each rail widget has the rail's own buttons; choosing them is for later. `ui/home/Rail.kt` is split into `RailTopButtons`, `RailScreenButtons` and `RailNavButtons`, which the rail and the widgets share; the widgets are in `ui/dashboard/RailWidgets.kt`.
- **All apps.** No rules between the rows. Sorted by name, each column has the letter its apps are listed under at its left, where a letter starts and at the top of the column (`letterMarks` in `apps/AppOrder.kt`, tested; `AppColumns` in `ui/apps/AppRows.kt`). The Pinned tab no longer marks each app Pinned.
- **Boards picker.** The Boards title starts with a picker: the dashboard's name and a down triangle, as wide as the longest name with two characters to spare (measured in the button type role). A tap lists every dashboard under it; a tap on one goes to it. The pager and the count follow. `ui/widgets/Picker.kt`. Seen working on the tablet by Claude (22 Dec, 23:32).
- **Editing and look, late on 22 Dec** (built and pushed while the tablet was away; not tried on the tablet). The editor's bar has Full screen, which hides the header and the rail while editing (`Navigator.editFullScreen`). A widget's look has a Colour tab: a background colour and a border colour, each a swatch with its opacity (`ColourChoice` in `dashboard/Dashboard.kt`; `swatchColour` in `ui/widgets/WidgetLook.kt`), and the dashboard's panel has a background colour under its pattern. Padding is a slider from 0 to 10 cells in steps of 0.01 (`launcher.controls.padding`), in place of the list of paddings. A widget on the ink tone draws its border round its outer edge, which removes the paper line that stood one cell inside the black block. The panel's strip draws the roll-up, restore and close marks itself (`PanelMark`), so the three are the same size whatever the font has.
- **Date widget: Your lines.** A fourth form of the Date widget: up to four lines, each a format in Python's strftime codes (`dashboard/DateFormat.kt`, tested: %A, %-d, %B, %V, %-j and the rest, a dash for no leading zero), with its own type role, weight, alignment and colour. The widget's Options tab lists the lines; Add a line copies the one chosen. A new widget starts with `launcher.dashboard.date_lines.start` (weekday, date, week and day of the year). A role's size is its share of the widget's height (`date_lines.roles`), scaled down together when the lines add up to more than `date_lines.fill`. Not tried on the tablet.
- **Refresh and Light buttons follow the tablet** (owner, 22 Dec: "refresh mode apparently not changing"; "light should react to showing the system setting"). The owner's screenshot showed the Refresh button on Normal while the menu marked Fast as on: the button showed the mode last chosen, the menu the mode the tablet reports, so the chosen mode had not taken. The button now shows the tablet's mode, so the two agree, and `Onyx.setRefreshMode` logs the mode before and after each change (`adb logcat -s Onyx`). Why the tablet keeps Fast is not known yet: the SDK's call is `View.setAppScopeRefreshMode(int)` by reflection, and it swallows any failure, so the log is the next step, with the tablet. The Light button reads the light's brightness and warmth from the SDK (`Onyx.light`, the providers' getIndex and getMaxIndex) and names the preset they match within `eink.front_light.match_within`, else shows the brightness, such as 29%; it is read again whenever the launcher's window gets the focus back, as when the Boox control centre closes (`EinkChoices.looked`). Not tried on the tablet.
- With the system bars shown (`immersive.system_bars: false`), the rail in landscape no longer fits the Boards button: it needs 49 rows and has 46. Full screen gives it 53.
- **The D boards as full-screen dashboards.** Built and checked by unit tests only; nothing of it has been run on the tablet. The eight D boards (D1 Dashboard, D2 Mirrored, D3 Day across, D4 Black column and the owner's tweaked copy, D5 Controls on top, D6 List cards and the owner's tweaked copy) are preset dashboards with no header and no rail, laid out on the whole grid in portrait (60 x 80) and landscape (80 x 60) (`dashboard/BoardPresets.kt`). They are added to Boards once each, by id; one the owner deletes stays deleted (`DashboardSet.seeded`), and "Start again from the preset" in the Dashboard panel brings one back. The corner arrow is hidden on a dashboard with a control wheel, whose Chrome button shows the header and rail instead. New widget kinds (`ui/dashboard/`): Capture (the Inbox line and a round search button), Status (Wi-Fi, Bluetooth and Light as round buttons, and the battery pill), Tasks due (round ticks), Waiting (each item's age, from `waiting_since`), Important dates, Habits (this week, days down or across), Routine (μx check-ins and a local timer of `timer_minutes`), Control wheel (`launcher.dashboard.wheel`), Notebooks strip and a blank Panel. The clock has a Pill form; the date has Long and Short forms. Every widget has a Tone option, paper or ink, which draws the D4 black column. The lists are `launcher.dashboard.lists`; the check-ins and habits are read from new optional routes in `mux.local.yaml` (`checkins.today`, `checkins.habits`, `checkins.page`), whose JSON shapes were read from Mux's code. The E0 and E1 timeline line heads are ink pills with their counts. To do on the tablet: install, then fill `checkins` and `lists.important_dates` in `local/mux.local.yaml` and run `make push-mux-local`; then judge every board in both orientations. Not built: a reader app in the wheel's bar (Android names no category for one, so the slot is empty until the owner names a package), and a sound when the timer ends. The timer starts again if its widget is moved.
- **Full screen.** `launcher.immersive.system_bars` in `config.yaml`, on by default: the status bar and the Boox taskbar are hidden with the platform's insets controller, a swipe in from the edge shows them over the screen for a moment, and the grid takes every row (80 in portrait, 60 in landscape) with no rows kept clear at the top. `MainActivity.hideSystemBars`, `LauncherFrame`. Not tried on the tablet: whether the Boox taskbar obeys the controller (the Onyx SDK names two calls of its own, not used). The first build crashed on start (22 Dec): `window.insetsController` throws when called in `onCreate` before `setContent`, since the window has no view yet; the controller is now read from `window.decorView`, which makes the view.
- **Logo editor.** Built, not tried on the tablet, ported from μx's logo editor (22 Dec). Tools on the rail has a new row, Edit the logo (`edit_logo`), which opens a whole-screen editor with no header and no rail; Close or Back leaves it. A bar at the top has the version's name, the three designs (Light, Dark, One colour), Undo, Redo and Close. Under it the stage draws the design on its 64 unit grid with the clear space; beside it the panel has five tabs: Versions (the identity and the owner's versions, a page at a time; Name, Duplicate, Rename, Delete, Make live, Back to the identity), The x (a part at a time: its points moved by the pen or with minus and plus, corner, add and remove a point, the held lines kept a pair, line width, line ends, fill, line and opacity), Micro sign (shown, Light or Thin, thicken, size, place, colour, shadow), Tile (rounded, square or circle, corners, colour, keep the background inside) and Background (select and move, resize by the corner square, edit a path's points, draw a rectangle, ellipse, line or path by hand; group, ungroup, the four orders, Join, Cut out, Keep overlap, remove; import and export SVG through Android's file picker; the eight start shapes; fill, line, line width and opacities). Under the stage are μx's checks on every design and the logo at the header's size on paper and on the ink, and at the rail's and an icon's size. The identity and the live version are locked: the owner duplicates to change one. A version with stops cannot go live; one with warnings asks first. Versions are kept in `logo.json` in the app's folder (`logo/LogoStore.kt`); the identity is never stored. The header, the framed header and the banners draw the live version: Light on paper, Dark on a black block, One colour when `eink.colour` is none (`ui/logo/LogoCanvas.kt`). With no version made live, the header draws as before. Settings: `launcher.logo_editor` in `config.yaml` (the guard limits, undo steps, snap, steps, import limit, new shapes, sizes, start shapes); words: `logo_editor` in `text.yaml`. Code: `logo/` (model, geometry, guards, SVG reader and allow-list, background edits, joins, store; unit-tested except the joins) and `ui/logo/`. To check on the tablet: dragging points with the pen and a finger, the joins (Android's `Path.op`, which no unit test can run), import and export through the file picker, and how the stage's grid and handles read on the panel. Not built: the micro sign's shadow blur on the panel (the shadow is drawn sharp; the export keeps the blur), a free colour wheel (colours are the launcher's swatches and the logo's roles), the background editor's clip paths of its own, and μx's other frames (favicon, maskable, badge) beyond the sizes preview.

## Done

### Device checks (step 1, 14 Dec, PR #3)

- The screen is 1860 x 2480 at density 300. The Boox taskbar takes the bottom 126 px, so the grid has 75 rows in portrait and 55 in landscape, not 80 and 60.
- A third-party app can be the Home app. The launcher is not the Home app yet: the role is still held by the stock launcher (checked 17 Dec).
- Boox Notes can be listed, opened and asked to create a notebook from another app, through routes read from its code. Its status field, favourites, folders, thumbnails and the daily memo's files are recorded in the design README.
- Calendar events come from the Android calendar provider. There is no task or reminder app on the tablet.
- The system text size of 0.7 does not shrink the launcher's type.

### Project, build and tools (steps 2 and 3, 15 Dec)

- 22 Dec: every push builds the APK on GitHub (`.github/workflows/apk.yml`) after the unit tests and puts it in the prerelease `apk-<branch>`, signed with the owner's debug key so it installs over the tablet's copy. The owner installs from the release page on the tablet. The first builds (22 Dec) were signed with a key GitHub's build tools made, not the owner's, because they read the key from `ANDROID_USER_HOME` and not `~/.android`; the tablet refused them as updates. The workflow now sets `ANDROID_USER_HOME` to the folder it writes the key to, and stops if the APK's certificate is not the owner's (`DEBUG_KEY_SHA256`) or the secret is missing. Over wireless debugging adb copies about 0.3 MB a second, so `make push` takes some four minutes for the 54 MB APK, and adb can list the tablet a second time as `adb-653f09af-<random> (2)._adb-tls-connect._tcp`; `scripts/find-tablet.sh` reads names with a space.

- Android project with one Compose Home activity, package `com.tifunction.xo.muxlauncher` (PR #5).
- All four YAML files load into typed classes, strictly, with tests that read the shipped files (PRs #7 and #8). The tests run again whenever a YAML file changes.
- `scripts/run-on-tablet.sh` tests, builds, installs and opens the app, and prints the crash if it stops (PR #12). It finds the tablet over USB or wireless debugging, says plainly when the install does not finish, and asks "Cloudflare tunnel disabled?" when the tablet is missing.
- `Makefile` with `help`, `push` and `push-mux-local`.
- 104 unit tests passed at the colour commit (`548b9e1`).

### Grid and type (steps 4 and 5, 15 Dec, PR #9)

- `ui/grid/CellGrid.kt` places components by column, row, width and height in cells. A cell is 31 device pixels, not 62 as the docs first said.
- The nine type roles are Roboto Flex variation settings, sized in dp so the system text size cannot shrink them. Seen. A tenth, Menu, was added on 17 Dec for the rail menus.

### Header

- The header the owner drew on 15 Dec (`header.style: light`, PR #14) and the framed header drawn after it, which is the default (`f8378ce`). Seen.
- Live items: date with week and day ("w" and "d"), storage (5 cells), Wi-Fi and Bluetooth as icons, battery with mAh, and the clock. The slash before the clock is clear of its digits, the slashes are at half opacity and the search field is 22% of the screen with a light line under it. Seen.
- Next event, last notebook (a tap opens it), today's μx tasks and the last sync (`633185f`). The next event and the task count are seen; the notebook tap and the sync item have not been tried.
- `status.show`, `status.clock_update` and `status.battery_form` are read (`d8d2f58`). Installed.

### Rail and paging

- Four places: Home, Today, Tasks and Diary, with one shared frame for every screen (`dfcf009`). Seen.
- Back and Next turn the screen's main list, with a real page count; the volume keys turn the same page; a sideways swipe of three cells turns it when `paging.swipe` is on (`2260719`, `5f05e77`). Installed.
- New note opens New notebook as Pen, or makes a Quick notebook. Seen.
- New menu, 21 Dec: the New button at the foot of the rail is labelled New and opens a menu (`launcher.rail.new_button: "new"`; `""` brings back New notebook): Task, Inbox line, Notebook, Quick note, Event and Diary page. Task and Inbox line open the New task screen (`ui/newtask/NewTaskScreen.kt`): a title typed with the keyboard, Task or Inbox, a due day (no date, today, tomorrow, next Monday) and Pick for today; Add sends one request, clears the field for the next one, and says what happened. A task goes to the tracker's own create route as `kind: task`; an Inbox line to the launcher API's capture route. Both routes are new keys under `actions` in `mux.local.yaml` (`create`, `create_body`, `capture`), read in Mux's code over ssh, not guessed. Event opens the calendar app's new event screen with Android's documented insert intent; on the tablet that is Google Calendar. `mux/NewTask.kt` is tested. Installed with `mux.local.yaml` pushed; nothing has been sent to μx, by Claude or the owner.
- The top of the rail is a list in `config.yaml` (`launcher.rail.top`) of menus and shortcuts, built on 17 Dec in place of Tune, Light, the refresh mode button and Clean. Light (Bright, Soft, Custom, Off), Refresh (the five SDK modes), Memo (the Boox calendar memo), Claude (open, New chat, Artifacts, Code, Usage), Duet (open, Text Claude, Talk to Claude), Apps (Pinned apps, All apps) and Tools (Wireless debugging, Start Shizuku, Open Shizuku, NaviBall, Developer options). A menu opens beside its button; a row runs a shortcut. The apps screen has a Pinned tab. `shortcuts/ShortcutRunner.kt`, `ui/home/RailMenu.kt`, `settings/RailCheck.kt` (tested). The kinds of shortcut and where each value was read from are under "Rail menus and shortcuts" in the design README. Installed, not tried: no menu has been opened on the tablet, by the owner or by Claude. The NaviBall actions were tried with `adb` and work.
- To check on the tablet: each menu opens beside its button in both orientations and closes on a tap outside; Bright and Soft give a sensible light (their values are the launcher's own, in `eink.front_light.presets`); Start Shizuku starts it; the Claude links land on the right screens; Text Claude and Talk to Claude open Duet only, until the launcher is the Home app. Wireless debugging opens Developer options until `make grant-secure-settings` is run once.

### Search

- The header search finds notebook titles and app names; results take the place of the screen, paged; opening a result or Back clears it (`30ad8cb`). Installed, not tried.

### Notebooks

- The Notebooks view on Home: Recent (newest first, 12 a page, with thumbnails), Pinned (the Notes favourites) and Folders. Notebooks in the recycle bin are left out (`dfcf009`, `a811e84`). Seen.
- Quick makes a notebook named by `quick_pattern`. `notebooks.default_tab` is read.

### New notebook

- One pick per level (Area, Topic, Kind, Stamp) builds the name; presets fill the levels and `@last` takes the last notebook made. The notebook goes in the Notes folder at Area / Topic when that folder exists (`a05afa6`). Seen.
- Recent names and typed entries for Area, Topic and Kind, kept in the app's preferences (`d8550fd`). Recent names is seen (empty); a Create followed by a tap on a recent name has not been tried, nor the New row.

### Apps

- App groups on Home and the All apps screen (rules and letters changed on 22 Dec, see above), with Keyboard and Launcher in the System group and grey app icons (`a3de10c`). Seen on Home; All apps is not in the screenshots.
- The launcher counts the apps opened from it; `sort_all` orders All apps; a cut group shows pinned apps first; collapsed and tabs layouts; press and hold pins or unpins (`d3dbf12`, `5f05e77`). Installed, not tried.

### Today, Tasks and μx

- Today: Day, Duties, Tasks and Overdue, then Tomorrow, Coming and Unscheduled. Day, Tomorrow and Coming read Mux's Today module; the Day widget merges it with the tablet's calendar, shows a shared event once, marks done and missed entries and says when the day is ended (`7c11e53`, `4794691`). Seen.
- Tasks: the five μx lists (Tasks, Waiting, Someday, Projects, Duties), paged, with a saved copy for when the network is down (`dd7aeaf`). Seen.
- Sign-in with a native form, keeping only the session cookie. The panel tells apart a refused password, a gateway refusal and an unreachable server (`f7fe4d8`). Sign-in and sync work on the tablet with the Cloudflare VPN on.
- Ticking a task done and reopening it; projects, goals and milestones cannot be ticked (`6daad91`). Installed, never sent to the real server.
- Home's canvas of μx widgets: Day, Waiting and Duties beside Tasks, Projects and Coming (`d8fc714`). Seen.
- Every private Mux detail lives in `mux.local.yaml` on the tablet only; `make push-mux-local` puts it there with owner-only access.

### Diary

- The Diary screen: today's page on the left, the week's events on the right, a month that marks written days, and Entries (`7c11e53`). Seen in both orientations before the pen page.
- Writing the page in the launcher with the pen (`e4b644b`, `diary.write_in: launcher`): `TouchHelper` from `onyxsdk-pen` 1.5.9 on a SurfaceView, falling back to ordinary stylus events. Undo, Clear (two taps), Today and Notes; the eraser end takes whole strokes. One plain-text file a day in the app's own folder. Tried by the owner on 21 Dec: the pen writes, and Undo and Clear work. Not yet reported: whether the clock still changes while the page is up, lag, and a page read in the other orientation.

### Colour and icons

- The owner's colour system (twelve greys and eight muted accents) is in `config.yaml` under `launcher.colours`, and every colour the app draws is a swatch named in a setting (`548b9e1`). Greys are drawn neutral unless `tint_greys` is on; `eink.colour: none` draws everything in grey; text is carbon ink (#191919). Installed; the owner has not looked.
- The launcher's own icons draw in Tabler or Phosphor (regular, bold, fill) as `icons.set` says (`937ecbd`). Installed.
- `grid.show_overlay` draws the cell grid. Installed.

### Design canvas

- The C3 boards, the Header options and Header as chosen boards (PRs #10 and #11), and the Type and Fonts boards.

### Rules and records

- Every string the app shows writes "μx"; keys, file names and code keep `mux` (16 Dec).
- Never guess an intent key or URI: read the documents or the decompiled code (14 Dec).
- The design README records the device measurements, the Notes routes, the Mux integration as built and the Onyx SDK wiring.

## Where things are in the code

Paths are under `app/src/main/kotlin/com/tifunction/xo/muxlauncher/`.

- **Frame and navigation.** Every screen shares `ui/screen/LauncherFrame.kt`: the header, the rail, and the content area from row 8. Screens the rail has no button for open through `ui/screen/Navigator.kt`; Back closes them. The rail's Back and Next, the volume keys (`paging.volume_keys`) and the swipe (`paging.swipe`) turn the screen's main list through `ui/screen/RailPaging.kt`; `paging.wrap` applies to them and to the view pagers.
- **Type.** `ui/type/LauncherType.kt`, with the font in `app/src/main/assets/fonts/`.
- **Header.** `ui/home/HeaderRun.kt` packs the run to the right (a pure, tested function). `ui/home/FramedHeader.kt` is the framed style and `LightHeader.kt` the band. The next, notebook, tasks and sync items come from `ui/home/HeaderSources.kt`; tasks and sync are left out when Mux is off or not set up. With every item built the framed run is too wide, so the rule that drops items from the left after the date drops next in portrait and the notebook in landscape. Wi-Fi uses `ACCESS_WIFI_STATE` and `ACCESS_NETWORK_STATE`, which do not ask the owner. The micro sign's weight is `logo.mu_weight`.
- **Search.** `search/Search.kt` (tested) and `ui/search/SearchScreen.kt`. Every word must match; a label that starts with the query comes first.
- **Notebooks.** `ui/home/NotebooksView.kt` and `notes/`. `notebooks.default_tab` picks the first tab.
- **New notebook.** `ui/newnotebook`. Pen, Text and Infinite in the New group open it; Quick makes a notebook at once, and `name_builder: false` makes every button act like Quick. `notes/NameBuilder.kt` drops unpicked levels and fills `{n:02}` with the next free number in the folder. A notebook is filed in the Notes folder at Area / Topic when that folder exists, and in the root folder when it does not, because the launcher cannot make Notes folders. Typed entries (`allow_new_on_screen`) and Recent names are kept by `notes/NameMemory.kt`. After create can only open Notes, because the only create route opens Notes' own screen.
- **Apps.** `apps/AppGroups.kt` sorts the apps into the groups in `config.yaml`: members first, then the rules in order, then the rest group. Each group is cut to `rows_portrait` or `rows_landscape`, and `group_order_when_cut` decides what a cut group shows first. `apps/AppOrder.kt` keeps the launcher's own count of apps opened from it, since Android's usage figures need a permission granted by hand. `apps/AppPins.kt` holds pins made by press and hold (`pen.hold_action`, after `pen.hold_ms`). `ui/apps/AppsScreen.kt` is All apps.
- **μx.** `mux/`. Sign-in makes one attempt per tap and never retries, since three wrong passwords lock the account. Ticking uses the routes under `actions` in `mux.local.yaml`; kinds in `mux.no_tick_kinds` cannot be ticked, and when Mux says no, the view title says why. Without the routes under `today` in `mux.local.yaml`, Day, Tomorrow and Coming are made from the lists instead. `mux.sync_on_wake` and `paging.tasks_per_page` are read. Home's canvas is `ui/home/HomeCanvas.kt`; in landscape it starts right of the apps column (`HomeBody.apps`).
- **Diary.** `ui/diary`. The pen page is `ui/diary/InkView.kt`; strokes are kept by `ink/Ink.kt` and `ink/InkStore.kt`. `diary.write_in: notes` brings back the Notes thumbnail and Write button, and `diary.notebook_pattern` names the Notes notebooks.
- **Colour.** `settings/Palette.kt` turns a swatch name into the colour to draw, and `ui/LauncherColours.kt` holds the colours components use. The settings that name a swatch are `colours.ink`, `colours.paper`, `look.accent`, `header.divider_colour` (storm ash), `header.rule_colour` (cloud steel), `grid.overlay_colour` and `logo.ink` in `type.yaml`. Loading stops on a name that is not a swatch. The table and rules are under "Colour" in the design README.
- **Icons.** `ui/icons/`. `icons.set` picks Tabler or Phosphor; `icons.phosphor_weight` has regular, bold and fill in `tools/icons.json` (thin, light and duotone draw as regular).
- **Onyx SDK.** `eink/Onyx.kt`, and `LauncherApp.kt` for the start-up calls. Shortcuts run through `shortcuts/ShortcutRunner.kt`; the rail menus are `ui/home/RailMenu.kt`.

## Left to do

In a suggested order. The owner decides.

1. **Try the 17 Dec build on the tablet**: the rail menus and shortcuts, and the pen diary page (checks under "Your to-dos" and "Rail and paging").
2. **The calendar memo and the Claude page** (see "In progress").
3. **Make the launcher the Home app**, then test a reboot and the Home button on the Boox taskbar. Other Boox launchers warn that a firmware update can reset the choice.
4. **The tablet pass of the 16 Dec work, in both orientations** (checks under "Your to-dos").
5. **Mux API**: deploy and test it in Mux, then switch the launcher to the snapshot, the item actions and capture. That unblocks a capture field and the Inbox widgets.
6. **Fix the problems found in review:**
   - The header says "No events today" beside a Day widget full of events: it means none left today. Show tomorrow's first event instead.
   - Tiles and the Diary say "1 pages": `pages_count` and the `meta_*` strings in `text.yaml` need a singular form.
   - On New notebook the rail highlights the screen it was opened from.
   - The clock runs on a timer that may stop in deep sleep. The system's minute broadcast would fix it and follow time zone changes.
   - With every header item built, the framed header's run is too wide; next drops in portrait. Shorten `items_portrait` and `items_landscape`. The test meant to catch this uses an old list.
   - A sync that failed hours ago looks almost the same as a fresh one, and nothing starts a sync by hand.
   - The row strokes were too heavy (owner, 16 Dec). Changed on 17 Dec: a row's rule is 2 device pixels and an empty row's is dotted (`launcher.rules`). For the owner to confirm on the tablet.
   - `look.invert_selected` is loaded and nothing reads it.
   - With the VPN off, sync shows only "Saved copy" and does not say the gateway stopped it.
7. **Settings and appearance module.** The owner asked for it on 16 Dec with a stroke weight and colour option, and chose the widest first version: appearance (stroke weight and colour per kind of line, palette, fills, text and chrome scale), the header (style, items, clock size) and Home (blocks, app group rows). It opens from a gear on the rail and a "Launcher settings" row in the System group. The chat stopped while Claude was reading code; nothing was built.
8. **E-ink refresh settings**: a full refresh every so many page turns and on return to Home (`eink.full_refresh_every`, `full_refresh_on_return`).
9. **Diary, if the pen works**: export pages to PNG or PDF (removing the app deletes them), more than one page a day, and pressure in the line (pressure is already saved, only not drawn).
10. **App icon matcher** (`icons.match_order`), which needs the full Tabler and Phosphor sets in the app.
11. **Widgets with no source yet**: Inbox, Habits and Focus on Today; Inbox, Plan and Diary on Home; the Device panel under the apps in landscape; the header's μx add field and its Add, Timer and Edit canvas buttons. Front light and refresh mode header items now have a source in `eink/Onyx.kt` but are not built.
12. **Notes routes still to settle**: whether the create request can set the type and template or skip Notes' own create screen; creating a notebook inside a folder; the `OPEN_NOTE` route to the Notes library; the `QUICK_NOTE` action, found and never run.
13. **Canvas**: republish the component sheet, whose caption still says 62 px; redraw the C3 screen boards with the chosen header on 75 and 55 rows; carry the hand edits of `C2-today-portrait` into the generator.
14. **Docs and licences**:
    - The design README's opening still says there is no app code and two draft YAML files.
    - `scripts/mux.local.example.yaml` says to leave the access token empty only when no gateway stands in front of Mux, which contradicts the VPN set-up.
    - PR #15's description stops at 16 Dec afternoon.
    - `THIRD_PARTY_NOTICES.md` lacks Phosphor (MIT) and the Onyx SDK and its libraries. The Onyx SDK has no stated licence (Onyx demo issue 120).
    - Tachyon's patterns were offered for the README on 14 Dec and not written.
15. **Build and tools**:
    - The install script prints "Permission denied" when it removes the APK it copied to Windows; the install itself works.
    - No arm64-v8a ABI filter yet.
    - The SDK and `mmkv` come over plain HTTP from Boox's server, an accepted risk.
    - The pen SDK took the debug APK from 30 MB to 53 MB.
16. **Settings loaded and not read**: the keys for the earlier boards (`home.concept`, `home.blocks`, `look.theme`, `look.units_*`, `look.invert_selected`, `type`, `size.chrome_scale`, `status.layout`, `status.date_rows`, `status.clock_refresh`), `home.orientation`, `size.touch_min`, `look.rail_width_dp`, `eink.full_refresh_every`, `eink.full_refresh_on_return`, `eink.typing_refresh`, `eink.animations`, `pen.side_button`, `pen.hover_preview`, `notebooks.source`, `notebooks.export_folder`, `notebooks.new_note_template`, `mux.mode`, `mux.panels`, `mux.capture`, `mux.web_contrast`, `mux.offline: hide` and `mux.url`.

## Suggestions for improvement

From the review of the owner's screenshots on 16 Dec, the colour review, the look at other e-ink launchers and the Onyx SDK research. None of these is built unless it says so.

### The review's main point

- Stop adding features until one pass on the tablet in both orientations is done. Nearly all the 16 Dec work was unseen when the review was written, and the Onyx and pen work followed it uninstalled.

### Screens

- Draw only rows that hold something. Most of every screen is empty ruled rows, and Tasks is a page of blank boxes.
- Give a tap visible feedback at once, by inverting the pressed row, and make tickable rows 3 cells high. Rows are 33 dp, under the 48 dp in `size.touch_min`.
- Stop repeating Day, Tasks, Duties, Waiting, Projects and Coming on two or three screens. Make Home the notebooks plus a short "Now" panel, and leave the full lists to Today and Tasks.
- Notebooks: show the latest notebook large and the rest as rows with full titles. Six-cell thumbnails cannot be read and titles are cut.
- Apps: replace the three groups on Home with about eight pinned apps. Show text or a monogram instead of grey bitmap icons, or the themed monochrome layer where an app has one.
- Keep black fill for selection and the one main action; make widget titles bold capitals over a rule. That removes about seven black bars a screen.
- Use one accent for exceptions only (overdue, missed), as a filled marker. For example eucalyptus sage for ticked tasks and terracotta clay for missed entries.
- Rename "Canvas" on Home; rename the rail's Back and Next to Prev and Next; keep one pager and hide it at "1 / 1"; put a chevron on strips that page; use one rule for the right end of a widget strip.
- Rework Coming: group it, drop the repeated times and include calendar events. Add a "now" line to Day.
- New notebook: put the presets at the top as one-tap create buttons; remove the Type, Template and Folder rows that look tappable; give Create a clear disabled look until there is a name.
- Header: even out the gaps; show exceptions only (Bluetooth off, low storage) so the mAh figure does not redraw every minute; let a tap on Wi-Fi or the date open those Boox settings.
- Tick a task at once and queue the request; mark stale data and make the sync line a tap to sync.

### Features other e-ink launchers have

- A capture field, typed or handwritten, into the μx Inbox. It is the largest missing action. The Mux API has a capture route waiting.
- "Continue reading": the last book and its progress from the Boox metadata provider, opening in NeoReader.
- A way back to the stock launcher, and entries for Library, Storage and Boox settings.
- Notifications as text beside the app name.
- App info, Hide and Uninstall in the hold menu; app shortcuts (but not Android widgets, which draw badly on e-ink).
- Search tasks, events, books and settings as well.
- A μx day summary on the sleep screen.
- Hide the Boox taskbar from the launcher; the SDK names two calls, untried.

### Code

- Change settings without a rebuild: read an override file from the tablet, as `mux.local.yaml` already is, or build the Settings screen.
- Check every enum-like setting at load (`eink.colour`, `header.style`, `logo.colour`, the refresh modes), so a typo stops loading instead of falling back.
- Load the app list as Tachyon does: a snapshot file for a quick start after a reboot, and listen for installs and uninstalls.
- Ignore taps for 500 ms after launching an app, so a second tap on a slow panel does not land on the next row.
- Keep the session cookie in the Android Keystore.
- Keep every Onyx call behind the wrapper in `eink/`; the pen view and `LauncherApp.kt` reach past it.
- Snap greys to the panel's 16 grey levels.
- Split the plain-Kotlin parts (YAML loading, grid maths, naming) into a `:core` module with fast tests.

## Parked

- **Clock ghosting** (15 Dec). The framed header's white clock on black raises the risk.
- **Accent colours on the panel** (15 Dec). The accent is carbon ink, so no accent shows yet.
- **How the refresh modes behave on the panel**, including Regal on a page of thumbnails. Partly unparked by the refresh mode button.
- **Settings and appearance module** (16 Dec). Stopped before any code; scope agreed (see "Left to do").
- **Bringing the GLM app into the launcher.** No design yet.
- **A raw-drawing scratch strip on Home.** Cheap to build if the diary pen works.
- **Live μx web pane** (concept B). Less pressing since the 17 Dec decision.
- **A device token in Mux.** Left to the owner on 17 Dec, since it would change how Mux signs people in.
- **Google Keep reminders.** Never looked at.

## Your to-dos

### On the tablet, in both orientations

- **Rail menus**: each Refresh mode acts, the five names match the E-Ink Centre's, and the mode survives leaving and returning to the launcher. Then the other menus, as listed under "Rail and paging". Run `make grant-secure-settings` once first, or Wireless debugging opens Developer options. If an Onyx call seems to do nothing, logcat with the tag `Onyx` shows why.
- **Diary pen** (writing, Undo and Clear work, 21 Dec):
  - the clock, buttons and rail still update while the page is up;
  - no lag, and the line stays the same after you lift the pen;
  - a page written in portrait reads properly in landscape.
- **New menu** (the New button at the foot of the rail): add a throwaway task with a due day and Pick for today, check it in μx and that it shows in the launcher's lists after the sync; add a throwaway Inbox line; then Notebook, Quick note, Event (opens Google Calendar's new event screen) and Diary page. Check the menu sits beside the button in both orientations.
- **Header**: the last notebook opens on a tap; the sync item; the mAh figure against "Charge counter" in `adb shell dumpsys battery`; turn Wi-Fi and Bluetooth off and on and watch the items follow.
- **Search**: notebooks on the left, apps on the right; opening a result or Back clears it.
- **Rail**: Back, Next and the count; the volume keys; a sideways swipe (turn `paging.swipe` on first).
- **Apps**: the All apps screen; hold to pin and unpin; `sort_all` set to recent and most used; `group_layout` set to collapsed and tabs.
- **New notebook**: make one with Create, then see it under Recent names and tap it; the New row for typing an entry (on the lists' second page).
- **Tasks**: tick a throwaway task, check it closed in μx, then tap again to reopen it, before ticking a real one.
- **Colour**: whether carbon ink text (#191919) reads as black, the header slashes, the black accent buttons and the strip under the taskbar; then a grey with `tint_greys: true`.
- **Diary in both orientations again**, now that it holds the pen page.
- **Make the launcher the Home app** (Settings > Home app), then reboot, and press the Home button on the Boox taskbar.
- **Exclude the launcher from App Freeze and background management**, so Home brings back the running launcher and frozen apps do not vanish from its lists.
- **Delete the "launcher-test" notebook** in Notes, left from the 14 Dec route test.
- **Auto-rotate is off** on the tablet (fixed in one orientation). Check whether you meant to leave it that way.

### Decisions only you can make

- The real taxonomy for notebook names: levels, entries, separator and date format.
- Which notes app holds the notebooks, and what Quick opens.
- Where a day's handwriting lives: the launcher's own page, the Notes notebook, or the Boox calendar memo.
- The layout and order of the app groups, and the real list of pinned apps.
- Which of the review's suggestions to build, and in what order.
- Rule thickness: 2 dp or 2 device pixels.
- Where the unused swatches go, if anywhere.
- Slate or neutral greys by default. You chose slate with a neutral set to compare; the app ships neutral (`tint_greys: false`).
- Fit Home above the Boox taskbar, as now, or try hiding the taskbar.
- Whether "text and chrome scale separately" stays a rule. `size.chrome_scale` is not read, and the C3 boards dropped the chrome scale.
- How to reach the Type and Fonts screens once Tune leaves the rail, if you still want them.
- Whether the Bluetooth item should count connected devices (needs the Nearby devices permission).
- Where the rail starts: level with the widgets' strips, with the title's words flush right (`rail.start: strips`, the default), or level with the title's text (`title`).
- A device token in Mux, or the session cookie as now.
- Whether the Settings and appearance module is still wanted, with the scope you chose on 16 Dec.

### Mux, accounts and files

- Run the deploy prompt from the 17 Dec chat in a session in the Mux repository, so the launcher API is merged, deployed and tested. Then the launcher can switch to it.
- Optional: a Cloudflare Access service token in `local/mux.local.yaml`, so the tablet reaches μx with the VPN off. Then `make push-mux-local`.
- Confirm the Boox screen size in the browser for Mux (a Mux-side record).
- Copy any level entries typed on New notebook into `taxonomy.yaml` to keep them.

### Pull requests

- Three are open against `main`: #13, #14 and #15. #14 carries #13's crash fix and #15 carries #14, so merging #15 covers all three. Then close #13 and #14.

### On the PC

- Turn the Cloudflare VPN on the tablet off when adb cannot see it; wireless debugging then needs turning on again.
- Watch Face Studio ships an old adb (30.0.5) that can shut down the shared adb server. Keep it closed, or uninstall it.

## Decisions made

- 14 Dec: never guess an intent key or URI. Ignore the Tasks widget question (later replaced by the Tasks screen).
- 14 Dec: the header logo is the Mux wordmark, not the mark alone.
- 15 Dec: start building before the untested tablet checks; leave refresh modes, clock ghosting and accent colours until later.
- 15 Dec: package `com.tifunction.xo.muxlauncher`. Keep Compose. Read YAML with kaml.
- 15 Dec: update CLAUDE.md in the same commit as a change, push after every commit, open pull requests against `main`, check the tablet once a chat and install UI changes.
- 15 Dec: the header as the owner drew it; then the framed header as the default, with a heavier micro sign.
- 16 Dec: the launcher reads the Mux data that exists and changes nothing in Mux. Sign in with the form and keep the cookie; private details in a tablet-only file.
- 16 Dec: Tasks is a fourth place on the rail. Diary holds the handwritten page and the week's events, one notebook per day.
- 16 Dec: every string the app shows says "μx". Reach μx through the Cloudflare VPN app. When the tablet is missing, ask "Cloudflare tunnel disabled?" first.
- 16 Dec: the owner's colour system is the only source of colour.
- 16 Dec: the Settings module opens from the rail and the System group, and its first version covers appearance, header and Home.
- 16 Dec: add `onyxsdk-device` and wire Light, refresh mode and Clean (lifting the 15 Dec parking of refresh modes).
- 17 Dec: write the diary page in the launcher with the pen.
- 17 Dec: the launcher stays Mux's native client; add a read and write API in Mux.
- 17 Dec: remove Tune, Light and Clean from the rail; add Calendar memo, Claude and Claude Duet; light presets; nested rail menus; wireless debugging, Shizuku and NaviBall buttons.

## Chats reviewed

Times are AWST.

| Chat | When | What it covered |
|---|---|---|
| fd054521 | 14 Dec 18:13 to 20:49 | Step 1 device checks (PR #3) and a first look at Mux |
| 11b96468 | 14 Dec 20:49 | A Mux task pasted here by mistake; nothing done |
| 06ce6671 | 14 Dec 22:55 to 23:02 | Mux and four outside repositories read for ideas |
| 42d4f23b | 15 Dec 17:30 to 16 Dec 00:18 | Steps 2 to 5, the tablet script, the header as chosen and the framed header |
| 16b89a02 | 16 Dec 00:22 to 11:52 | Notebooks, Today, Tasks and Diary, sign-in, μx strings, the Makefile, four phases built unattended, the Today module |
| aa406a14 | 16 Dec 12:59 to 16:14 | Stroke weight and the Settings module; stopped before any code |
| 25675be3 | 16 Dec 17:20 to 22:59 | The rest of the work unattended, adb reconnects, the Cloudflare finding, the install |
| ada8fbe0 | 16 Dec 22:28 to 23:06 | The colour system, with a three-angle review |
| 77710297 | 16 Dec 23:08 to 17 Dec 07:24 | Critical review, UI and UX suggestions, Onyx SDK research, the Onyx rail buttons and the pen diary |
| d8b266f9 | 17 Dec from 14:51 | Mux app or native client, the calendar memo, a Claude page, the Mux API, the rail menus and shortcuts (`65dc45f`) |

The claude.ai chats that built the canvas could not be read from here. Their results are in PRs #1, #2, #4, #10 and #11 and in the design README.
