# Plan: Multi-file macros, the engine, and declarative Parameters

Branch: `feature/multi-file-macros`
Roadmap item: Settle multi-file macro compilation (+ Parameters from "Test case generation")
Status: Step 4 of 5 done - layers documented

## Objective
Make macros that span several Java files build with one command. Add a
minimal engine that runs the two-pass contract: every module's `build`,
then every module's `configure`. Add the first real module: Parameters,
declared as a table in the case, so every declared parameter is both
built and configured.

## Out of scope
- Continua and Regions. Feature two, with their own design.
- A TOML `classpath` key.
- Scenarios, add-ons, telemetry, run records, engine error reporting.

## Approach
- Layout under `java-template/`:
  - `engine/` (package `engine`): `Module` interface, `Engine` runner.
  - `common/` (package `common`): `Parameters`, `ParameterSpec`.
  - `channel-flow-demo/` (default package): entry macro and
    `ChannelFlowParameters`.
- The engine does not wrap the STAR-CCM+ API. It only orders the passes.
  Each module is listed once, so no pass is missed.
- A case declares parameters as a table:
  `vector("Flow", "U", "[30, 0, 0]").units("m/s").tag("input")`.
  The same list feeds both passes.
- Values live in the case (the template). Units are STAR-CCM+ unit names
  (`m/s`, `mm`, `kph`). No `.units()` means dimensionless.
- A new property = one field and one chaining method in `ParameterSpec`,
  plus one line in `Parameters.build` or `configure`.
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
- A macro compile error makes STAR-CCM+ exit with code 1. `check_build`
  catches it through the exit code.
- `groupObjects` and `addToGroup` make a new group on every call ("Flow",
  "Flow 2"). Create each group once, with all its members.
- A new simulation has only base units as named objects (`m`, `kg`, `Pa`).
  `getObject("m/s")` fails. `getPreferredUnits(Dimensions)` returns `m/s`,
  `kg/m^3`, `Pa-s`.
- Parameters have no comment field (`setComment` does not exist).
- Derived SI units (`m/s`, `kg/m^3`, `Pa-s`) exist only after
  `getPreferredUnits` asks for them. Non-SI units (`mm`, `kph`, `ft/s`)
  appear in `getCompatibleUnits`. STAR-CCM+ has `kph`, not `km/h`.
- Expression syntax: `${name}` for a scalar, `$${name}` for a vector,
  `mag(...)` for a magnitude.

## Steps
- [x] **1. Add the classpath to `build.py`**
  - Changes: `SimulationTemplate.classpath`. Command becomes
    `starccm+ -new -classpath <cp> -batch <macro>`. Update docstring and
    tests.
  - Verify: unit tests pass. A real build of `BuildTemplate1.java` still
    produces `simulation.sim`.
- [x] **2. Add the engine**
  - Changes: `java-template/engine/Module.java` (`build`, `configure`),
    `java-template/engine/Engine.java` (modules listed once, two passes,
    one log line per pass).
  - Verify: a temporary entry macro in the scratch folder runs the engine
    with two dummy modules through `build.py`. The log shows both `build`
    lines before both `configure` lines. The temporary macro does not enter
    the repo.
- [x] **3. Add declarative Parameters and wire the entry macro**
  - Changes: `common/Parameters.java` (`scalar`, `vector`, build and
    configure passes, unit lookup by name), `common/ParameterSpec.java`
    (`units`, `tag`).
    `channel-flow-demo/ChannelFlowParameters.java` with Re, U (vector),
    L, rho, mu. `BuildTemplate1.java` runs `Engine` with it, then saves
    `simulation.sim`.
  - Verify: the `.java` and `.toml` build commands both produce
    `simulation.sim`. A scratch check macro opens the built `.sim` and
    prints groups, definitions, units, values and tags: Flow (Re, U, L),
    Fluid (rho, mu), mu = 3.6e-4 Pa-s. A scratch case resolves `mm` and
    `kph`, and `km/h` fails with one line.
- [x] **4. Document the layers**
  - Changes: README "Layers" paragraph (case, common, engine, layering
    rule, promotion path). `CLAUDE.md` gets the layering rule and the
    two-pass contract.
  - Verify: the user reads the wording. Every path named exists.
- [ ] **5. Clean up** - remove this plan file. Tick "Settle multi-file macro
  compilation" in `IMPLEMENTATION_PLAN.md`. Note there that Parameters is
  done, and Continua and Regions remain.

## Decisions log
- 2026-11-30 - Split the work into two features. This one is the compile
  plumbing, the engine and Parameters. Feature two adds Continua and
  Regions.
- 2026-11-30 - The two-pass contract is non-negotiable. Every module
  implements `build` and `configure`. The engine runs all `build` calls
  first, then all `configure` calls.
- 2026-11-30 - Put `engine/` and `common/` under `java-template/`, not at
  the top level.
- 2026-11-30 - Case modules extend common classes.
- 2026-11-30 - Step 1: the `java-template` path is inline in
  `SimulationTemplate.__init__`, not a constant, because it has one use. A
  macro inside `java-template/` puts that folder on the classpath twice.
  This is harmless, so it is left as is.
- 2026-11-30 - Considered dropping the engine (explicit calls in the entry
  macro). Kept it: listing each module once guarantees both passes run.
  The engine does not wrap the STAR-CCM+ API.
- 2026-11-30 - Parameters are declared as a table, so every declared
  object is built and configured. Replaces the planned stub modules.
- 2026-11-30 - Values live in the template, not in `config/`. Overrides the
  design doc.
- 2026-12-01 - Units by STAR-CCM+ name (`.units("m/s")`), not by
  dimension. The lookup uses an existing unit first, then searches the
  compatible units of each known kind. A new kind of quantity = one line in
  `Parameters.KNOWN_KINDS`. Unit lookup runs in the build pass, because it
  can create unit objects. No `.units()` = dimensionless. The user may
  revisit this default later.
- 2026-11-30 - Corrected finding: a compile error exits with code 1, not 0.
  The earlier test read the server line, not the process exit code.
- 2026-12-01 - Step 4: the README layers text is case-neutral (`<case>/`),
  because this is a template repo and cases will change. The design doc
  is not updated.

## PR notes
- No new top-level folders.
- The Windows classpath separator is not tested. The code uses
  `os.pathsep`.
- Values in the template and SI-only input differ from the design doc.
- The design doc still describes values in `config/` and top-level
  layer folders. Not updated in this PR.
