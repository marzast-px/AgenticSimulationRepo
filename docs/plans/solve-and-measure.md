# Plan: F2 - solve and measure

Branch: `feature/solve-and-measure`
Roadmap item: F2 in `IMPLEMENTATION_PLAN.md` (test case)
Status: Step 1 written and compiled. The run check is pending (licence busy). Next: step 2.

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
- [x] **1. Add Reports** (compiled with `javac`; the run check is pending because the licence server refused every try)
  - Changes: new `common/Reports` and `channel-flow-demo/ChannelFlowReports.java`.
    A mass flow report on `x-max [x-periodic]`. Two area-average pressure
    reports, one on each side of the x interface. A pressure drop expression
    report (`${PressureXMin} - ${PressureXMax}`, in Pa). A monitor for the
    mass flow and for the pressure drop.
  - Verify: a scratch macro lists the reports and monitors, then meshes and
    runs 1500 iterations. Mass flow 0.36000 kg/s. Pressure drop about 20 Pa
    (the prototype gave 20.04 Pa at iteration 1500).
- [ ] **2. Add Solver**
  - Changes: new `common/Solver` and `channel-flow-demo/ChannelFlowSolver.java`.
    The module creates the stopping criterion from the pressure drop
    monitor. The case sets the asymptotic limit and the iteration cap, from
    a first test run.
  - Verify: a scratch run stops on the criterion before the cap. Run about
    three times longer and compare the pressure drop at the stop with the
    longer value (tests for an early stop).
- [ ] **3. Add Automation**
  - Changes: new `common/Automation` and
    `channel-flow-demo/ChannelFlowAutomation.java`. The sequence
    `channel-flow-run` holds the Mesh, Run and Save blocks in that order.
    Find the Run block class first.
  - Verify: a scratch macro lists the sequence and its blocks.
- [ ] **4. Add the run macro and docs**
  - Changes: new `java-macros/runChannelFlow.java` (finds `channel-flow-run`
    by name, activates it, executes it). `CASE.md` "How to run" and
    `README.md` get the new command and a line about the new folder.
  - Verify: after a rebuild with `build.py`, run
    `starccm+ -batch java-macros/runChannelFlow.java results/channel_flow_demo/simulation.sim`.
    It meshes, solves and saves. Gate: mass flow 0.36 kg/s, pressure drop
    within +-10 % of 23.7 Pa. The user re-runs and compares. If the gate
    fails, stop and discuss the mesh.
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
- Step 3: the block classes are `star.automation.MeshAutomationBlock`,
  `star.common.SolvePhysics` (the "Run" block; UI name "Solve Physics", it
  runs the solvers of the selected continuum until a stopping criterion is
  met) and `star.common.SaveSimulationAutomationBlock`. Open: how to select
  the continuum on `SolvePhysics`, and whether it initializes the solution
  itself (`star.automation.InitializeSolutionAutomationBlock` also exists).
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
  issue, not a code error. Retry later.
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
- 2026-12-02 - Gate risk found early: the converged pressure drop is 20.04 Pa.
  Dean's 23.7 Pa +-10 % is 21.3 to 26.1 Pa, so this is 15.4 % low. This is a
  result of the case, not a reporting error. Decide at step 4 (stop and
  discuss the mesh).

## PR notes
- The gate result (mass flow and pressure drop against Dean's correlation).
- Which pressure drop report was used, and why.
