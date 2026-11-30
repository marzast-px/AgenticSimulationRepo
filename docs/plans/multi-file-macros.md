# Plan: Multi-file macros and the engine / common / case layers

Branch: `feature/multi-file-macros`
Roadmap item: Settle multi-file macro compilation
Status: Step 1 of 6 done - classpath added to build.py

## Objective
Make macros that span several Java files build with one command. Set up
three layers: case, common, engine. The engine runs the two-pass contract:
every module's `build`, then every module's `configure`. A demo build log
shows the order.

## Out of scope
- Real STAR-CCM+ objects (geometry, regions, continua, physics). Feature two.
- A TOML `classpath` key.
- Scenarios, add-ons, telemetry, run records.

## Approach
- Layout under `java-template/`:
  - `engine/` (package `engine`): `Module` interface, `Engine` runner.
  - `common/` (package `common`): stub `Parameters`, `Regions`, `Continua`.
  - `channel-flow-demo/` (default package): entry macro and the case
    modules `ChannelFlowParameters`, `ChannelFlowRegions`,
    `ChannelFlowContinua`.
- Case modules extend the matching common class and call `super`.
- Layering rule: case calls common and engine. Common calls engine. Common
  and engine never import case code. Java enforces this for named packages.
- `build.py` passes `-classpath` (macro folder + `java-template/`, joined
  with `os.pathsep`) before `-batch`. No config needed.
- Promotion path: move a case module to common, change package and imports.

## Findings (tested on STAR-CCM+ 21.04)
- `-classpath <dir>` makes STAR-CCM+ compile helper sources on demand.
- A helper next to the macro is found only if its folder is on the
  classpath.
- Several folders work, separated by `:` on Linux.
- A macro compile error still exits with code 0. `check_build` catches it
  through the missing `simulation.sim`.

## Steps
- [x] **1. Add the classpath to `build.py`**
  - Changes: `SimulationTemplate.classpath`. Command becomes
    `starccm+ -new -classpath <cp> -batch <macro>`. Update docstring and
    tests.
  - Verify: unit tests pass. A real build of `BuildTemplate1.java` still
    produces `simulation.sim`.
- [ ] **2. Add the engine layer**
  - Changes: `java-template/engine/Module.java` (`build`, `configure`),
    `java-template/engine/Engine.java` (ordered list, two passes, prints
    each pass start).
  - Verify: a temporary entry macro in the scratch folder runs the engine
    with two dummy modules. The log shows both `build` lines before both
    `configure` lines. The temporary macro does not enter the repo.
- [ ] **3. Add the common stub modules**
  - Changes: `java-template/common/Parameters.java`, `Regions.java`,
    `Continua.java`. Each implements `engine.Module` and prints one line
    per pass.
  - Verify: the same temporary-macro run shows the three modules in order.
- [ ] **4. Add the case modules and wire the entry macro**
  - Changes: `ChannelFlowParameters`, `ChannelFlowRegions`,
    `ChannelFlowContinua` extend the common classes, call `super`, print
    one case line per pass. `BuildTemplate1.java` lists them, runs
    `Engine`, then saves `simulation.sim`.
  - Verify: the `.java` and the `.toml` build commands both produce
    `simulation.sim`. The log shows all `build` lines before all
    `configure` lines, in the order Parameters, Regions, Continua. In each
    pass the common line comes before the case line.
- [ ] **5. Document the layers**
  - Changes: README "Layers" paragraph (case, common, engine, layering
    rule, promotion path). `CLAUDE.md` gets the layering rule.
  - Verify: the user reads the wording. Every path named exists.
- [ ] **6. Clean up** - remove this plan file. Tick "Settle multi-file macro
  compilation" in `IMPLEMENTATION_PLAN.md`. "Test case generation" stays
  open.

## Decisions log
- 2026-11-30 - Split the work into two features. This one is the compile
  and layer plumbing. Feature two adds real Parameters, Regions, Continua.
- 2026-11-30 - The two-pass contract is non-negotiable. Every module
  implements `build` and `configure`. The engine runs all `build` calls
  first, then all `configure` calls.
- 2026-11-30 - Put `engine/` and `common/` under `java-template/`, not at
  the top level.
- 2026-11-30 - Case modules extend common classes. Revisit if composition
  reads better.
- 2026-11-30 - Step 1: the `java-template` path is inline in
  `SimulationTemplate.__init__`, not a constant, because it has one use. A
  macro inside `java-template/` puts that folder on the classpath twice.
  This is harmless, so it is left as is.

## PR notes
- No new top-level folders.
- The Windows classpath separator is not tested. The code uses
  `os.pathsep`.
