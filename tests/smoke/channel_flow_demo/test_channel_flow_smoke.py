"""Smoke test of the channel-flow demo: build it, run a small version, check the results.

Two kinds of check:
- The setup of the built .sim must equal setup_reference.xml. A change to the
  .sim that is not in the reference fails the test.
- The run facts must be as expected, for example which criterion ended the run.

To write a smoke test for your own case, copy this file and SmokeChannelFlow.java.
Change the case file, the names in the macro and the checks. Then make the first
reference: run the test and copy setup.xml, as the failure message says.
"""

import difflib
import json
import shutil
import time
from pathlib import Path

import pytest

from scripts import build

pytestmark = pytest.mark.smoke

CASE = build.REPO_ROOT / "java-template" / "channel-flow-demo" / "channel_flow_demo.toml"
SMOKE_MACRO = Path(__file__).parent / "SmokeChannelFlow.java"
SETUP_REFERENCE = Path(__file__).parent / "setup_reference.xml"
OUTPUT_DIR = build.REPO_ROOT / "results" / "smoke" / "channel_flow_demo"
SHOWN_DIFF_LINES = 40


@pytest.fixture(scope="module")
def smoke_run(request, run_macro) -> Path:
    """Build the case, run the smoke macro on it, and return the folder with the results."""
    # Start with an empty folder, so that files of an earlier run cannot pass a check.
    shutil.rmtree(OUTPUT_DIR, ignore_errors=True)

    # Build the .sim in the same way as a user does.
    started = time.perf_counter()
    exit_code = build.main([str(CASE), "--output-dir", str(OUTPUT_DIR)])
    assert exit_code == 0, f"the build failed. See {OUTPUT_DIR / 'build.log'}."
    built = time.perf_counter()

    # Run the smoke macro on the built .sim.
    run_macro(SMOKE_MACRO, OUTPUT_DIR / "simulation.sim", OUTPUT_DIR)
    finished = time.perf_counter()

    # Show the time. It depends on the machine, so no test checks it.
    reporter = request.config.pluginmanager.get_plugin("terminalreporter")
    reporter.write_line(f"channel_flow_demo smoke: build {built - started:.0f} s, run {finished - built:.0f} s")
    return OUTPUT_DIR


@pytest.fixture(scope="module")
def facts(smoke_run) -> dict:
    """What the run did. SmokeChannelFlow.java writes it."""
    return json.loads((smoke_run / "run_facts.json").read_text(encoding="utf-8"))


def test_setup_matches_the_reference(smoke_run):
    # Compare the setup of the built .sim with the reference, line by line.
    reference = SETUP_REFERENCE.read_text(encoding="utf-8") if SETUP_REFERENCE.is_file() else ""
    setup = (smoke_run / "setup.xml").read_text(encoding="utf-8")
    diff = list(
        difflib.unified_diff(
            reference.splitlines(keepends=True),
            setup.splitlines(keepends=True),
            "setup_reference.xml",
            "setup.xml",
            n=1,
        )
    )
    if not diff:
        return

    # Show the first changed lines and the command that accepts the change.
    shown = "".join(diff[:SHOWN_DIFF_LINES])
    hidden = len(diff) - SHOWN_DIFF_LINES
    more = f"... and {hidden} more lines\n" if hidden > 0 else ""
    copy = f"cp {(smoke_run / 'setup.xml').relative_to(build.REPO_ROOT)} {SETUP_REFERENCE.relative_to(build.REPO_ROOT)}"
    pytest.fail(
        f"The setup of the .sim is not the reference.\n{shown}{more}"
        f"If the change is intended, accept it with:\n  {copy}",
        pytrace=False,
    )


def test_pressure_drop_criterion_ends_the_run(facts):
    satisfied = [name for name, is_satisfied in facts["criteria"].items() if is_satisfied]
    assert satisfied == ["pressure-drop-criterion"]


def test_mass_flow_is_the_target(facts):
    assert facts["reports"]["MassFlow"] == pytest.approx(0.36, rel=1e-3)


def test_pressure_drop_is_plausible(facts):
    # The band is wide, because the mesh is coarse. 23.7 Pa is from Dean's correlation.
    assert facts["reports"]["PressureDrop"] == pytest.approx(23.7, rel=0.25)


def test_mesh_stays_small(facts):
    assert facts["cells"] < 10_000


def test_scene_and_plot_are_exported(smoke_run):
    for name in ("channel_flow_mid-span-scene.png", "channel_flow_velocity-profile.png"):
        assert (smoke_run / name).is_file(), f"{name} is missing"
