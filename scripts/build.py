"""Build a STAR-CCM+ .sim file from a Java macro or a case TOML file.

Usage:
    python scripts/build.py <macro.java | case.toml> [--output-dir DIR]

Standard library only. Run it from any directory.
"""

from __future__ import annotations

import argparse
import subprocess
import sys
from dataclasses import dataclass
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

# STAR-CCM+ starts a new simulation and runs without a GUI.
STARCCM_FLAGS = ["-new", "-batch"]

# Every error ends with one of these.
SETUP_HINT = "See README.md, Setup."
TROUBLESHOOTING_HINT = "See README.md, Troubleshooting."


class BuildError(Exception):
    """A problem the user can fix. The message is one line and points to the README."""


@dataclass
class Job:
    macro: Path
    output_dir: Path
    name: str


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


def resolve_job(input_path: Path, output_dir_arg: Path | None) -> Job:
    """Turn the CLI input into a Job. CLI value beats TOML value beats default."""
    # Relative CLI paths resolve against the current directory.
    input_path = input_path.resolve()
    if not input_path.is_file():
        raise BuildError(f"input file not found: {input_path}. {TROUBLESHOOTING_HINT}")

    # Read the settings. The file suffix decides where they come from.
    toml_name = toml_output_dir = None
    suffix = input_path.suffix.lower()
    if suffix == ".java":
        # A macro: use it as it is.
        macro = input_path
    elif suffix == ".toml":
        # A case file: it must name the macro.
        build = load_toml(input_path, "case file", TROUBLESHOOTING_HINT).get("build", {})
        if "macro" not in build:
            raise BuildError(f"missing key 'build.macro' in {input_path}. {TROUBLESHOOTING_HINT}")

        # A macro path in a TOML is relative to the TOML's folder.
        macro = (input_path.parent / build["macro"]).resolve()
        if not macro.is_file():
            raise BuildError(f"macro not found: {macro} (from {input_path}). {TROUBLESHOOTING_HINT}")

        # The other keys are optional.
        toml_name = build.get("name")
        toml_output_dir = build.get("output_dir")
    else:
        raise BuildError(
            f"input must be a .java macro or a .toml case file, got: {input_path.name}. "
            f"{TROUBLESHOOTING_HINT}"
        )

    # Pick the final values: CLI, then TOML, then default.
    name = toml_name or macro.stem
    output_dir = output_dir_arg or toml_output_dir or Path("results") / name
    return Job(macro=macro, output_dir=Path(output_dir).resolve(), name=name)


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


def run_starccm(command: list[str], cwd: Path, log_path: Path) -> int:
    """Run STAR-CCM+. Stream its output to the console and to log_path."""
    try:
        with log_path.open("w", encoding="utf-8") as log_file:
            # Start STAR-CCM+ in the output directory, with stderr merged into stdout.
            process = subprocess.Popen(
                command,
                cwd=cwd,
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

    # Check the setup, then run STAR-CCM+. Any BuildError is a setup problem.
    try:
        job = resolve_job(args.input, args.output_dir)
        executable = load_executable()
        job.output_dir.mkdir(parents=True, exist_ok=True)
        log_path = job.output_dir / "build.log"
        command = [str(executable), *STARCCM_FLAGS, str(job.macro)]
        returncode = run_starccm(command, job.output_dir, log_path)
    except BuildError as exc:
        print(f"error: {exc}", file=sys.stderr)
        return 1

    # STAR-CCM+ must exit with code 0.
    if returncode != 0:
        print(
            f"error: STAR-CCM+ exited with code {returncode}; see {log_path}. "
            f"{TROUBLESHOOTING_HINT}",
            file=sys.stderr,
        )
        return 2

    # The macro must have saved the simulation.
    sim_path = job.output_dir / "simulation.sim"
    if not sim_path.is_file():
        print(
            f"error: STAR-CCM+ finished but {sim_path} is missing; see {log_path}. "
            f"{TROUBLESHOOTING_HINT}",
            file=sys.stderr,
        )
        return 2

    print(f"Built {sim_path}")
    return 0


if __name__ == "__main__":
    sys.exit(main())
