# Plan: F1 - channel-flow case setup

Branch: `feature/case-setup`
Roadmap item: F1 in `IMPLEMENTATION_PLAN.md` (test case)
Status: Step 6 of 7 done - mesh added. Next: step 7 (clean up).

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
- [x] **5. Add Regions**
  - Changes: common `Lookup` helper (name lookup with a one-line error) and
    common `Regions` (region from a part, interfaces between named
    boundaries, continuum by name). The wall boundaries need no code: the
    region makes them. Case: both interfaces are periodic. The x interface
    is fully developed flow with mass flow `${mdot}`. The case sets these
    values in its own `configure`, like step 4b.
  - Verify: the check macro shows the region, its continuum, two wall
    boundaries, two periodic interfaces, and the fully developed setting
    with 0.36 kg/s.
- [x] **6. Add Mesh**
  - Changes: common `AutoMesh`: an automated mesh operation on a part, with
    surface controls on named part surfaces. Case: base size from
    parameters, trimmer maximum cell size 100 % of base, four prism layers,
    and a surface control that disables prism layers on the four periodic
    faces. The case sets these values in its own `configure`.
  - Verify: `starccm+ -batch mesh simulation.sim` meshes without errors.
    The check macro shows the cell count (10-50 k), base-size cells at the
    periodic faces and prism cells at the walls (cell volume probes), 100 %
    matched area on both interfaces after initializing the solution, and
    each boundary centroid where its name says (closes the open item from
    step 3).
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
- Known API facts (from F1):
  - A scratch check macro that imports `common` needs
    `-classpath <repo>/java-template` on the `starccm+` command line.
  - `createBoundaryInterface(b0, b1, name)` adds a number to the name
    (`x-periodic 1`). `Regions` sets the name again.
  - Fully developed interface: `setInterfaceType(FullyDevelopedInterface.class)`,
    topology `PERIODIC`, flow option `MASS_FLOW_RATE`, value
    `FullyDevelopedMassFlowRate`. Side 0 is upstream. The guide says the
    computed pressure jump is in the interface's `Mass Flow Rate Controls`
    value. The API for it is not checked yet (F2).
  - A STAR-CCM+ licence failure (`Asked for 1 license ... got 0`) is a server
    issue, not a code error. Retry later.
  - Disable prism layers on part surfaces: a surface control
    (`getCustomMeshControls().createSurfaceControl()`), then
    `getCustomConditions().get(PartsCustomizePrismMesh.class)
    .getCustomPrismOptions().setSelected(PartsCustomPrismsOption.Type.DISABLE)`.
  - Mesh checks in a scratch macro: `sim.getMeshPipelineController()
    .generateVolumeMesh()` meshes; `ElementCountReport` counts cells; a
    `PointPart` (`star.vis`) plus a `MaxReport` on the field function
    `Volume` probes one cell; `AreaAverageReport` on the `Centroid`
    component functions gives a boundary position. `starccm+ -batch mesh
    x.sim` saves `x@meshed.sim` next to the input.

## Decisions log
- 2026-12-02 - Step 6: with the default controls, prism layers also grow on
  the four periodic faces (their parent boundaries are walls). The guide's
  tip (velocity inlet / pressure outlet) is not needed. A surface control
  with prism layers set to `DISABLE` fixes it. Without a trimmer maximum
  cell size the core grows to 20 mm (about 5 cells across the height), so
  the case sets it to 100 % of the base size. Mesh values (4 layers, default
  stretching 1.5 and total thickness 33 % of base) are first guesses. By
  Dean's estimate the first cell centre is at y+ of about 0.6. They are not
  validated. The module is `AutoMesh` (not `Mesh`), and it follows the same
  pattern as step 4b: `common` creates, the case sets the values.
  `isConformal()` is false for these interfaces, so the check uses the
  matched area instead. It needs `initializeSolution()`.
- 2026-12-02 - Step 5: `Regions` creates the region and the interfaces. The
  case sets the interface values (topology, type, mass flow) in its own
  `configure`, and calls `super.configure(sim)` first so the continuum gets
  assigned. `Regions.build` looks up the part by name, because creating a
  region needs the part. It relies on `Geometry` coming first in
  `new Engine(...)`. This differs from the rule "the lookup happens in
  `configure`" in `CLAUDE.md`. Open for the user: change that rule.
  The face-position check moved to step 6, since step 5 has no mesh.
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
- Tested: build and scratch check macros (one part with six surfaces and
  corner 2 = [0.3, 0.1, 0.1]; the continuum models and properties; the
  region, its continuum, the two periodic interfaces and the 0.36 kg/s mass
  flow; the `Lookup` error; `starccm+ -batch mesh` (33 600 cells, base-size
  cells at the periodic faces, prism cells at the walls, 100 % matched
  interfaces, each boundary centroid at its named position)). Not tested:
  the missing-face-name error in `BlockGeometry`. No automated tests exist.
  The checks are scratch macros, not in the repo.
- k-epsilon replaces k-omega SST from the design doc.
- Case definition lives in `java-template/channel-flow-demo/CASE.md`.
