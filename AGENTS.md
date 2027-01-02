# AGENTS.md

Shared instructions for every coding agent working in this repo (Claude, OpenCode, via T3 Code). `CLAUDE.md` imports this file, so keep project guidance here as the single source of truth.

## The owner

- You write the files, commit and push; they never copy files.
- For steps only they can do (dashboards, secrets, GitHub settings), give one small step at a time in plain words.
- Keep answers short and precise, and keep the code lean.

## Delegation

Whenever a task, or part of one, could be briefed to a subagent, load the `orchestrate` skill before deciding, if it is installed (it is local to the owner's machine and not committed). It picks whether to delegate, and the provider, model and effort.

## Workflow

- One ticket per thread, on its own branch, landed through a PR. Every PR targets `main`, never another feature branch.
- A second thread in the same project at the same time uses a worktree.
- Start a retro only after its ticket is merged. Apply at most 3 fixes, in their own PR from a freshly pulled `main`.

## Verify

Run `./gradlew verify` before calling work done, and report what it printed. It does lint, the logic tests, the screenshot and focus tests, and a release build without the key. GitHub runs the same command on each pull request.

- Java 17 and the Android SDK are necessary. `local.properties` or `ANDROID_HOME` gives the SDK.
- After a wanted change of the look, run `./gradlew recordRoborazziDebug`, look at the new images in `app/src/test/screenshots/`, and commit them.
- `debloat/` is the debloat tool, separate from the app. Run `python3 -m unittest discover -s debloat/tests` after a change there; it needs only Python 3.10 or newer. GitHub runs it on Windows, Mac and Linux. `debloat/release.sh` makes the release file and leaves `home.py` out until build step 5.
- `tools/tv-check.sh` installs LilyTV Test on a TV and measures it. "Production safety" applies to it.

## Production safety

For anything that touches production, live data or secrets: show a plan first, and act only when the owner says "proceed". Keep secrets out of the repo, commits and chat.

This repo is public, and so are its issues and PRs. Follow `SECURITY.md` in all three: device serials, home IP addresses, raw TV logs and private addon URLs stay in `private/`.

## Agent skills

Stack skills are pinned copies in `.claude/skills/`, committed so cloud sessions have them. Update them by rerunning the owner's stack installer, not by hand. Their licenses are in `.claude/skills/THIRD_PARTY_LICENSES.md`.

The Matt Pocock and superpowers plugins are off for this project in `.claude/settings.json`, so each skill loads once, from the pinned copy.

### antislop

For UI, user-facing copy, mobile layout or code comments, load `antislop` plus the one that fits: `antislop-ui`, `antislop-copywriting`, `antislop-human`, `antislop-layoutmobile`, `antislop-code`. The owner has chosen **during** mode: apply it while working, without asking which mode.

### Design

Before you add or change a screen, a component, a widget or text in the app, read `DESIGN.md`. It is the single source for the look, the focus rules and the wording.

### Issue tracker

Issues are tracked in this repo's GitHub Issues, managed with the `gh` CLI. See `docs/agents/issue-tracker.md`.

### Triage labels

The five default triage labels are used as-is: `needs-triage`, `needs-info`, `ready-for-agent`, `ready-for-human`, `wontfix`. See `docs/agents/triage-labels.md`.

### Domain docs

Single-context: one `GLOSSARY.md` and `docs/adr/` at the repo root. See `docs/agents/domain.md`.
