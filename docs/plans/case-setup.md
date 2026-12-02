# Plan: F1 - channel-flow case setup

Branch: `feature/case-setup`
Roadmap item: F1 in `IMPLEMENTATION_PLAN.md` (test case)
Status: Step 4b done - continua values moved to the case. Next: step 5.

## Objective
Build a channel-flow `.sim` that is ready to mesh and solve: geometry,
physics, region with both periodic pairs, fully developed flow at a fixed
mass flow, and a mesh operation. The case definition is in
[java-template/channel-flow-demo/CASE.md](../../java-template/channel-flow-demo/CASE.md).

## Out of scope
- Solver settings, reports, monitors, simulation operations (F2).
- Derived parts, plots, scenes (F3).
- Running the solver. The user runs the case manually.
- A registry for module objects. Modules use names (see decisions).

## Approach
- Add modules in engine order: Geometry, Continua, Regions, Mesh. Each
  implements `engine.Module` and keeps the two-pass contract.
- Generic code goes to `common/` from the start. Case-specific settings
  (periodic pairs, fully developed flow, sizes) stay in
  `channel-flow-demo/`.
- Each common module offers a declarative API, like `Parameters`. The case
  declares what it wants.
- Modules find each other's objects by name in the STAR-CCM+ tree. The case
  declares the names. Common modules take them as strings. Lookups happen
  in `configure`. A missing name fails with one line that lists the names
  that exist.
- Sizes and physics values come from parameters (`${H}`, `${mdot}`, ...).

## Steps
- [x] **1. Update the layer rule in `CLAUDE.md`**
  - Changes: replace "Promote code to `common/` only when a second case
    needs it" with "Generic modules go to `common/` from the start.
    Case-specific settings stay in the case." Add: modules find each
    other's objects by name. Also fix the same rule in `README.md`.
  - Verify: the user reads the wording.
- [x] **2. Add the case parameters**
  - Changes: rename `L` to `H` (it is the channel height). Add `Lx` =
    `3 * ${H}`, `W` = `${H}`, `mdot` = `${rho} * mag($${U}) * ${H} * ${W}`
    [kg/s], and a mesh base size (e.g. `${H} / 20` [m]). Update the `mu`
    definition. Add the mass-flow kind (mass/time) to
    `Parameters.KNOWN_KINDS` if `kg/s` does not resolve.
  - Verify: a scratch check macro opens the built `.sim` and prints the
    parameters. mdot = 0.36 kg/s, Lx = 0.3 m.
- [x] **3. Add Geometry**
  - Changes: common block-part module with named faces. Case: sizes from
    `${H}`, `${Lx}`, `${W}`. Faces: `wall-bottom`, `wall-top`, `x-min`,
    `x-max`, `z-min`, `z-max`.
  - Verify: the check macro shows one part with six named surfaces and the
    right size.
- [x] **4. Add Continua**
  - Changes: common constant-property gas continuum. The case lists the
    models (steady, segregated flow, constant density, Realizable k-epsilon
    Two-Layer, All y+) and gives rho and mu from `${rho}`, `${mu}`.
  - Verify: the check macro lists the enabled models and the material
    property definitions.
- [x] **4b. Move the continuum values to the case**
  - Changes: `Continua` takes only the name and the models. The case
    overrides `configure`, finds its continuum by name and sets density and
    viscosity. `CASE.md` modules table updated.
  - Verify: the same check macro as step 4 gives the same output.
- [ ] **5. Add Regions**
  - Changes: common region-from-parts and wall boundaries, plus the name
    lookup helper. Case: two periodic interfaces (x and z). The x interface
    uses fully developed flow with mass flow `${mdot}`. The region uses the
    continuum by name.
  - Verify: the check macro shows the region, two wall boundaries, two
    periodic interfaces, and the fully developed setting with 0.36 kg/s.
    Also check that each boundary sits where its name says (step 3 left
    this open): a centroid report per boundary, e.g. `wall-bottom` at
    y = 0 and `x-min` at x = 0.
- [ ] **6. Add Mesh**
  - Changes: common automated mesh operation (surface remesher, trimmer,
    prism layers). Case: base size from parameters, prism layers on walls.
  - Verify: `starccm+ -batch mesh simulation.sim` meshes without errors.
    The check macro shows the cell count (about 10-50 k) and conformal
    periodic interfaces.
- [ ] **7. Clean up** - remove this plan file. Tick F1 in
  `IMPLEMENTATION_PLAN.md`.

## Risks - research with the STAR-CCM+ MCP server before the step
- Step 3: can a block part take its size from parameter expressions, or
  does it need 3D-CAD?
- Step 4: exact model classes for Realizable k-epsilon Two-Layer, All y+.
- Step 5: API for a periodic interface with fully developed flow and a
  fixed mass flow. How to read its pressure jump later (F2).
- Step 6: does the automated mesher make conformal faces on both periodic
  pairs with trimmer + prism layers?

## Handover notes for a new session
- Run Python with `uv run --python 3.12 python ...`. The system `python3`
  is 3.9 and has no `tomllib`.
- Write scratch Java files with the Write tool. Shell heredocs that contain
  `${...}` are blocked by the Bash safety check. Do not `rm -rf` a path held
  in a shell variable.
- Check a built `.sim`: write a scratch macro, then run
  `starccm+ -batch Check.java <path>/simulation.sim`. The executable path is
  in `config/local.toml`.
- Use the `starccm` MCP tools for the API: `find_api_path`,
  `search_code_examples`, `get_class`, `resolve_symbol`, `read_doc_page`.
- Known API facts (from PR #2):
  - `groupObjects` makes a new group on every call. Group once.
  - Derived SI units exist only after `getPreferredUnits(Dimensions)`.
    `Parameters` resolves unit names.
  - Expressions: `${name}` scalar, `$${name}` vector, `mag(...)`.
  - A macro compile error makes STAR-CCM+ exit with code 1.

## Decisions log
- 2026-12-02 - Step 4b replaces the step 4 assumption of a constant-property
  gas. Reason: a second case (e.g. compressible ideal gas, k-omega SST) has
  no constant density to set, and continuum values are an open set. For
  `Continua`: common creates the continuum and enables the models, the case
  sets every value in its own `configure`. Other modules stay as planned.
  The helper `setConstant` stays in the case until a second case needs it.
- 2026-12-02 - Step 4: the case lists the model classes. `common/Continua`
  holds no model choice. Rejected: a fixed model set in `common/`, because
  the model choice is a case value. `Continua` assumes a constant-property
  gas, so the list must include `SingleComponentGasModel`. STAR-CCM+ adds
  `Gradients` and `Wall Distance` itself. One continuum per module.
  Regions find it by the name `channel-physics`.
- 2026-12-01 - Step 3: a `SimpleBlockPart` takes its corners as parameter
  expressions. No 3D-CAD needed. A new block part has no surface until
  `rebuildSimpleShapePart()` runs. `BlockGeometry` splits the surface in
  `build` (the face getters do not depend on the corners) and sets the
  corners in `configure`. It handles one block and sets no corner units: the
  parameter expressions carry metres. All six face names are required, set
  with a `Face` enum.
- 2026-12-01 - Step 2: `H`, `Lx` and `W` go in a new "Geometry" group. The
  mesh base size is `baseSize` in a "Mesh" group, defined as `${H} / 20`.
  `kg/s` did not resolve, so `Parameters.KNOWN_KINDS` got a mass-flow kind
  (`mass(1).time(-1)`).
- 2026-12-01 - Step 1 also edits `README.md` (Layers section). Its old
  sentence "move it from the case folder to `common/`" contradicted the new
  rule. Step list confirmed by the user.
- 2026-12-01 - Physics: fully developed periodic channel flow. Streamwise
  and spanwise periodic. Driven by a fixed mass flow. Realizable k-epsilon.
- 2026-12-01 - Modules find each other's objects by name in the tree. A
  registry stays an option if names cause pain. Constructor wiring was
  rejected as too stiff.
- 2026-12-01 - Generic modules go to `common/` from the start, especially
  post-processing. Case-specific settings stay in the case.
- 2026-12-01 - The user runs the solver manually. An Automation module (F2)
  makes `starccm+ -batch simulation.sim` mesh, solve and save.
- 2026-12-01 - Delivery in three features: F1 setup, F2 solve and measure,
  F3 post-processing.

## PR notes
- Tested: build and scratch check macro (one part, six surfaces, corner 2 =
  [0.3, 0.1, 0.1]). Not tested: the missing-face-name error, and that each
  face sits where its name says (checked in step 5).
- k-epsilon replaces k-omega SST from the design doc.
- Case definition lives in `java-template/channel-flow-demo/CASE.md`.
