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

### Code style
- Write code so it reads as the workflow. A top-level function states the
  steps in order. Functions hold the details. The reader sees what happens
  first and inspects how only when needed (see `main()` and `check_build()`
  in `scripts/build.py`).
- Put a one-line comment above each block of code. It says what the block
  does.
- Name things by what they are or do. Use domain names
  (`SimulationTemplate`), not generic ones (`Job`, `data`, `resolve_job`).
- Use a class when data and its setup belong together. The constructor
  sets up the object: it finds files, builds paths and creates folders.
- Keep a thing with its owner. A function loads what it needs. Do not keep
  single-use constants or helpers away from the code that uses them.
- Keep `main()` short: create the objects, run, check the results.
- Build only what is needed now. No options or branches for later.
- Errors are one line. They say what is wrong and point to the README.

### Java layers
- Every module implements `engine.Module`: `build` creates objects and sets
  no values; `configure` sets values and creates nothing.
- The entry macro lists each module once in `new Engine(...)`. It never
  calls `build` or `configure` itself.
- Case code may import `common` and `engine`. `common` may import `engine`.
  Never the other way round.
- A case declares its values in its own folder. Common code holds no case
  values.
- Put a generic module in `common/` from the start. Keep case-specific
  settings in the case.
- A module finds the objects of other modules by name in the STAR-CCM+
  tree. The case declares the names. Look an object up in `configure`. Look
  it up in `build` only when `build` needs it to create the module's own
  objects (for example, a region from a part).

### Writing style
- Write at 80% of the way to ASD-STE100: short sentences, simple words, one
  action per sentence, active voice.
- Keep comments short, one line where possible.
- A comment or doc line states the current step. It does not state the
  change history - that belongs in the changelog.

## Documentation
- Setup and usage: [README.md](README.md)
- Full plan: [Sample Repository Set-up Channel Flow Demo.md](Sample%20Repository%20Set-up%20Channel%20Flow%20Demo.md)

