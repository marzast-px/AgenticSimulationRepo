# Plan: Smoke test

Branch: `feature/smoke-test`
Roadmap item: "Add the smoke test" in IMPLEMENTATION_PLAN.md
Status: Step 4 of 5 done - documentation

## Objective
An automated smoke test for the channel template. It runs in under a minute
from one command. It is also the example that users copy to write a smoke
test for their own case. It catches two things:
- A change to the generated `.sim` that the author did not approve. The test
  compares the setup XML with a reference in the repo.
- A part that does not work as intended. The test runs a short case and
  checks its properties in Python, for example which criterion stopped the
  run.

## Out of scope
- Tests on full or large cases that people run by hand. This includes the
  file with paths to reference data and the comparison of key results with
  external references. They are the next feature, "regression test".
- CI and git hooks. "Automatic" means one command with no manual steps.
- The 18 properties that STAR-CCM+'s summary prints as `error`.
- Engine messages that name the failing module.

## Approach
- Test runner: `pytest`. `pyproject.toml` adds it as a dev dependency.
  A `smoke` marker selects the tests that need STAR-CCM+. They skip, with a
  reason, when STAR-CCM+ is not set up.
- Setup XML: a generic Java macro writes STAR-CCM+'s XML summary of a `.sim`.
  It removes the session, software and hardware header and the material
  database and rendering materials. It puts one element on each line.
- Reference: the channel's setup XML is committed next to its smoke test. A
  PR that changes the `.sim` on purpose regenerates it. On a mismatch the
  test shows the diff and the command that updates the reference.
- Smoke macro: opens the built `.sim`, writes the setup XML, sets `baseSize`
  and the step limit through the parameters, runs the sequence, and writes
  the run facts to JSON. The template code does not change.
- Sample Python test: builds the channel with `build.py` and the case TOML,
  runs the smoke macro, and checks the setup XML and the run facts.
- README: a Testing section.

## Steps
- [x] **1. Add pytest**
  - Changes: `pyproject.toml` (pytest dev dependency, `tests` folder,
    `smoke` marker), `uv.lock`, `.venv/` in `.gitignore`.
  - Verify: `uv run pytest` passes the existing `test_build.py` tests.
    `uv run pytest -m smoke` selects no tests.
- [x] **2. Smoke run and property checks**
  - Changes:
    - `java-template/testing/RunFacts.java` (new generic package). It
      writes `run_facts.json`: iterations, cell count, each stopping
      criterion and whether it is satisfied, each report value.
    - `tests/smoke/channel_flow_demo/SmokeChannelFlow.java`. It sets
      `baseSize = ${H} / 10` and the step limit to 1000, runs the sequence
      `channel-flow-run`, then writes the facts.
    - `tests/smoke/conftest.py`. It skips the test, with a reason, when
      STAR-CCM+ is not set up. It runs a macro on an existing `.sim`, with
      the same `-power` fallback as `build.py`.
    - `tests/smoke/channel_flow_demo/test_channel_flow_smoke.py`. It builds
      with `build.py`, runs the smoke macro and checks: stop reason, mass
      flow 0.36 kg/s within 0.1 %, pressure drop 23.7 Pa +-25 %, fewer than
      10 000 cells, both PNG files exist. It prints the total time.
    - Output goes to `results/smoke/channel_flow_demo/`.
  - Verify: `uv run pytest -m smoke` passes in about 45 s. Set the step limit
    in the smoke macro to 100: the stop-reason test must fail and the others
    must pass. Revert the change.
- [x] **3. Setup reference check**
  - Changes:
    - `java-template/testing/SetupXml.java`. It writes the filtered XML
      summary, one element per line.
    - The smoke macro writes `setup.xml` before it coarsens the mesh.
    - Commit `tests/smoke/channel_flow_demo/setup_reference.xml`, made
      from the first run.
    - A test compares the two files. On a mismatch it shows the diff and the
      `cp` command that updates the reference.
  - Verify: the test passes. Change one value in a case module (for example
    the step limit in `ChannelFlowSolver`): the test must fail with a short
    diff. Revert the change.
- [x] **4. Documentation**
  - Changes: a Testing section in `README.md`: how to run all tests or only
    the smoke tests, when smoke tests skip, how to update the reference in a
    PR that changes the `.sim`, how to write a smoke test for your own case.
  - Verify: the user reads it.
- [ ] **5. Clean up** - remove this plan file, tick the smoke-test item in
  `IMPLEMENTATION_PLAN.md`, and add the reference-path file to the
  regression-test item.

## Decisions log
- 2026-12-03 - Setup snapshot is STAR-CCM+'s XML summary, filtered, and the
  reference is committed in the repo. It changes in the same commit as the
  code. (User)
- 2026-12-03 - Smoke tests are Python code per case. The channel test is the
  sample. (User)
- 2026-12-03 - Humans run large cases. Only the smoke test runs
  automatically. A case under 60 s is fine for it; about 10 000 cells is the
  size limit, and it can differ per case. (User)
- 2026-12-03 - The file with paths to reference data is part of the
  regression-test feature, not this one. (User)
- 2026-12-03 - Smoke tests skip when STAR-CCM+ is not set up. (User)
- 2026-12-03 - New Java package `java-template/testing/` for generic test
  helpers. Test macros may import `testing`, `common` and `engine`. No
  template code imports `testing`.
- 2026-12-03 - The smoke macro repeats three names as strings (`baseSize`,
  `Maximum Steps`, `channel-flow-run`). The case folder is not on its
  classpath.
- 2026-12-03 - Prototype result: the coarse channel (`baseSize = H / 10`,
  step limit 1000) has 7 800 cells and stops on the pressure-drop criterion
  after 762 iterations. Mass flow is 0.36 kg/s. Pressure drop is 22.1 Pa.
  The session takes 32 s, and the build 12 s.

- 2026-12-03 - Step 2 check, step limit 100: the stop-reason test fails
  (`['Maximum Steps']`), and so do mass flow (0.374) and pressure drop
  (195 Pa). The plan said the others pass. That was wrong: a run cut at 100
  steps is not converged. The mesh and PNG checks pass.
- 2026-12-03 - `pythonpath = ["."]` in `pyproject.toml`, so tests import
  `scripts.build` from any folder. `conftest.py` repeats the licence text
  "Failed to get all licenses" from `scripts/build.py`. It does not reuse
  `run_starccm`, because that function is tied to `-new` and a template.
- 2026-12-03 - The run time shows as one line in the pytest output (a
  terminal reporter line), not with `-s`. `-s` would also print all STAR-CCM+
  output.

- 2026-12-03 - `SetupXml` removes seven parts of STAR-CCM+'s summary:
  the session, software and hardware headers, `Solution` (a run, not setup),
  and the tool nodes `MaterialDatabases`, `RenderingMaterials` and
  `Environments`. `Environments` holds paths to image files in the STAR-CCM+
  install, so it differs between machines and versions. The reference has
  2 327 lines (92 KB). It has no user, host or install paths.
- 2026-12-03 - The reference is for STAR-CCM+ 2606. A new STAR-CCM+ version
  can add or rename properties. Then the reference must be made again.
- 2026-12-03 - Step 3 check: the reference made in one run matched a second,
  fresh run (the output is stable). Changing the step limit in
  `ChannelFlowSolver` from 3000 to 2500 gave a 3-line diff and the `cp`
  command.

- 2026-12-03 - README: a Testing subsection in Development (after Layers,
  not in Usage; the user asked for this), and one paragraph in Layers that
  puts `testing/` outside the three layers. The "own case" steps say to copy
  the macro and the test only, not `setup_reference.xml`. `CLAUDE.md` is
  not changed in this feature (the user does the AI instructions later).
  Without a reference, the setup test shows the first 40 lines, the line
  count and the `cp` command.

## PR notes
- Prototypes (scratchpad only): the XML summary of two builds of the same
  code is identical after the session header is dropped. The summary of a
  solved `.sim` has the stop flags, iteration count and cell count. It has
  no report values, so a Java step writes them.
- The setup XML does not cover 18 properties that STAR-CCM+ prints as
  `error` (mesh base size, prism-layer values, Save output folder).
