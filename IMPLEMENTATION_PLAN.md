# Implementation Plan

Lightweight, working list of next steps toward the channel-flow-demo described in
[Sample Repository Set-up Channel Flow Demo.md](Sample%20Repository%20Set-up%20Channel%20Flow%20Demo.md).
Not exhaustive - just enough to guide the next 10-15 steps. Check items off and
add new ones as they come up; re-order freely.

## Status
Phase 1 (build script + stub macro) is in place. Below is what comes next.

## Steps

- [x] **Verify the basic build template** - run `scripts/build.py` against a real
      STAR-CCM+ install, confirm `BuildTemplate1.java`'s `StarMacro` API calls
      (`getActiveSimulation`, `saveState`, etc.) and the `-new -batch` flags actually
      work as assumed (currently marked `UNVERIFIED` in the source).
- [x] **Update setup / configuration docs** - expand the README with real steps to
      connect to a local Simcenter STAR-CCM+ install and run a build: confirmed
      executable paths, license server notes if needed, and what a successful first
      run looks like.
- [x] **Configure access to an MCP server** for STAR-CCM+ API/documentation lookup
      (per the "Where the STAR knowledge comes from" section of the plan).
- [x] **Document adding the MCP server** - how another engineer or the LLM connects
      to it (config location, auth if any), so this isn't tribal knowledge.
- [x] Settle multi-file macro compilation (source path / classpath / build step) -
      blocks the `engine/` + `common/` folder structure. `build.py` passes
      `-classpath`; `engine/` and `common/` now live under `java-template/`.
- [x] **Test case** - fully developed periodic channel flow, defined in
      [java-template/channel-flow-demo/CASE.md](java-template/channel-flow-demo/CASE.md).
      `Parameters` is done.
  - [x] **F1, case setup** - Geometry, Continua, Regions (periodic pairs,
        fully developed flow), Mesh.
  - [x] **F2, solve and measure** - Solver, Reports (mass flow, pressure drop),
        Automation (Mesh -> Run -> Save). Gate: pressure drop within +-10 % of
        Dean's correlation.
  - [x] **F3, post-processing** - Derived parts, XY velocity profile, mid-span
        scene.
- [ ] **Update AI instructions (`CLAUDE.md`)** based on what the above generation
      step reveals about the real engine interface, API calls, and any corrections
      to the guesses already flagged as `UNVERIFIED`/`to confirm`.

- [x] Add the smoke test: `uv run pytest -m smoke` builds the channel, compares
      its setup with a reference XML, runs a small version and checks the run
      facts. See the Testing section of the README.
- [ ] Add the first add-on, `WallYPlus`, with its on/off acceptance checks.
- [ ] Add the regression test: the key results of a run, checked against
      reference data that lives outside the repo. A file in the repo holds the
      path to the data. People run large cases by hand.
- [ ] Add `PressureDrop` add-on and the `channel_reynolds_sweep` scenario.
- [ ] Write the HTML comparison report script and tag `v1.0.0`.



--- TODO
- build - use backup license
- set-up settings.json repo for java
- Agents config:
-- Work implementation planner

- single set-up script with ccm pathI
- tagging rules (in repo)

- perdormance measurements