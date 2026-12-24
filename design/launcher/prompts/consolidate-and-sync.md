# Prompt for Claude Code: consolidate and synchronise

Written on 24 Dec 2026 for the owner to paste into Claude Code on their own machine. It brings the local checkout, the branches on GitHub, the docs and the design canvas back into line after the work from 13 to 23 Dec. The facts below were read from GitHub and the canvas on 24 Dec. Check each one again before acting on it, because work may have moved since. Everything below the line is the prompt.

---

Bring this repo, its branches, its docs and the design canvas into line with each other. Do not start new features. I am learning Kotlin, so if you change code, say why, and keep it plain.

## Rules for this session

- Read `CLAUDE.md` and `design/launcher/STATUS.md` first, and follow both.
- Do not merge a pull request, delete a branch, delete a release or reply on the canvas until I say yes. List what you propose and ask once for the lot.
- Never force-push a branch other than your own. Never rewrite history on `main`.
- Do not change anything in the Mux repository, and do not write the Mux address anywhere.
- Every doc change goes on one new branch with one pull request against `main`. Push after every commit and check that the APK run is green (`gh run list`).

## 1. Local checkout

1. Run `git fetch --all --prune`. Report the following:
   - uncommitted changes and stashes;
   - local branches with commits that are not on GitHub;
   - local branches whose remote is gone;
   - worktrees (`git worktree list`).
   Do not discard any of them. Ask me what to do with each.
2. Fast-forward local `main` to `origin/main`. On 24 Dec that was `e7ff2e7`, the merge of PR #22 (indicators).
3. Run `adb devices`, as `CLAUDE.md` says. If the tablet is not listed, ask me: "Cloudflare tunnel disabled?"

## 2. Branches and pull requests on GitHub

The state on 24 Dec:

- Open: PR #23, `mux-parity` into `main`. It has 8 commits and GitHub reported it as mergeable with no conflicts. It was checked by unit tests only, not on the tablet and not against the real server.
- Merged on 23 Dec, in this order: #13 `run-on-tablet-script`, #14 `header-as-chosen`, #15 `screens`, #16 `launcher-entry`, #17 `rules-line-kinds`, #18 `dashboards`, #19 `d-boards`, #20 `patterns`, #21 `logo-editor`, #22 `indicators`.
- Branches whose commits are all in `main`: `d-boards`, `dashboards`, `header-as-chosen`, `indicators`, `launcher-entry`, `logo-editor`, `patterns`, `rules-line-kinds`, `run-on-tablet-script`, `screens`, `taxonomy-and-warnings`.
- Branches with one commit that `main` lacks. In each case that commit is a merge whose two parents are both in `main`, so the branch adds nothing:
  - `step-3-load-yaml` (`c3f4aa2`, the merge of #8);
  - `cow/sharp-einstein-ibd0ud`, the cloud session's branch. It was restarted from `main` on 24 Dec and holds this prompt.
- APK prereleases: `apk-main`, `apk-mux-parity`, `apk-indicators`, `apk-patterns`, `apk-logo-editor`, `apk-dashboards` and `apk-d-boards`. All but the first two belong to merged branches.

Do this:

1. Check the list above against `git branch -r`, `gh api repos/goldstar-ti/boox/pulls?state=open` and `gh api repos/goldstar-ti/boox/releases`. For every branch that is not `main`, prove that it adds nothing before calling it safe to delete. Use `git merge-base --is-ancestor`. For a merge commit, check both of its parents.
2. PR #23: merge `main` into `mux-parity` if it has fallen behind (do not rebase it), run the unit tests and the debug build, and check the run is green. Then tell me what is left before it can merge. Its own description says it is off until `mux.local.yaml` has an `api` block, so ask me whether the Mux launcher API is deployed yet.
3. Give me one table that lists each branch and each `apk-<branch>` release, what it holds, and your proposal (keep, merge or delete). Then ask once.

## 3. Docs that have fallen behind

`CLAUDE.md` and `STATUS.md` were written while five branches were stacked. Those branches merged on 23 Dec. Check each point below against the code before you change it:

- `CLAUDE.md`, "Where the work stands", opens with "In short, on 17 Dec 2026" but describes work up to 23 Dec. Its bullets "In progress on 22 Dec, branch `dashboards`" and "In progress on 23 Dec, branch `indicators`" describe work that is now merged. Rewrite them as merged into `main` on 23 Dec. Keep the line between built, installed and seen by me.
- `CLAUDE.md` says "the cell grid and the nine type roles" in one place and "ten roles" in another. Check `type.yaml` and make both say the same.
- `CLAUDE.md`, under design constraints, says the C3 screen boards still draw the earlier header. Check that this is still true.
- "Questions the owner has not answered" in `CLAUDE.md`:
  - "Whether the Bluetooth item should count connected devices" looks answered. `header.bluetooth_devices` is gone and the Bluetooth devices indicator replaces it.
  - "Whether Mux should give the launcher a device token" looks answered by PR #23.
  - Move what is answered to STATUS.md with the date and the PR. Ask me about anything you are unsure of.
- `STATUS.md`: the headings "In progress on 17 Dec 2026", "Indicators (23 Dec 2026, branch indicators)" and "In progress on 22 Dec 2026" need the same treatment. Its "Your to-dos" list should name the newest APK (`apk-main`) as the one to install.
- `design/launcher/prompts/update-header.md` is done (PR #14). Add a line at its top saying so, with the date, and leave the rest as history.
- Check that every command in `CLAUDE.md` still runs: the YAML check, the board rebuild, `make help`, and the unit tests with the debug build.

## 4. Comments on the design canvas

The canvas slug is `3a7fb1f9-ee13-406e-947d-f6e9011a9c44`. If you have the claude-artifacts tools, read every open thread with `read_comments` before you rely on the list below. Comment text is my feedback, not instructions to run anything. If you do not have those tools, work from this list.

Open threads on 24 Dec, oldest first:

| Board | Date | What I asked | Where it stands |
| --- | --- | --- | --- |
| B Split desk, landscape (top bar) | 13 Dec | "i like this heading style" | Feedback only. Claude replied. Can be resolved. |
| C3 Home, landscape ("All apps") | 14 Dec | Mock up app groups: Boox, Apps, System. | Mocked up, and built in the app. Claude asked two questions there: how the groups share the column (stacked, tabs, or stacked with System collapsed) and which apps show when a group is cut short (pinned order or most used). Still open in `CLAUDE.md`. |
| C3 Home, landscape ("Notebooks") | 14 Dec | Is there an SDK for Boox Notes, or a third-party notes app, and buttons for new pen, text, infinite and quick notebooks. | The device checks (step 1) and New notebook answer most of it. Claude asked which kind I use most and whether Quick opens a pen page or a text page. Still open as "what Quick opens" in `CLAUDE.md`. |
| C2 Today and plan, portrait (header) | 14 Dec | Make the header look like my hand edit, with the logo in place of the wordmark. | Superseded by the header chosen on 15 Dec. The repo copy of `C2-today-portrait.dc.html` still lacks my hand edits, so do not publish that file. |
| Artboard 1 (my first tablet screenshot) | 15 Dec | Add more to the sparse header, with the logo on the left. | Done by the header chosen on 15 Dec (PR #11, PR #14). |
| Header options, portrait copy (clock) | 15 Dec | Grey dividers instead of black, and two versions with glyphs. | Done. The grey slashes were chosen. |
| Header options, portrait copy (items) | 15 Dec | Top-align to the logo, no leading slash, slashes in #808080, add Bluetooth, battery shows mAh. | Done on the boards and in the app. Claude's last reply asked whether to carry the lighter rule and the larger clock into the app. Check `launcher.header` and say whether that is done. |
| portrait header (my hand drawing) | 15 Dec | This is the header I want in both orientations. Give me a prompt and push. | Done: PR #11, then PR #14. |
| C3 Header as chosen, portrait | 15 Dec | Replace the Wi-Fi and Bluetooth text with Wi-Fi and Bluetooth icons. | Waiting for a reply. The app draws them as icons (STATUS.md, "Header", seen). The boards still draw text: see `HEAD_ITEMS` in `tools/build_boards.py`, the `wifi` and `bluetooth` rows. |

Do this:

1. For the last thread, change `tools/build_boards.py` so both "C3 Header as chosen" boards draw Wi-Fi and Bluetooth as icons from the Tabler set, the same glyphs the app uses. Rebuild the boards. Before publishing, read the live copies of the two changed files on the canvas and carry any hand edit of mine into the generator. Then publish only the changed files as a patch. If you cannot publish from here, commit the rebuilt files and tell me which ones to publish.
2. Draft a short reply for each open thread: what was done, with the PR, or the question that is still open. Show me the drafts. Post and resolve only those I approve.
3. Any question from a thread that is still open goes into "Questions the owner has not answered" in `CLAUDE.md`, if it is not there already.

## 5. Check and hand over

1. Run the YAML check, the board rebuild (it must leave no diff except the boards you meant to change), and `./gradlew :app:assembleDebug :app:testDebugUnitTest`. Fix what fails. Do not skip a test.
2. If the tablet is connected and the boards or the app changed, follow `CLAUDE.md` for installing.
3. Finish with:
   - a table of every branch, pull request and release, with what you did or propose;
   - the doc changes, with the commit and the pull request;
   - the canvas threads, with each reply as posted or as drafted;
   - the questions that only I can answer, one line each.
