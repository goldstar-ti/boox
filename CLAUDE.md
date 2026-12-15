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

## Rules that are easy to break

- The artboards are generated. Edit `tools/build_boards.py`, never a `.dc.html` file. A rebuild overwrites them.
- The owner edits boards by hand on the canvas. Before publishing a board, read the live file and carry any hand edit into the generator. `C2-today-portrait.dc.html` on the canvas has hand edits that the repo copy lacks, so do not publish that file.
- Publish to the canvas as a patch of the changed files only. `project/ds/` lives on the canvas and is in `.gitignore`. Do not commit it.
- This repo is public. Mux is a separate web app kept in its own repository. Name it only as "Mux" with general module names. Never write its address, and keep `mux.url` a placeholder. Sample content on boards and in YAML stays generic.
- No secrets in any file.
- Every string the app shows comes from `text.yaml`, and every setting from `config.yaml` or `type.yaml`. Do not hard-code either in Kotlin.

## Design constraints the app must keep

- Device: 1860 x 2480 pixels, Kaleido 3, Android 16. Artboards are 992 x 1323 in portrait and 1323 x 992 in landscape. Both orientations are designed.
- Layout is a cell grid: 60 x 80 cells in portrait, 80 x 60 in landscape, one cell 62 device pixels. Components take whole cells.
- Nothing scrolls. Lists page. No animation.
- Black and white first. Rules are 2 device pixels at the least.
- Notebooks take the most room on Home. The rail is on the right for a right-handed stylus.
- Text and chrome scale separately.
- The header was chosen on 15 Dec 2026: logo and date on the left, the other items packed to the right, hung from the top of the logo, with grey slashes between them and the header rule right under the band. It is drawn on the two Header dividers boards (version 7) and specified under "Header, as chosen" in the design README. Its settings are in `config.yaml` under `launcher.header`. The C3 screen boards still draw the earlier header.
- Type is Roboto Flex with nine roles, each a set of axis values in `type.yaml`. The logo in the header is the Mux wordmark (micro sign and mark), a vector drawing. The owner chose the wordmark over the mark alone.

## Writing style

For board text, YAML comments, docs, commit messages and replies to the owner:

- Australian English spelling.
- Headings and labels use literal wording that names what is under them. No metaphors.
- No emojis. Plain, direct sentences.

## Where the work stands

Done: the C3 design (Home, Today and plan, Diary and review, New notebook, Type, Fonts, a component sheet), the four YAML files, and step 1 below: the device checks with `adb`, recorded under "Measured on the device" in the design README.

Not done: any Kotlin. Still untested on the tablet: Home after a reboot, refresh modes, clock ghosting and accent colours.

## Suggested order for the app

1. Done on 14 Dec 2026. Settle the device questions with `adb` (see "Open questions to settle on the device" in the design README): the real density and size, whether a third-party app can be the default Home app, and whether the Notes app can be opened or asked to create a notebook from another app.
2. Create the Android project at the repo root with one `app` module: a Compose activity that declares the HOME and DEFAULT intent categories, with animations off.
3. Load `text.yaml`, `config.yaml` and `type.yaml` into typed Kotlin classes, with a test that the shipped files parse.
4. Build the cell grid as a layout that places components by column, row, width and height in cells, and draw the header and rail from the C3 Home board.
5. Map the nine type roles to Roboto Flex variation settings.
6. Add the app list and app groups, then notebooks through the Boox Notes routes in the design README (list from its content provider, open by ID, create by name and folder).

Treat this order as a starting point. The owner decides.

## Questions the owner has not answered

- The real taxonomy for notebook names: levels, entries, separator and date format.
- Which notes app holds the notebooks, and what Quick opens. The built-in Notes app can be listed, opened and asked to create a notebook, but only through undocumented routes.
- The layout and order of the app groups (Boox, Apps, System).
- The real list of pinned apps.
- Whether Mux can expose a small read-only summary for the launcher's widgets.
- Whether the header rule in the app should be lighter, as the owner drew it by hand under the chosen header on the portrait Header dividers board.
- Whether the Bluetooth item should count connected devices, which needs the Nearby devices permission.
