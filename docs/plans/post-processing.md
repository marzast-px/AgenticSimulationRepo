# Plan: Post-processing (F3)

Branch: `feature/post-processing`
Roadmap item: F3, post-processing (in `IMPLEMENTATION_PLAN.md`)
Status: Step 4 of 5 done - PNG export

## Objective
Add the F3 post-processing objects to the built `.sim`: a line probe, a
mid-span plane, an XY plot of x-velocity against y, and a mid-span scene.
The run sequence also exports the scene and the plot as PNG files. Each
object group is a generic `common/` module plus a case module, as in F1
and F2.

## Out of scope
- CSV export.
- Checking the profile against the law of the wall.
- Plots in the legacy framework (`XYPlot`). It is deprecated in 2606.
- Real simulation runs and visual checks. The user does these later.

## Approach
- `DerivedParts`: `build` creates the line and the plane on the region.
  The case sets their positions as expressions of the parameters.
- `Plots`: `build` creates an empty XY plot. The case `configure` adds the
  data series on the line and sets the axes (y direction, x-velocity).
- `Scenes`: the case declares one scene with pressure, velocity vectors
  and the two walls as solid surfaces.
- `Automation`: add an Export block after Save. It writes the scene and
  the plot as PNG next to `simulation_solved.sim`.
- Verification in this feature is a build: `javac` and `scripts/build.py`.

## Steps
- [x] **1. Derived parts**
  - Changes: `common/DerivedParts.java`,
    `channel-flow-demo/ChannelFlowDerivedParts.java`, `BuildTemplate1.java`.
    Line `profile-line` from `[${Lx}/2, 0, ${W}/2]` to
    `[${Lx}/2, ${H}, ${W}/2]`. Plane `mid-span`, normal `[0,0,1]`, origin
    `[0,0,${W}/2]`.
  - Verify: `scripts/build.py` builds the `.sim` without errors.
- [x] **2. Plots**
  - Changes: `common/Plots.java`, `channel-flow-demo/ChannelFlowPlots.java`,
    `BuildTemplate1.java`. `build` creates the empty plot
    `velocity-profile`. `configure` adds the series on `profile-line`,
    bottom axis direction `[0,1,0]`, left axis `Velocity[i]`.
  - Verify: `scripts/build.py` builds the `.sim` without errors.
- [x] **3. Scenes**
  - Changes: `common/Scenes.java`, `channel-flow-demo/ChannelFlowScenes.java`,
    `BuildTemplate1.java`. `build` creates the scene `mid-span-scene` and
    three empty displayers. `configure` sets: pressure and velocity
    vectors on `mid-span`, `wall-bottom` and `wall-top` as solid surfaces,
    and fits the camera.
  - Verify: `scripts/build.py` builds the `.sim` without errors.
- [x] **4. PNG export in the run sequence**
  - Changes: `ChannelFlowAutomation.java` (Export block after Save),
    `CASE.md` (modules, outputs, how to run), a comment in
    `runChannelFlow.java`.
  - Verify: `scripts/build.py` builds the `.sim` without errors. The user
    runs the macro later and checks that two PNG files appear.
- [ ] **5. Clean up** - remove this plan file, tick F3 in
  `IMPLEMENTATION_PLAN.md`. Write the PR message before the delete.

## Decisions log
- 2026-12-03 - New plot framework (`Cartesian2DPlot`), not the legacy
  `XYPlot`. The user wants the current framework. Its macro API is
  `@Internal` (`XyDataSeriesConfig`, `PlotAxisInput`). Tested in a
  prototype: it works.
- 2026-12-03 - SUPERSEDED by the entry for step 2 below. First idea:
  `createCartesian2DPlot` fails with no data series ("Unexpected size
  mismatch"), so `build` would create the plot from the case declaration.
  The user rejected it: `build` must not depend on case values.
- 2026-12-03 - PNG export only, in the run sequence (the "simops"). No
  CSV. Prototype note: the Export block joins the base name and the object
  name with no separator and adds " 1" to the scene file. Step 4 sets the
  postfix mode and the base name, and finds where a relative path points.
- 2026-12-03 - Derived part positions are expressions of the global
  parameters. Tested: `setDefinition("[${Lx}/2, 0, ${W}/2]")` gives
  `[0.15, 0, 0.05]`.
- 2026-12-03 - Verification is a build only. No scratch macros, no real
  runs. The user checks the results later.
- 2026-12-03 - Step 1: STAR-CCM+ needs points and a normal to create the
  line and the plane. `DerivedParts.build` gives a unit line and the z
  plane at the origin. The case `configure` sets the real values and the
  line resolution (100). The input parts are a plain `List` (the API takes
  a raw `List`). A raw `NeoObjectVector` gave an unchecked warning.
- 2026-12-03 - Step 2: `build` must not depend on case values, so
  `Plots.build` creates an empty plot with `createPlot(type)`. That call
  works with no data series. The case `configure` adds the series with
  `plot.setup(...)` and sets the two axis objects, "Bottom Axis Data"
  (mode direction, `[0,1,0]`) and "Left Axis Data" (mode scalar,
  `Velocity` component 0). Tested on a solved copy: the CSV runs y = 0 to
  0.1 m against `Velocity[i]`. The real build also runs the configure code.
  `Plots` follows the `Reports` pattern: `plot(name, type)`. The series
  is a `DataSet`, not a `NamedObject`, so the case takes it from
  `getDataSetCollection().get(0)`. The plot has only that series.
- 2026-12-03 - Step 3: `Scenes` follows the same rule. The case declares
  `scene(name)`, `scalarDisplayer`, `vectorDisplayer` and `partDisplayer`.
  `build` creates the scene and the empty displayers. `configure` sets the
  input parts, the field functions and the wall display. STAR-CCM+ may add
  a number to the names, so `build` sets them again. The part displayer
  uses `createPartDisplayer(name)`. The prototype used extra integer
  arguments (-1, 4). The case sets the surface and outline flags itself.
- 2026-12-03 - Step 3: `Scene.initializeAndWait()` and
  `Displayer.initialize()` are deprecated since 19.04 (not for removal).
  STAR-CCM+ still records them in macros, and the prototypes used them. So
  `Scenes.build` keeps them under `@SuppressWarnings("deprecation")`.
- 2026-12-03 - Step 4: the Export block is the last block, after Save, so
  the solved `.sim` is on disk even if the export fails. The output path
  stays at its default. The bytecode of `ExportAutomationBlock` shows that
  an empty path means the folder of the loaded `.sim`, and a relative path
  is relative to that folder. So the PNG files land next to
  `simulation_solved.sim`, as the Save block does. Postfix mode is none, and
  the base name is `channel_flow_`. The files are
  `channel_flow_mid-span-scene.png` and `channel_flow_velocity-profile.png`.
  The resolution stays at the default (per scene, per plot).
- 2026-12-03 - Step 3: the camera and the vector density are not tuned.
  There is no render in this feature, so tuning would be blind. The scene
  uses the defaults and `scene.resetCamera()` at the end of `configure`.

## PR notes
- Prototype on a solved copy of the F2 result: the line probe, plane,
  new plot, scene and Export block all worked headless. The profile was
  symmetric, 1.21 m/s at the wall and 34.7 m/s in the core.
- The profile shows plateaus, because the line probe returns cell values
  and the core cells are 5 mm.
- Not checked in this PR (no runs): the plot with real data, the scene
  render, the camera framing (`resetCamera` runs on the unmeshed `.sim`),
  the vector density, the PNG export, and the final file names and place.
  Prototype note: the Export block wrote both PNG files headless.
