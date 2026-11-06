# Sample Repository Set-up: Channel Flow Demo

Nov 5, 2026 · @Marian Zastawny

The repository is a small, public-safe STAR-CCM+ template for a channel flow, built so that a viewer can watch one change go from ticket to rebuilt, tested, measured result. Keep it small enough to read in one sitting and fast enough to run in minutes, otherwise the demo shows patience instead of the workflow.

## Purpose and scope

**What it must demonstrate.** Each of the eight simulation-as-code principles needs one visible artefact in the repo:

| Principle | Visible in the repo as |
| --- | --- |
| Code is the source of truth, no hand edits | `.sim` files are git-ignored and rebuilt by one command |
| One shape: build, then configure | Every module has a `build` and a `configure` method, run in two passes |
| Modular by default | Engine, common modules, one scenario, two add-ons |
| Version everything | Tags for delivered versions; run records name the commit |
| Develop like software | Issue template, branch and PR convention, a short history that tells the story |
| Measure everything | A run record per case and an HTML comparison report |
| Tests decide | A smoke test and a regression test written before the feature they guard |

**Where it stops.** One solver (STAR-CCM+), one geometry family, no customer data, no claim of CFD validation beyond a sanity check against a published correlation. It is a teaching repo: the architecture matters, the physics only has to be credible.

**Conditions.** The layer names (engine, common modules, scenario, add-ons) and the build-then-configure contract follow the principles above. Anything marked *to confirm* needs checking against the real harness before the repo is shown as "how we do it".

## The demo case: channel flow

Use an incompressible, steady, turbulent flow between parallel walls, modelled as a short 3D slab with periodic side planes. It meets the three needs of a demo: it builds from parameters alone (no CAD file to ship), it converges in minutes on a laptop-sized mesh, and a published friction correlation gives a sanity check that is not just "same as last time".

| Item | Proposed value | Why |
| --- | --- | --- |
| Geometry | Box, height H, length 10 H, span 2 H, all set by parameters | No external CAD; one parameter change gives a new geometry |
| Inlet / outlet | Velocity inlet at bulk velocity, pressure outlet | Standard, easy to explain |
| Side planes | Periodic | Removes side-wall effects with no extra geometry |
| Walls | No-slip, wall-resolved prism layers | Gives a clean y+ story for the add-on |
| Physics | Steady, incompressible, RANS (k-omega SST) | Fast and robust |
| Reynolds number | Re\_b = 10 000 baseline (bulk velocity, full height) | Fully turbulent, small mesh |
| Mesh | Trimmed cells with prism layers, about 0.2 to 0.5 M cells | Meshes and runs in minutes |
| Stopping | Iteration cap plus residual and KPI-stability criteria | Same rule for every case |

**Scenarios.** Keep two, so the scenario layer has something to vary:

1. `channel_baseline`: the case above.
2. `channel_reynolds_sweep`: the same template, Re\_b from a list in the config (for example 5 000, 10 000, 20 000), one case per value.

**KPIs recorded per case.** Pressure drop per unit length, mean wall shear stress, friction coefficient, mean and maximum y+, cell count, iterations to stop, build time, run time.

**Sanity check.** Compare the friction coefficient with Dean's correlation, Cf ≈ 0.073 Re\_b^-0.25. *To confirm:* the coefficient and the Reynolds range where it holds, before it becomes a pass/fail threshold. The tolerance should be wide (a first guess is ±10%); this is a plausibility gate, not validation, and it only applies to this geometry, turbulence model and Re\_b range.

## Repository layout

One top-level folder per layer, plus folders for tests, telemetry and LLM context. Folder names are proposals; keep the structure.

```text
channel-flow-demo/
├── README.md                 what it is, how to build and run in 3 commands
├── CLAUDE.md                 rules for the LLM (see LLM-facing files)
├── .gitignore                *.sim, results/, build output
├── macros/
│   └── buildTemplate_1.java  entry point: picks scenario + add-ons, calls the engine
├── engine/                   two-pass runner: build pass, then configure pass
├── common/                   Parameters, Mesh, Continua, Regions, Reports, Plots, Scenes
├── scenarios/
│   ├── channel_baseline/     scenario code + config
│   └── channel_reynolds_sweep/
├── addons/
│   ├── WallYPlus/            y+ report and scene
│   └── PressureDrop/         pressure-drop report
├── config/                   one small file per case: Re_b, H, mesh size, add-ons on/off
├── reference/                recorded macros and API notes the LLM reads
├── tests/
│   ├── smoke/                builds on defaults, runs a few iterations
│   ├── regression/           KPIs vs stored reference values
│   └── reference_values/     accepted KPIs, versioned like code
├── telemetry/                run-record schema, collector, HTML comparison report
├── scripts/                  build, run, test and Slurm submit wrappers
├── docs/                     architecture note, add-on how-to, ticket template
└── results/                  git-ignored output per case
```

**Rules for the tree.**

- Nothing generated is committed: no `.sim`, no results, no logs. The one exception is `tests/reference_values/`, which is small, reviewed data.
- One class per module, one folder per scenario or add-on, so a pull request touches a readable number of files.
- The entry-point macro stays thin. If it grows logic, the logic belongs in the engine or a module.
- *To confirm:* how the real harness compiles several Java files into one macro run (source path, classpath or a build step). Settle this before writing the engine; it decides the folder structure.

## Layer contracts

Each layer has one job and one interface: a `build` method that creates objects and a `configure` method that sets values. The engine runs every `build` first, then every `configure`, so no module has to care about the order in which other modules are written.

&#91;embedded content: template layers and passes · 4 layers, 2 passes\]

Both passes visit every layer and every enabled add-on, in the same order. Add-ons sit beside the layers because any scenario can switch them on.

| Layer | Owns | Must not |
| --- | --- | --- |
| Entry point | Choosing the scenario, its config and its add-ons | Hold logic; it hands over to the engine |
| Engine | The two-pass loop, error reporting, the run record | Know anything about a specific physics setup |
| Common modules | What every simulation needs: Parameters, Mesh, Continua, Regions, Reports, Plots, Scenes | Depend on a scenario |
| Scenario | What is specific to one workflow: geometry, boundary conditions, which common modules and add-ons it uses | Reach into another scenario |
| Add-ons | One optional capability, with the same build and configure methods | Change objects it did not create, except through a documented hook |

**Rules that keep the contract honest**

- `build` creates objects and sets no values. `configure` sets values and creates nothing.
- A value that changes between cases lives in `config/`, never in a module.
- Every module has a test that builds it alone, so a failure points to one file.

*To confirm:* why the real harness uses two passes. A candidate reason is that settings refer to other objects, so every object must exist before any value is set. Replace this sentence with the real reason.

## Add-on example: WallYPlus

Build `WallYPlus` as the first add-on. It is useful on a channel (it checks the wall-resolution assumption), self-contained, and easy to show being switched on for one scenario and off for another.

```java
// Illustrative skeleton. Replace with the real interface from the harness.
public class WallYPlus implements AddOn {

    // Pass 1: create every object, set no values
    public void build(Simulation sim) {
        // wall y+ field function reference, report, monitor, scene, displayer
    }

    // Pass 2: set every value
    public void configure(Simulation sim) {
        // wall boundary selection, scalar range 0 to 5, report name for telemetry
    }
}
```

```java
// In scenarios/channel_baseline: opt in with one line
addOns = List.of(new WallYPlus(), new PressureDrop());
```

**Acceptance for the add-on**

- Switching it on adds a y+ report, a monitor and a scene, and nothing else changes in the setup.
- Switching it off removes them; the other reports and the KPIs are unchanged.
- The mean and maximum y+ appear in the run record, so the regression test can read them.

**The demo move.** After the first scenario works, add `PressureDrop` live (or from a prepared branch). Both scenarios pick it up on the next build, with no edit to either scenario.

## Tests and telemetry

Three tests and one run record are enough. Write each test before the feature it guards, then let the LLM implement until it passes.

| Test | Checks | Runs | Needs solver |
| --- | --- | --- | --- |
| Smoke | Template builds on defaults without errors; object counts match; 5 to 10 iterations complete | Every PR | Yes |
| Regression | KPIs within tolerance of `reference_values/`; mesh cell count within a set band | Every PR touching a module | Yes |
| Plausibility | Cf within a wide band of the published correlation; y+ in the intended range | Nightly or on demand | Yes |

**Run record.** Every case writes one small JSON file next to its results. It is the answer to "which version made this result?".

| Field | Example |
| --- | --- |
| `commit`, `tag`, `dirty` | `a1b2c3d`, `v0.2.0`, `false` |
| `scenario`, `config_hash` | `channel_baseline`, `9f3e…` |
| `stage_times_s` | build, mesh, solve, post |
| `kpis` | pressure drop, wall shear stress, Cf, mean and max y+, cells |
| `status` | converged, iteration cap, failed |

A `dirty` flag (uncommitted changes at build time) makes a result from an unversioned setup visible at a glance.

**Comparison report.** One Python script reads two or more run records and writes a single HTML page: KPI table with deltas, timing table, and a convergence plot. This answers the two questions that every change must answer: is it faster, and are the results unchanged.

**Conditions.** Solver tests need a STAR-CCM+ licence, so they cannot run on a generic CI runner. See the open decisions for how to handle that. Tolerances are first guesses; set them after three identical rebuilds show the real run-to-run scatter.

## Development workflow

Every change in the demo repo goes through the same loop, including the first commits, so the Git history is itself part of the demo.

1. **Ticket.** A GitHub issue (or Jira or Linear item) stating what is needed and why, from `docs/ticket_template.md`.
2. **Description.** What to build, in terms of modules and the build-then-configure contract. It doubles as the LLM prompt.
3. **Plan.** The LLM proposes the files it will touch; the engineer approves or trims.
4. **Test first.** Add or extend the test that defines done.
5. **Implement.** The LLM writes code until the tests pass.
6. **Review.** Pull request, with the test diff read first and the code diff second.
7. **Merge and tag.** Squash or rebase per team habit; tag when a version is delivered.

**Git conventions**

- Branch per ticket: `feat/12-wall-yplus`, `fix/15-outlet-bc`.
- Commit message: the ticket id and the reason for the change, not a restatement of the diff.
- Tags: `v0.1.0` for the baseline scenario, one tag per demo checkpoint. A customer-rerun story is then: check out the tag, change one value in `config/`, rebuild.
- Protect `main`: pull request required; tests must pass before merge.

**Seed tickets for the demo history.** Prepare four so the story is ready: (1) baseline template builds, (2) channel\_baseline runs and records KPIs, (3) add the WallYPlus add-on, (4) add the Reynolds sweep scenario. Each should be a small PR.

## LLM-facing files

The LLM implements; the engineer designs. These files give it the context to implement well and the limits to stay inside.

| File | Holds |
| --- | --- |
| `CLAUDE.md` | Repo map, the build-then-configure contract, naming rules, how to run the tests, and what not to do (no hand-edited `.sim`, no generated files committed, no new module without a test) |
| `reference/` | Recorded macros for the STAR-CCM+ objects the demo needs, each with a one-line note on what it creates. The LLM copies the API calls from here rather than guessing them |
| `.claude/skills/add-module/` | A repeatable recipe: create the class, add `build` and `configure`, register it, add a test |
| `.claude/skills/add-addon/` | The same for an add-on, including the opt-in line in a scenario |
| `docs/ticket_template.md` | Fields that make a ticket a usable prompt: goal, scope, acceptance test, files not to touch |

**Where the STAR knowledge comes from.** Two routes exist: recorded macros kept in `reference/`, or an MCP server that serves API documentation. For a sample repo, start with recorded macros: nothing to install, and a viewer can open the folder and see exactly what the LLM was given.

**Keep review possible.** Ask for small modules, and for tests the engineer reads closely. An LLM can generate more code than anyone reviews, so the limit on module size is part of the design, not a style choice.

## Build order and open decisions

**First step:** create the empty repo with `README.md`, `.gitignore` and `CLAUDE.md`, then write the smoke test for a template that does not exist yet. Everything else follows the seed tickets.

1. **Skeleton.** Repo, folders, `CLAUDE.md`, ticket template. Gate: a viewer can find every layer by folder name.
2. **Engine and one common module.** Two-pass runner and `Parameters`. Gate: smoke test builds an empty template.
3. **Baseline scenario.** Geometry, continua, regions, mesh, boundary conditions. Gate: one command builds the `.sim` from nothing.
4. **Run and record.** Solve, write the run record. Gate: two rebuilds give the same KPIs within tolerance; set the regression tolerances from that scatter.
5. **First add-on.** `WallYPlus`. Gate: on/off acceptance checks pass.
6. **Second scenario.** Reynolds sweep and comparison report. Gate: one HTML page compares three cases.
7. **Demo rehearsal.** Tag `v1.0.0`, run the change-one-value rerun from the tag on a clean checkout.

**Open decisions** (recommendation in the last column; the choice is yours)

| Decision | Options | Recommended |
| --- | --- | --- |
| Geometry source | A: built from parameters in STAR; B: small STEP file in the repo; C: Python-generated CAD | A: no external file, parameter change gives new geometry; switch to B only to show a CAD-driven input |
| Solver tests in CI | A: none, run locally or on Slurm; B: licensed self-hosted runner; C: compile and unit-test only in CI, solver tests on demand | C: keeps CI free of licence needs, solver tests stay in reach through one script |
| STAR knowledge for the LLM | A: recorded macros only; B: MCP server only; C: both | A for the first version; add B once the repo needs API lookups beyond what the recordings cover |

**To confirm before showing it as "how we do it":** the real engine interface and layer names, the reason for the two-pass design, the compile step for multi-file macros, and the real telemetry fields. Replace each guess in this document with the actual Hermes behaviour.
