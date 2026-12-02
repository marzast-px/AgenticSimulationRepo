# Plan: F2 - solve and measure

Branch: `feature/solve-and-measure`
Roadmap item: F2 in `IMPLEMENTATION_PLAN.md` (test case)
Status: Step 0 - plan file written. Next: step 1.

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
- [ ] **1. Add Reports**
  - Changes: new `common/Reports` and `channel-flow-demo/ChannelFlowReports.java`.
    A mass flow report on the x interface, a pressure drop report, and a
    monitor for each. Prototype first which definition gives the pressure
    drop. If no report works, stop and ask the user (no force report).
  - Verify: a scratch macro meshes, runs about 100 iterations and prints both
    monitors. Mass flow near 0.36 kg/s. Pressure drop of the order of 24 Pa.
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
- Step 1: which report gives the pressure drop. The API has the value
  (`FullyDevelopedMassFlowRateOptions.getTargetPressureJump()`, "Computed
  Pressure Jump", read-only). No report that reads it is known yet.
- Step 2: an asymptotic criterion on the pressure drop can stop early.
  Compare with a longer run.
- Step 3: the Run block class is not known yet. Known:
  `star.automation.MeshAutomationBlock` and
  `star.common.SaveSimulationAutomationBlock`.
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

## PR notes
- The gate result (mass flow and pressure drop against Dean's correlation).
- Which pressure drop report was used, and why.
