"""Build a STAR-CCM+ .sim file from a Java macro or a case TOML file.

Usage:
    python scripts/build.py <macro.java | case.toml> [--output-dir DIR]

The input is a .java macro or a .toml case file. A case file has a [build]
table with these keys:
    macro       Required. Path to the macro, relative to the case file.
    name        Optional. Names the default output dir. Default: macro name.
    output_dir  Optional. Default: results/<name>.
--output-dir beats output_dir, which beats the default. Other paths are
relative to the current directory.

The macro's folder and java-template/ are on the classpath, so a macro can
use classes from both.

STAR-CCM+ runs in the output dir. It writes simulation.sim and build.log
there. The path to STAR-CCM+ comes from config/local.toml. If STAR-CCM+ gets
no licence, the script runs it again as a Power Session (-power).

Standard library only. Run it from any directory.
"""

from __future__ import annotations

import argparse
import os
import subprocess
import sys
from pathlib import Path

# Stop early, with a README pointer, if this Python has no tomllib.
try:
    import tomllib
except ImportError:
    version = f"{sys.version_info.major}.{sys.version_info.minor}"
    sys.exit(f"error: Python 3.11+ is required (found {version}). See README.md, Setup.")

# Machine-local config. Found from this script, so the current directory does not matter.
REPO_ROOT = Path(__file__).resolve().parents[1]
LOCAL_CONFIG = REPO_ROOT / "config" / "local.toml"

# Every error ends with one of these.
SETUP_HINT = "See README.md, Setup."
USAGE_HINT = "See README.md, Usage."


class BuildError(Exception):
    """A problem the user can fix. The message is one line and points to the README."""


def load_toml(path: Path, what: str, hint: str) -> dict:
    """Parse a TOML file. Raise BuildError if it is missing or invalid."""
    # The file must exist.
    if not path.is_file():
        raise BuildError(f"{what} not found: {path}. {hint}")

    # The file must be valid TOML.
    try:
        with path.open("rb") as handle:
            return tomllib.load(handle)
    except tomllib.TOMLDecodeError as exc:
        raise BuildError(f"{what} is not valid TOML: {path} ({exc}). {hint}") from exc


class SimulationTemplate:
    """The macro to run and the folder for its results.

    The input is a .java macro or a .toml case file. For each setting,
    the CLI value beats the TOML value, which beats the default.
    """

    def __init__(self, input_path: Path, output_dir: Path | None = None):
        # Relative CLI paths resolve against the current directory.
        input_path = input_path.resolve()
        if not input_path.is_file():
            raise BuildError(f"input file not found: {input_path}. {USAGE_HINT}")

        # The file suffix decides where the macro and the settings come from.
        suffix = input_path.suffix.lower()
        if suffix == ".java":
            settings = {}
            self.macro = input_path
        elif suffix == ".toml":
            settings = self._read_case_file(input_path)
            self.macro = self._find_macro(input_path, settings)
        else:
            raise BuildError(
                f"input must be a .java macro or a .toml case file, got: {input_path.name}. "
                f"{USAGE_HINT}"
            )

        # Let the macro use classes from its own folder and from java-template/.
        self.classpath = os.pathsep.join([str(self.macro.parent), str(REPO_ROOT / "java-template")])

        # Pick the name and the output dir: CLI, then TOML, then default.
        self.name = settings.get("name") or self.macro.stem
        output_dir = output_dir or settings.get("output_dir") or Path("results") / self.name
        self.output_dir = Path(output_dir).resolve()

        # Create the output dir. STAR-CCM+ runs there and saves its files there.
        self.output_dir.mkdir(parents=True, exist_ok=True)
        self.log_path = self.output_dir / "build.log"
        self.sim_path = self.output_dir / "simulation.sim"

    @staticmethod
    def _read_case_file(case_path: Path) -> dict:
        """Return the [build] table of a case file. It must name the macro."""
        build = load_toml(case_path, "case file", USAGE_HINT).get("build", {})
        if "macro" not in build:
            raise BuildError(f"missing key 'build.macro' in {case_path}. {USAGE_HINT}")
        return build

    @staticmethod
    def _find_macro(case_path: Path, settings: dict) -> Path:
        """Return the macro named in a case file. Its path is relative to the case file."""
        macro = (case_path.parent / settings["macro"]).resolve()
        if not macro.is_file():
            raise BuildError(f"macro not found: {macro} (from {case_path}). {USAGE_HINT}")
        return macro


def load_executable() -> Path:
    """Read the STAR-CCM+ path from config/local.toml and check that it exists."""
    # Read the path from the local config.
    data = load_toml(LOCAL_CONFIG, "local config", SETUP_HINT)
    try:
        executable = Path(data["starccm"]["executable"])
    except (KeyError, TypeError):
        raise BuildError(f"missing key 'starccm.executable' in {LOCAL_CONFIG}. {SETUP_HINT}")

    # The path must point to a real file.
    if not executable.is_file():
        raise BuildError(
            f"STAR-CCM+ executable not found: {executable} (from {LOCAL_CONFIG}). {SETUP_HINT}"
        )
    return executable


def run_build(template: SimulationTemplate) -> int:
    """Run the template's macro. With no licence, run it again as a Power Session."""
    # First try: a normal session.
    returncode = run_starccm(template)

    # No licence: try a Power Session. Its log replaces the log of the first try.
    if returncode != 0 and licence_refused(template):
        print("note: STAR-CCM+ got no licence. Trying a Power Session (-power).", file=sys.stderr)
        returncode = run_starccm(template, power=True)
    return returncode


def run_starccm(template: SimulationTemplate, power: bool = False) -> int:
    """Run the template's macro in STAR-CCM+. Return the exit code."""
    # Build the command. "-power" uses a Power Session licence. "-new" starts an
    # empty simulation, "-batch" runs without a GUI.
    command = [str(load_executable())]
    if power:
        command.append("-power")
    command += ["-new", "-classpath", template.classpath, "-batch", str(template.macro)]

    try:
        with template.log_path.open("w", encoding="utf-8") as log_file:
            # Start STAR-CCM+ in the output directory, with stderr merged into stdout.
            process = subprocess.Popen(
                command,
                cwd=template.output_dir,
                stdout=subprocess.PIPE,
                stderr=subprocess.STDOUT,
                text=True,
                encoding="utf-8",
            )

            # Copy each output line to the console and to the log.
            for line in process.stdout:
                sys.stdout.write(line)
                log_file.write(line)

            # Wait for STAR-CCM+ to finish and return its exit code.
            return process.wait()
    except OSError as exc:
        raise BuildError(f"cannot start STAR-CCM+: {exc}. {SETUP_HINT}") from exc


def licence_refused(template: SimulationTemplate) -> bool:
    """Tell whether the last run stopped because STAR-CCM+ got no licence."""
    log = template.log_path.read_text(encoding="utf-8")
    return "Failed to get all licenses" in log


def check_build(template: SimulationTemplate, returncode: int) -> int:
    """Check the result of the run. Return the exit code for the script."""
    # STAR-CCM+ must exit with code 0.
    if returncode != 0:
        print(
            f"error: STAR-CCM+ exited with code {returncode}; see {template.log_path}. "
            f"{USAGE_HINT}",
            file=sys.stderr,
        )
        return 2

    # The macro must have saved the simulation.
    if not template.sim_path.is_file():
        print(
            f"error: STAR-CCM+ finished but {template.sim_path} is missing; "
            f"see {template.log_path}. {USAGE_HINT}",
            file=sys.stderr,
        )
        return 2

    print(f"Built {template.sim_path}")
    return 0


def parse_args(argv: list[str] | None) -> argparse.Namespace:
    parser = argparse.ArgumentParser(
        description="Build a STAR-CCM+ .sim file from a Java macro or a case TOML file."
    )
    parser.add_argument("input", type=Path, help="Path to a .java macro or a .toml case file.")
    parser.add_argument(
        "--output-dir",
        type=Path,
        default=None,
        help="Where to write simulation.sim and build.log (default: results/<name>).",
    )
    return parser.parse_args(argv)


def main(argv: list[str] | None = None) -> int:
    args = parse_args(argv)

    # Set up the template and run it. A BuildError is a setup problem.
    try:
        template = SimulationTemplate(args.input, args.output_dir)
        returncode = run_build(template)
    except BuildError as exc:
        print(f"error: {exc}", file=sys.stderr)
        return 1

    # Check that the build worked.
    return check_build(template, returncode)


if __name__ == "__main__":
    sys.exit(main())
