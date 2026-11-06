# CLAUDE.md

## What this repo is
A minimal, public-safe STAR-CCM+ template demonstrating "simulation as code": the
Java macro and the Python build script are the source of truth. The `.sim` file
is a build product, rebuilt on demand, never edited by hand.

## Hard rules
- Never hand-edit a `.sim` file. Never commit a `.sim` file.
- Nothing under `results/` is committed; it is rebuilt by `scripts/build.py`.
- `config/local.toml` holds your machine's STAR-CCM+ executable path and is
  gitignored. Copy it from `config/local.example.toml`.
- Do not add new top-level folders (engine, scenarios, add-ons, telemetry, ...)
  without discussing it first - this repo is still phase 1.

## How to build
    python scripts/build.py --case config/channel_baseline.toml

Add `--dry-run` to print the command STAR-CCM+ would run without executing it.

## How to test
    python -m unittest

## Current phase
Phase 1 only: the build script and a minimal stub macro. No engine, common
modules, scenarios, add-ons, run records or telemetry exist yet - see
`Sample Repository Set-up Channel Flow Demo.md` for the full plan.
