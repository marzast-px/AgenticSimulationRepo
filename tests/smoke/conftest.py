"""Shared by the smoke tests: skip without STAR-CCM+, and run a macro on a built .sim."""

import os
import subprocess
from pathlib import Path

import pytest

from scripts import build

# STAR-CCM+ prints this when it gets no licence. The same text is in scripts/build.py.
LICENCE_REFUSED = "Failed to get all licenses"


@pytest.fixture(scope="session")
def starccm() -> Path:
    """The STAR-CCM+ executable. The smoke tests skip when STAR-CCM+ is not set up."""
    try:
        return build.load_executable()
    except build.BuildError as exc:
        pytest.skip(f"STAR-CCM+ is not set up: {exc}")


@pytest.fixture(scope="session")
def run_macro(starccm):
    """Return a function that runs a macro on a .sim. With no licence, it uses a Power Session."""

    def run(macro: Path, sim: Path, output_dir: Path) -> None:
        log_path = output_dir / f"{macro.stem}.log"
        classpath = os.pathsep.join([str(macro.parent), str(build.REPO_ROOT / "java-template")])

        def run_session(power: bool) -> int:
            # "-power" uses a Power Session licence. The log keeps the last session only.
            command = [str(starccm)] + (["-power"] if power else [])
            command += ["-classpath", classpath, "-batch", str(macro), str(sim)]
            with log_path.open("w", encoding="utf-8") as log_file:
                return subprocess.run(
                    command, cwd=output_dir, stdout=log_file, stderr=subprocess.STDOUT, text=True
                ).returncode

        # First try: a normal session. With no licence, try a Power Session.
        returncode = run_session(power=False)
        if returncode != 0 and LICENCE_REFUSED in log_path.read_text(encoding="utf-8"):
            returncode = run_session(power=True)

        # The macro must end without an error.
        if returncode != 0:
            pytest.fail(f"{macro.name} failed with exit code {returncode}. See {log_path}.")

    return run
