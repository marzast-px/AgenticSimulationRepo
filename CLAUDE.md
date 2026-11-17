# CLAUDE.md

## Overview
A minimal, public-safe STAR-CCM+ template demonstrating "simulation as code": the
Java macro and the Python build script are the source of truth. The `.sim` file
is a build product, rebuilt on demand, never edited by hand. Phase 1 only - see
`Sample Repository Set-up Channel Flow Demo.md` for the full plan.

## Rules

### Repo rules
- Never hand-edit a `.sim` file. Never commit a `.sim` file.
- Nothing under `results/` is committed; it is rebuilt by `scripts/build.py`.
- Do not add new top-level folders (engine, scenarios, add-ons, telemetry, ...)
  without discussing it first - this repo is still phase 1.
- Never commit or push changes unless explicitly asked.

### Development rules
- Before starting a task, give a short, high-level plan of the implementation.
  Do the task only after User accepted the plan.
- Implement every feature with the `plan-implementation` skill
  (`/plan-implementation`). It uses one feature branch, one approved step at
  a time, and a temporary plan file in `docs/plans/`. The plan file is
  removed before the PR is merged.

### Writing style
- Write at 80% of the way to ASD-STE100: short sentences, simple words, one
  action per sentence, active voice.
- Keep comments short, one line where possible.
- A comment or doc line states the current step. It does not state the
  change history - that belongs in the changelog.

## Documentation
- Setup and usage: [README.md](README.md)
- Full plan: [Sample Repository Set-up Channel Flow Demo.md](Sample%20Repository%20Set-up%20Channel%20Flow%20Demo.md)

