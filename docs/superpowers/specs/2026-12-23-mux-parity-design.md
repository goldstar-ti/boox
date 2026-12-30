# μx parity in the launcher

## Context

The owner thought of building a native Mux app, then saw the launcher is halfway there. The launcher should run beside the μx web app, on the same data, as a full client: everything the web app does, not the read-only lists and three writes it has now (tick or untick, new task, Inbox line).

Why (my reading): the installed web app on the Boox is a poor fit for e-ink and the pen. The launcher already has the frame, the widgets, paging, the Onyx refresh calls and the μx sign-in.

What already exists:

- **The launcher.** `mux/MuxClient.kt` (HttpURLConnection, session cookie, access headers) and `mux/MuxStore.kt` read 11 tracker grid routes plus Today's `day.json` and `coming.json` (`mux.local.yaml`). It keeps a saved copy and writes close, reopen, create and capture. Check-ins and habits are read from Mux's screen routes (`mux/MuxCheckins.kt`).
- **In Mux** (its own private repository; nothing private from it goes in this public repo):
  - The launcher API v1 has been live since 17 Dec: `about.json`, `snapshot.json`, `items/{id}/{done|reopen|pick|unpick}` and `capture`. STATUS.md wrongly says it is not deployed.
  - Device tokens work only on `/x/<plugin>/api/` paths.
  - About 120 routes across 12 modules, many of them JSON for Mux's own screens.
- **Mux's decisions.** Two of Mux's decisions say no Mux screen is built twice. Parity reverses that, so Mux's log needs a new decision.

## Decisions taken with the owner (23 Dec 2026)

- **Scope:** daily use first: Inbox, Today, tasks and projects, Diary, Check-ins, Routine, Notes, Reviews. The setup screens (kind wizard, custom fields, Settings, feeds, reminder rules, export, the workbook) are decided once the rest is done.
- **Offline:** small writes queue in an outbox and are sent when μx can be reached: ticks, picks, Inbox lines, check-in answers and routine ticks. Edits to an item, appointment or note need a connection.
- **Approach C:** in the end, every module is a versioned API in Mux (`/x/mux/api/v1/`) and native screens in the launcher. Until a module is native, the launcher opens its μx web page in an in-app browser, so everything can be reached from day one.

Approaches considered:

| Approach | Verdict |
|---|---|
| A. v1 API per module, device token, native screens | The end state. It cannot break when Mux's screens change, and it needs no password or VPN on the tablet. |
| B. Mux's existing screen routes with the cookie | Rejected. It breaks whenever a Mux screen changes, it keeps the password, the cookie and the VPN, and it undoes the reason Mux's API was made. |
| C. A, with web pages for modules not yet native | Chosen. Everything is reachable now, and modules go native one at a time. |

## Goals, non-goals, anti-goals

- **Goal:** every daily μx action can be done in the launcher, on data the web app shows at once, and the reverse.
- **Non-goals for now:** the setup screens built natively (they open as web pages); push notifications (μx's reminders stay with the phone and the web app); Undo and the Bin in the launcher.
- **Anti-goals:**
  - The launcher must never hold rules of its own that can disagree with μx. Every write goes through a μx service, as Mux's API rules require.
  - No scrolling screens and no animation in the native parts.
  - Nothing private about Mux goes in this repo: addresses, routes and tokens stay in `mux.local.yaml`.

## Who builds what

- **Mux side.** Per module: v1 routes that call the module's own services, shapes added to Mux's `docs/design/launcher-api.md`, and an e2e spec. This repo's session writes a brief for each module and commits it to the Mux repo on a branch, at `docs/plans/launcher-parity-<module>.md`. The owner runs it in a session in the Mux repo, which builds, deploys, tests and records the new D-n. This session does not deploy Mux.
- **Launcher side.** All Kotlin here. Shapes are read from the deployed route's code and `launcher-api.md`, never guessed. The branch is `mux-parity`, stacked on `indicators`, with its own release `apk-mux-parity`.

## Milestone 0: the base (launcher only; Mux has what it needs)

0. **The gateway's service-token policy (the owner asked Claude to add it, 23 Dec).** It is not there yet. It is added through the Cloudflare API with the owner's API key.
   - Where the key lives: no environment variable, `wrangler` or `cloudflared` config was found on this machine, so the owner says where it is at the start of the work. Its value is never printed, written to a file in the repo or put in memory.
   - Read first, change nothing: the Access applications and policies for the μx host, and the service tokens that already exist (the token made for another app may be one). Take every endpoint and field from Cloudflare's API documentation, not from guesses.
   - Add a Service Auth policy that lets one service token through. Reuse an existing token or make one named for the launcher; the secret is shown once and goes straight into `local/mux.local.yaml`.
   - Scope: the whole μx host, so the in-app web pages work without the VPN app too. μx's own sign-in still guards every page; the token only gets past the gateway.
   - Show the owner the exact change (application, policy, token name) before applying it. Afterwards, read it back and test from the tablet with `adb shell curl` and the VPN off.
   - Check in Cloudflare's documentation whether a request let through by a service token gets the gateway's cookie, which the WebView needs for the requests after the first. If it does not, the web page screen adds the two headers to every request it can.
   - Record it in Mux's decision log via the M1 brief, and update the tablet memory note: with the policy in place, the VPN app is no longer needed.

1. **Device token.**
   - `mux.local.yaml` gains `token:`. Update its shape in `scripts/mux.local.example.yaml` and `mux/MuxLocal.kt`.
   - `MuxClient` sends `Authorization: Bearer <token>` on API paths, with the access headers it already sends.
   - The cookie is kept only for the web pages.
   - The owner makes the token under App tokens on μx's Devices page.
   - Check from the tablet with `adb shell curl`, not from the computer.
2. **Read the snapshot.**
   - `MuxStore.sync` makes one `snapshot.json` request in place of the 13 routes. Saved lists map to `views`, and the six dated lists to `dated`.
   - The saved copy stays.
   - Check `about.json` first. An unknown major version shows a notice and keeps the saved copy.
   - Every widget that reads `MuxStore.list(key)` keeps working.
3. **Writes through v1.** Ticks become `items/{id}/done|reopen`, plus `pick` and `unpick`. The Inbox line goes to `capture`. Create stays on the tracker route until M1 gives it a v1 route.
4. **Outbox.**
   - New file `mux/MuxOutbox.kt`: a JSON file in the app's folder of pending writes, in order, each with its kind, item id and the time it was made.
   - It is sent at the start of every sync and on a write made while online.
   - A row with a pending write shows it as pending, with the wording from `text.yaml`.
   - When Mux answers 400, 404 or 409, the entry is dropped with a notice. A network failure keeps it.
   - Unit-tested.
5. **The web page screen.**
   - New file `ui/web/MuxWebScreen.kt`: an Android WebView in the launcher's frame that opens a μx path. Sign-in uses μx's own form inside it, and the cookie stays in the WebView's cookie store.
   - Before building on it, check how the WebView gets past the access gateway: the service-token headers on the first load, and whether the gateway then sets its own cookie for the requests that follow. Read the gateway's documentation; do not try things until one works. If that fails, the fallback is the VPN app for web pages only.
6. **Module list.**
   - `launcher.mux_modules` in `config.yaml` lists each μx module and whether the launcher shows it `native` or `web`. The web paths live in `mux.local.yaml` under `pages:`.
   - A μx menu on the rail (in `rail.menus`) lists the modules. A native module opens its screen and a web module opens the web page screen.
   - Each milestone flips its modules to native.
   - `settings/RailCheck.kt`-style checks run when the files load.
7. **Docs.**
   - Fix the "not deployed" line in STATUS.md, and add a "μx parity" section with this milestone list.
   - Add a "μx parity" section to the design README.
   - Update CLAUDE.md's summary.

## Milestones 1 to 5: one module group each

Each milestone has the same five steps:

1. The Mux brief.
2. Deploy and test in Mux.
3. A mock-up board for the owner to choose from, as with the D boards.
4. Native screens and widgets.
5. The module flipped to `native`.

| # | Modules | μx v1 routes the brief asks for | Launcher screens |
|---|---|---|---|
| M1 | Inbox, items | Inbox list, next, process one or many, sleep until; item get, create any kind, edit fields; kind and field schema (the field-by-type grid and custom fields) | Inbox processing one line at a time; an item page drawn from the kind's schema (dates, status, priority, waiting and chase, contexts, estimate, checklist, child items, custom fields), so a field added in μx shows up without a launcher change |
| M2 | Today | next card with its rule, context get and set, plan my day, act on day entries, end and reopen the day | the Today screen made whole: next card, context, Plan my day, End the day |
| M3 | Diary | events and chips for a range, appointment create, move and edit, series "this and later", feed event hide and copy | week grid with editing, new appointment, series choice |
| M4 | Check-ins, Routine, Reviews | start, answer a step, finish and skip; routine day and line ticks; review due, start, act, answer and skip; history and charts as data | one screen for a sitting, a step at a time with pen-sized chips; routine ticks; history as tables and simple charts |
| M5 | Notes | notebooks, list, read, save with a conflict check, daily note, append, links | notebook list, a note page with typed text (Markdown kept as text), daily note, links |

After M5, the owner decides on the setup screens: native, or kept as web pages. The logo versions sync, Undo and the Bin, and notifications are decided then too.

## Critical files

- `app/src/main/kotlin/com/tifunction/xo/muxlauncher/mux/`:
  - Existing: `MuxClient.kt`, `MuxStore.kt`, `MuxLocal.kt`, `MuxModels.kt`, `MuxCheckins.kt`.
  - New: `MuxOutbox.kt`, plus one file of models per module.
- New: `ui/web/MuxWebScreen.kt`, and a screen folder per module under `ui/`.
- `ui/home/Rail.kt` and `ui/screen/LauncherFrame.kt` (the μx menu and navigation).
- `design/launcher/yaml/config.yaml` (`mux_modules`, `rail.menus`) and `text.yaml` (every new word).
- `scripts/mux.local.example.yaml` (`token`, `pages`, new v1 paths).
- `design/launcher/STATUS.md`, `CLAUDE.md`, `design/launcher/README.md`.

Reuse:
- `LocalLauncher.current.colours` and `LocalWidgetLook` for all chrome.
- The `ui/Rules.kt` kinds for lines.
- `ui/widgets/Picker.kt` and `SliderControl.kt` for controls.
- `ui/newtask/NewTaskScreen.kt`'s pattern for typed entry.
- The paging used by the lists.

## Verification

- Unit tests (`JAVA_HOME=$HOME/tools/jdk-17.0.21.1+2 ./gradlew :app:testDebugUnitTest`):
  - Parsing against fixtures copied from each route's documented shape.
  - The outbox: order, drop on 4xx, keep on network failure.
  - The module list checks.
  - The schema-driven item page's field mapping.
- On the tablet (check `adb devices` once; if it is not there, ask "Cloudflare tunnel disabled?"):
  - `make push`, then `make push-mux-local` with the token.
  - Sync once with Wi-Fi.
  - Tick with Wi-Fi off, turn it on, and see the tick reach μx in the web app.
  - Open a web module from the μx menu and sign in.
  - For each milestone, do every new action and see it in the μx web app.
- On the Mux side: each brief's e2e spec, plus `adb shell curl` with the token from the tablet.
- CI: push after every commit, and `gh run list` is green for `apk-mux-parity`.

## Calls made after the builder check (mine, for the owner to check)

- **The cookie stays until each module's routes exist.**
  - A device token cannot reach Mux's screen routes, and the launcher already uses some of them: create, the check-ins and habits reads, and Today's `act`.
  - Until those routes get v1 equivalents, the native sign-in and cookie stay as a fallback for exactly those calls, so no widget that works now stops working. Create moves in M1, `act` in M2, check-ins in M4.
  - The cookie, and the password form, leave when the last of them has moved.
- **How fresh the data is.** The launcher syncs when a screen opens, when it comes back to the front, and after each write. There is no change feed from Mux, so an e-ink screen is not redrawn on a timer.
- **Retries.**
  - A queued `done` or `reopen` that μx answers 400 because the item is already in that state counts as sent, with no notice.
  - The M1 brief asks μx for a client-made request id on `capture` and on every write that can be queued, so a retry after a lost answer never makes a second Inbox line.
- **Offline sittings.** Answers to a sitting that is already open are queued. Starting a sitting, or finishing one, needs a connection. Whole sittings offline would need ids made on the tablet and conflict handling in μx.
- **Branch.** `mux-parity` is stacked on `indicators`, the current branch, which is 5 commits ahead of `logo-editor`. That keeps the header indicators in, and avoids conflicts in the frame and rail files.

## Left to the builder

- The JSON parser stays with the one the app already uses.
- Outbox file format and retry timing.
- How the WebView screen fits the header and rail.
- Mock-up layouts, which the owner chooses.
