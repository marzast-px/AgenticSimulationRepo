# Plan: Simplify the build script CLI

Branch: `feature/build-script-cli`
Roadmap item: none
Status: Step 3 of 4 done - README updated

## Objective
Replace the case-TOML workflow with one command:
`python scripts/build.py <input> [--output-dir DIR]`.
The input is a `.java` macro or a `.toml` case file. STAR-CCM+ runs the macro
in batch mode and produces a `.sim` file. Every setup problem gives a
one-line error that points to the README.

## Out of scope
- `--dry-run`, `--verbose`, `--case`, `--local-config`, `extra_args`.
- New macros, multi-file macro compilation.
- New top-level folders.
- Changes to `scripts/setup_mcp.py`.

## Approach
- One positional input. The file suffix decides how to read it.
- A TOML sets `build.macro`, and may set `build.output_dir` and `build.name`.
- Precedence: CLI value, then TOML value, then default.
- Default output dir: `results/<macro name>`. Default `.sim` name: macro name.
- CLI paths resolve against PWD. Paths in a TOML resolve against the TOML's
  folder, except `output_dir`, which resolves against PWD.
- `config/local.toml` loads from the repo root, found from the script location.
- Preflight checks, in order: Python 3.11+ (before `import tomllib`), local
  config, executable, input file. Errors point to the README.
- Template layout: `java-template/channel-flow-demo/` holds the entry macro
  and its TOML.
- The macro saves `simulation.sim`. The script does not rename it.

## Steps
- [x] **1. Move the template into its folder**
  - Changes: create `java-template/channel-flow-demo/`. Move
    `BuildTemplate1.java` and the case TOML (as `channel_flow_demo.toml`)
    into it. Fix paths in the TOML, old `build.py`, tests and docs.
  - Verify: `python -m unittest` passes. The old `--case` command still
    builds the `.sim` file.
- [x] **2. Rewrite `scripts/build.py` and its tests**
  - Changes: new CLI, suffix dispatch, precedence, path rules, preflight
    errors. Remove old options. Remove `UNVERIFIED` comments in `build.py`
    and the macro. Rewrite `tests/test_build.py`.
  - Verify: `python -m unittest` passes. A `.java` input builds to
    `results/BuildTemplate1/BuildTemplate1.sim`. A `.toml` input with
    `--output-dir` builds to that dir. A bad input prints a one-line error
    with the README pointer.
- [x] **3. Update the README**
  - Changes: Usage shows two commands (CLI options, case file) with one
    sentence on the difference. Details go in the `build.py` docstring.
    Remove the `--case` example. Error pointers change from
    `Troubleshooting` to `Usage`.
  - Verify: both README commands run. Unit tests pass. Error messages point
    to existing README headings.
- [ ] **4. Clean up** - remove this plan file. No roadmap item to tick.

## Decisions log
- 2026-11-17 - One input arg (`.java` or `.toml`), not separate flags. Keeps
  the CLI simple.
- 2026-11-17 - TOML paths resolve against the TOML folder. This keeps a
  template folder self-contained.
- 2026-11-17 - Keep the `simulation.sim` rename in the script for now. (Reversed in step 2.)
- 2026-11-17 - Drop `extra_args` and the `[template]` table. `name` moves to
  `[build]`.
- 2026-11-17 - Step 1: renamed the case to `channel_flow_demo` and its output
  dir to `results/channel_flow_demo`. The TOML `macro` path is still
  repo-root relative until step 2.
- 2026-11-17 - Dev machine default `python` is 3.9. Run tests and builds with
  `uv run --python 3.12 python ...`.
- 2026-11-17 - Step 2: the default output dir is `results/<name>`, where
  `name` is `build.name` or the macro name. The plan said macro name only.
  Using `name` keeps the dir and the `.sim` file in step.
- 2026-11-17 - Step 2: errors point to README sections `Setup` and
  `Troubleshooting`. Step 3 adds `Troubleshooting`.
- 2026-11-17 - Step 2: the executable check uses `is_file()`. The old
  `FileNotFoundError` handler is gone. Other start errors (`OSError`) give
  one line.
- 2026-11-17 - Step 2 (user request): added one-line comments to each block
  in `build.py`. Removed the `simulation.sim` rename. The `.sim` file is now
  `<output_dir>/simulation.sim`. `name` only sets the default output dir.
  The check that `simulation.sim` exists stays.
- 2026-11-17 - Step 2 (user request): replaced `Job`/`resolve_job` with a
  `SimulationTemplate` class. Its constructor reads the input, finds the
  macro, and creates the output dir. `run_starccm(template)` loads the
  executable and holds the STAR flags. `check_build` runs the exit-code and
  `simulation.sim` checks after the run. Side effect: a bad executable path
  leaves an empty output dir behind.
- 2026-11-17 - Step 3 (user request): no Troubleshooting section and no
  output description in the README. Errors now say `See README.md, Usage.`
  (`USAGE_HINT`). Details moved to the `build.py` module docstring.

## PR notes
- Breaking change: `--case`, `--local-config`, `--dry-run`, `--verbose` are
  gone.
- The example case TOML moved from `config/` to
  `java-template/channel-flow-demo/`.
