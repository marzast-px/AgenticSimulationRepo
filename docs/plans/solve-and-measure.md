# Plan: F2 - solve and measure

Branch: `feature/solve-and-measure`
Roadmap item: F2 in `IMPLEMENTATION_PLAN.md` (test case)
Status: Steps 1, 2, 2b, 3, 4 and 4b done. The gate passes. Next: step 5 (clean up).

## Objective
The built channel-flow `.sim` has a mass flow report and a pressure drop
report, each with a monitor. A stopping criterion on the pressure drop
monitor ends the run. A sequence of Mesh, Run and Save blocks automates the
case. The macro `java-macros/runChannelFlow.java` runs that sequence, so one
command meshes, solves and saves. The case definition is in
[java-template/channel-flow-demo/CASE.md](../../java-template/channel-flow-demo/CASE.md).

Gate: the case solves, the mass flow is 0.36 kg/s, and the pressure drop is
within +-10 % of 23.7 Pa (Dean's correlation).

## Out of scope
- Derived parts, plots, scenes (F3).
- A force report or a force criterion.
- Mesh tuning, unless the gate fails (then discuss it first).
- Validation beyond the +-10 % plausibility check.
- The roadmap item "Update AI instructions (`CLAUDE.md`)".

## Approach
- Same pattern as F1: each module implements `engine.Module`. `common/`
  creates objects. The case sets every value in its own `configure`.
- Reports: a mass flow report on the x interface (a check, 0.36 kg/s) and a
  pressure drop report. Each report gets a monitor.
- Solver: an asymptotic stopping criterion on the pressure drop monitor,
  plus an iteration cap. The case sets the values after a test run.
- Automation: a sequence `channel-flow-run` with Mesh, Run and Save blocks.
- `java-macros/runChannelFlow.java`: finds the sequence by name, activates
  it and executes it. It runs the whole case in one command.
- Claude runs the solve to check the gate. The user re-runs it to confirm.

## Steps
- [x] **1. Add Reports**
  - Changes: new `common/Reports` and `channel-flow-demo/ChannelFlowReports.java`.
    A mass flow report on `x-max [x-periodic]`. Two area-average pressure
    reports, one on each side of the x interface. A pressure drop expression
    report (`${PressureXMin} - ${PressureXMax}`, in Pa). A monitor for the
    mass flow and for the pressure drop.
  - Verify (done): the build passes. A scratch macro lists the reports, their
    parts, units and dimensions, and the two monitors. No solve: the user asked
    for build checks only. The prototype with the same report set gave
    0.36000 kg/s and 20.04 Pa at iteration 1500.
- [x] **2. Add Solver**
  - Changes: new `common/Solver` and `channel-flow-demo/ChannelFlowSolver.java`.
    `Solver.build` finds the pressure drop monitor by name and creates the
    stopping criterion from it. `Reports.monitorName()` gives the monitor
    name, so the naming rule sits in one place. The case sets the asymptotic
    limit (normalized, 100 samples) and the "Maximum Steps" limit in
    `configure`. The first values are a guess and are NOT tuned yet.
  - Verify (done): the build passes. A scratch macro lists the criteria. The
    asymptotic criterion reads "PressureDrop Monitor" with 100 samples,
    normalized, width 0.001. "Maximum Steps" is 3000. The early-stop test is
    NOT done. It moves to step 4: the gate run shows the stop iteration and
    the pressure drop. Compare the stop value with a longer run (`step(n)`
    ignores the criteria) and tune the values if they differ.
- [x] **2b. Power-session fallback in `build.py` (detour, asked by the user)**
  - Changes: `scripts/build.py` gets `run_build()`. It runs STAR-CCM+ once.
    If the run fails and `build.log` holds "Failed to get all licenses", it
    prints one line and runs again with `-power`. New unit tests in
    `tests/test_build.py`. One sentence each in the `build.py` docstring and
    the README "Usage".
  - Verify (done): 29 unit tests pass (4 new). A real `build.py` run got no
    `ccmpsuite` licence, printed the note, took `ccmppower` and built the
    `.sim`.
- [x] **3. Add Automation**
  - Changes: new `common/Automation` and
    `channel-flow-demo/ChannelFlowAutomation.java`. The sequence
    `channel-flow-run` holds the Mesh, Run (`SolvePhysics`) and Save blocks in
    that order. The case sets the Run block to solve `channel-physics` and the
    Save block to write `simulation_solved`. `ChannelFlowContinua.NAME` is now
    package-visible, so the case declares the continuum name once.
  - Verify (done): the build passes. A scratch macro lists the sequence and its
    blocks, then runs the sequence with the step limit at 5, from a different
    working directory. Mesh ran, Run solved 5 iterations and stopped, Save
    wrote `simulation_solved.sim`. `simulation.sim` was byte-identical after.
- [x] **4. Add the run macro and docs** (code and docs done. The first gate run failed on pressure drop at -15.5 %. Step 4b fixed it.)
  - Changes: new `java-macros/runChannelFlow.java` (finds `channel-flow-run`
    by name, activates it, executes it). `CASE.md` "How to run" and
    `README.md` get the new command and a line about the new folder.
  - Verify: after a rebuild with `build.py`, run
    `starccm+ -batch java-macros/runChannelFlow.java results/channel_flow_demo/simulation.sim`.
    It meshes, solves and saves `results/channel_flow_demo/simulation_solved.sim`.
    The macro needs `setSelectedWorkflow(sequence)` and `sequence.execute()`
    (it blocks until the sequence ends). Gate: mass flow 0.36 kg/s, pressure drop
    within +-10 % of 23.7 Pa. The user re-runs and compares. If the gate
    fails, stop and discuss the mesh.
- [x] **4b. Prism stack for the gate (the user approved option 1)**
  - Changes: `ChannelFlowMesh` sets 10 prism layers, a stack thickness of 200 %
    of the base size and a stretching of 1.3 (was 4 layers, 33 %, 1.5).
    `CASE.md` mesh row gets the cell count. Reason: the last prism layer must
    be close to the core cell size (see the decisions log).
  - Verify (done): rebuild, then the real macro command. Gate PASSES: mass
    flow 0.36000 kg/s, pressure drop 22.2605 Pa (-6.1 % from 23.7 Pa), stop at
    iteration 1371. Early-stop test: about 3,900 iterations gave 22.2582 Pa
    (-0.010 % from the stop value), so the criterion does not stop early on
    the new mesh either. The result equals the scratch sweep (22.2605 Pa).
- [ ] **5. Clean up** - remove this plan file, tick F2 in
  `IMPLEMENTATION_PLAN.md`, fix stale rows in the `CASE.md` modules table.
  Write the PR message before deleting this file.

## Risks - research with the STAR-CCM+ MCP server before the step
- Step 1 (resolved): the "Computed Pressure Jump" interface value exists only
  for the Coupled Flow model. This case uses Segregated Flow. The pressure
  drop is the difference of two area-average pressures (see the decisions
  log).
- Step 2: an asymptotic criterion on the pressure drop can stop early. The
  prototype overshoots (32 Pa at iteration 500), then settles to about
  20.04 Pa from iteration 1250. Compare with a longer run.
- Step 3 (resolved): the block classes are `star.automation.MeshAutomationBlock`,
  `star.common.SolvePhysics` (the "Run" block; UI name "Solve Physics", it
  runs the solvers of the selected continuum until a stopping criterion is
  met) and `star.common.SaveSimulationAutomationBlock`. `MeshAutomationBlock`
  has no settings. `SolvePhysics` selects its continuum with
  `getSimulationObjects().setObjects(List.of(continuum))`. Found by a smoke
  run: `SolvePhysics` initializes the solution itself, so the sequence needs
  no Initialize block. `sequence.execute()` blocks until the sequence ends.
  `createSimDriverWorkflow(name)` adds a number to the name ("channel-flow-run
  1"), so `Automation.build` sets the name again. The save block writes
  relative to the folder of the loaded `.sim`, not the working directory. With
  its defaults (path ".", empty base filename) it overwrites the loaded
  `simulation.sim` and keeps a `simulation.sim~` backup. With a base filename
  it writes `<base>.sim` in that folder.
- Step 4: the gate can fail because of the F1 mesh guesses (four prism
  layers, default stretching and thickness). Dean's correlation has a
  Reynolds-number range still marked "to confirm" in `CASE.md`.

## Open from F1
- `CLAUDE.md` says "the lookup happens in `configure`", but `Regions` and
  `AutoMesh` look up the part in `build`. Reword the rule or leave it.
- The missing-face-name error in `BlockGeometry` is not tested.

## Handover notes for a new session
- Run Python with `uv run --python 3.12 python ...`. The system `python3`
  is 3.9 and has no `tomllib`.
- Write scratch Java files with the Write tool. Shell heredocs that contain
  `${...}` are blocked by the Bash safety check. Do not `rm -rf` a path held
  in a shell variable. Write a PR body to a file and use `gh pr create --body-file`.
- Check a built `.sim`: write a scratch macro, then run
  `starccm+ -batch Check.java <path>/simulation.sim`. The executable path is
  in `config/local.toml`. A scratch macro that imports `common` needs
  `-classpath <repo>/java-template`.
- Use the `starccm` MCP tools for the API: `find_api_path`,
  `search_code_examples`, `get_class`, `resolve_symbol`, `read_doc_page`.
- A STAR-CCM+ licence failure (`Asked for 1 license ... got 0`) is a server
  issue, not a code error. `build.py` now runs again as a Power Session
  (`-power`, licence `ccmppower`) when the licence is refused. For a run by
  hand, add `-power` to the `starccm+` command yourself.
- `starccm+ -batch file.sim` runs the active simulation operation sequence
  only when no subcommand follows `-batch`. With a macro it does not, so the
  macro must activate and execute the sequence itself.
- Known API facts:
  - Expressions: `${name}` scalar, `$${name}` vector, `mag(...)`.
  - A macro compile error makes STAR-CCM+ exit with code 1.
  - Meshing in a scratch macro: `sim.getMeshPipelineController()
    .generateVolumeMesh()`. `starccm+ -batch mesh x.sim` saves `x@meshed.sim`.
  - Interface values are read from the interface: `getValues().get(...)`.
    The fully developed interface is `FullyDevelopedInterface`, side 0 is
    upstream.
  - Simulation operations: `sim.get(SimDriverWorkflowManager.class)
    .createSimDriverWorkflow(name)`, `workflow.getBlocks().createBlock(
    blockClassName, blockName)`, `setSelectedWorkflow(workflow)`,
    `workflow.execute()`.
  - Reports: `sim.getReportManager().createReport(Class)`. `MassFlowReport`
    is in `star.flow`. `AreaAverageReport`, `ExpressionReport` and
    `ReportMonitor` are in `star.base.report`. `report.createMonitor()` makes
    a `ReportMonitor` named "<report> Monitor". An expression report is
    `Dimensionless` until `setDimensions(new Dimensions.Builder().pressure(1)
    .build())` and `setUnits(...)` are called. A report is read with
    `getReportMonitorValue()`.
  - The interface value "Computed Pressure Jump" exists only for the Coupled
    Flow model. Reading it on a Segregated Flow case fails with `Condition
    not found in ConditionManager`.
  - The mass flow report is positive on `x-max [x-periodic]` and negative on
    `x-min [x-periodic]`.
  - Compile the repo Java files with no licence: run `javac -proc:none` from
    the STAR JDK (`<install>/jdk/linux-x86_64/*/bin/javac`) with every jar
    under `<install>/STAR-CCM+*/star/lib/java` on the classpath. The
    `starccm` MCP compile tools take source text, not a path.
  - `Monitor` is in `star.base.report`. `Monitor.createIterationStoppingCriterion()`
    is deprecated. Use `sim.getSolverStoppingCriterionManager()
    .createIterationStoppingCriterion(monitor)`. A new simulation already has
    a `StepStoppingCriterion` named "Maximum Steps".
  - `iterator.step(n)` runs exactly n steps and ignores the stopping criteria.
    `iterator.run()` and `iterator.run(n)` stop when a criterion is met.
  - A monitor stopping criterion: `monitor.createIterationStoppingCriterion()`,
    then `getCriterionOption()` set to `ASYMPTOTIC`, then
    `MonitorIterationStoppingCriterionAsymptoticType`. A report makes a
    monitor with `report.createMonitor()`. The iteration cap is
    `StepStoppingCriterion`.

## Decisions log
- 2026-12-02 - The pressure drop is the stopping criterion (asymptotic
  limit). The mass flow is a check only. Reason: the interface imposes the
  mass flow, so its monitor may be flat long before the pressure drop
  settles. Decided by the user after the discussion.
- 2026-12-02 - No force report and no force criterion.
- 2026-12-02 - The macro looks up the sequence by name and activates it. The
  name sits in two files (the case and the macro). The sequence includes Save.
- 2026-12-02 - New top-level folder `java-macros`, requested by the user.
- 2026-12-02 - Claude runs the solve to check the gate. The user re-runs it.
- 2026-12-02 - Same module pattern as F1: `common/` creates, the case sets
  the values.
- 2026-12-02 - The pressure drop is the area-average pressure on
  `x-min [x-periodic]` minus that on `x-max [x-periodic]`, as an expression
  report. Reason: the "Computed Pressure Jump" value is Coupled Flow only.
  A scratch wall-shear force check agrees: F/(H*W) = 20.0397 Pa against
  20.0404 Pa from the report. A new `Reports` module in `common/` creates the
  reports and monitors. The case sets parts, field function, definition and
  units.
- 2026-12-02 - The mass flow report sits on `x-max`, where it is positive.
- 2026-12-02 - The licence server refused every normal run for about 30
  minutes. The user said not to wait, to use a `-power` session, and to check
  only that the code builds. So steps 1 and 2 have build checks only. The
  solve tests (the 1500-iteration run, the early-stop test) wait for step 4.
- 2026-12-02 - Detour step 2b: `build.py` falls back to a Power Session only
  when the licence is refused (log text "Failed to get all licenses"), not on
  every failure. A macro error would only run twice and use the other licence
  for nothing. No `--power` option (CLAUDE.md: no options for later). The
  fallback prints one line, because `ccmppower` is a different licence pool.
  `build.log` keeps only the second run. Runs by hand (`starccm+ ...`) are not
  covered. The change is not part of "solve and measure": say so in the PR.
- 2026-12-02 - The save block writes `simulation_solved.sim` next to the built
  `simulation.sim`, and does not overwrite it. Reason: the `.sim` is a build
  product. A run that overwrites it would make the next run start from a
  solved state with the old iteration count, so runs would not repeat. The
  user said "yes we want to save it" but not where. To overwrite instead,
  remove `setBaseFilename` in `ChannelFlowAutomation`.
- 2026-12-02 - Step 4 gate run (the real macro command, Power Session): the
  sequence meshes, solves and saves in about 2 minutes. It stopped at
  iteration 1319 (limit 3000). Mass flow 0.36000 kg/s (pass). Pressure drop
  20.036 Pa, -15.5 % from 23.7 Pa (FAIL, band 21.3 to 26.1 Pa). Early-stop
  test: stepping to about 3800 iterations gave 20.039 Pa (+0.018 %), so the
  asymptotic criterion (100 samples, 0.1 %) does not stop early. Wall y+ is
  0.57 on both walls. Wall shear stress is 3.34 Pa against Dean's 3.94 Pa.
- 2026-12-02 - Gate diagnosis (scratch runs of the real sequence on copies,
  only the prism layers changed, repo untouched):

  | Prism layers / thickness (% of base) / stretching | Cells | Stop it. | Pressure drop | vs 23.7 Pa | y+ |
  |---|---|---|---|---|---|
  | 4 / 33 / 1.5 (repo mesh) | 33,600 | 1319 | 20.036 Pa | -15.5 % | 0.57 |
  | 10 / 33 / 1.5 | - | 1343 | 20.042 Pa | -15.4 % | 0.04 |
  | 12 / 300 / 1.5 | 45,600 | 1372 | 21.897 Pa | -7.6 % | 0.17 |
  | 10 / 200 / 1.3 | 43,200 | 1371 | 22.261 Pa | -6.1 % | 0.69 |

  More layers alone change nothing. The total thickness of the prism stack
  matters. The repo stack is 1.67 mm thick, with a last layer of about 0.5 mm
  next to 5 mm core cells (a jump of 10 times). The 10 / 200 / 1.3 stack is
  10 mm thick, with a last layer of about 2.5 mm (a jump of 2 times).
  The user chose the 10 / 200 / 1.3 stack (step 4b). Reason: the last prism
  layer should be close to the core cell size. This is a plausibility fix,
  not a validation: the base size and the turbulence model were not varied.
  The remaining -6 % is plausible bias for Realizable k-epsilon, and Dean's
  correlation is itself approximate.
- 2026-12-02 - Gate after step 4b: PASS (mass flow 0.36000 kg/s, pressure drop
  22.2605 Pa, -6.1 %). Wall y+ is 0.69, 43,200 cells.
- 2026-12-02 - Gate risk found early: the converged pressure drop is 20.04 Pa.
  Dean's 23.7 Pa +-10 % is 21.3 to 26.1 Pa, so this is 15.4 % low. This is a
  result of the case, not a reporting error. Decide at step 4 (stop and
  discuss the mesh).

## PR notes
- The gate result (mass flow and pressure drop against Dean's correlation).
- Which pressure drop report was used, and why.
