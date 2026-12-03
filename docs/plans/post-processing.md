# Plan: Post-processing (F3)

Branch: `feature/post-processing`
Roadmap item: F3, post-processing (in `IMPLEMENTATION_PLAN.md`)
Status: Step 1 of 5 done - derived parts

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
- `Plots`: the case declares one XY plot (part, y direction, x-velocity).
  `build` creates it from that declaration. STAR-CCM+ cannot create the
  new plot without a data series.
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
- [ ] **2. Plots**
  - Changes: `common/Plots.java`, `channel-flow-demo/ChannelFlowPlots.java`,
    `BuildTemplate1.java`. Plot `velocity-profile`: part `profile-line`,
    bottom axis direction `[0,1,0]`, left axis `Velocity[i]`.
  - Verify: `scripts/build.py` builds the `.sim` without errors.
- [ ] **3. Scenes**
  - Changes: `common/Scenes.java`, `channel-flow-demo/ChannelFlowScenes.java`,
    `BuildTemplate1.java`. Scene `mid-span-scene`: pressure and velocity
    vectors on `mid-span`, `wall-bottom` and `wall-top` as solid surfaces.
  - Verify: `scripts/build.py` builds the `.sim` without errors.
- [ ] **4. PNG export in the run sequence**
  - Changes: `ChannelFlowAutomation.java` (Export block after Save),
    `CASE.md` (modules, outputs, how to run).
  - Verify: `scripts/build.py` builds the `.sim` without errors. The user
    runs the macro later and checks that two PNG files appear.
- [ ] **5. Clean up** - remove this plan file, tick F3 in
  `IMPLEMENTATION_PLAN.md`. Write the PR message before the delete.

## Decisions log
- 2026-12-03 - New plot framework (`Cartesian2DPlot`), not the legacy
  `XYPlot`. The user wants the current framework. Its macro API is
  `@Internal` (`XyDataSeriesConfig`, `PlotAxisInput`). Tested in a
  prototype: it works.
- 2026-12-03 - The new plot needs a data series when it is created. An
  empty plot fails with "Unexpected size mismatch". So `Plots.build`
  creates the plot from the case declaration. This is the one object
  where `build` receives values.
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

## PR notes
- Prototype on a solved copy of the F2 result: the line probe, plane,
  new plot, scene and Export block all worked headless. The profile was
  symmetric, 1.21 m/s at the wall and 34.7 m/s in the core.
- The profile shows plateaus, because the line probe returns cell values
  and the core cells are 5 mm.
