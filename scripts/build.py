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

try:
    import tomllib
except ImportError:
    version = f"{sys.version_info.major}.{sys.version_info.minor}"
    sys.exit(f"error: Python 3.11+ is required (found {version}). See README.md, Setup.")

REPO_ROOT = Path(__file__).resolve().parents[1]
LOCAL_CONFIG = REPO_ROOT / "config" / "local.toml"
STARCCM_FLAGS = ["-new", "-batch"]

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
    if not path.is_file():
        raise BuildError(f"{what} not found: {path}. {hint}")
    try:
        with path.open("rb") as handle:
            return tomllib.load(handle)
    except tomllib.TOMLDecodeError as exc:
        raise BuildError(f"{what} is not valid TOML: {path} ({exc}). {hint}") from exc


def resolve_job(input_path: Path, output_dir_arg: Path | None) -> Job:
    """Turn the CLI input into a Job. CLI value beats TOML value beats default."""
    input_path = input_path.resolve()  # relative paths resolve against PWD
    if not input_path.is_file():
        raise BuildError(f"input file not found: {input_path}. {TROUBLESHOOTING_HINT}")

    toml_name = toml_output_dir = None
    suffix = input_path.suffix.lower()
    if suffix == ".java":
        macro = input_path
    elif suffix == ".toml":
        build = load_toml(input_path, "case file", TROUBLESHOOTING_HINT).get("build", {})
        if "macro" not in build:
            raise BuildError(f"missing key 'build.macro' in {input_path}. {TROUBLESHOOTING_HINT}")
        # A macro path in a TOML is relative to the TOML's folder.
        macro = (input_path.parent / build["macro"]).resolve()
        if not macro.is_file():
            raise BuildError(f"macro not found: {macro} (from {input_path}). {TROUBLESHOOTING_HINT}")
        toml_name = build.get("name")
        toml_output_dir = build.get("output_dir")
    else:
        raise BuildError(
            f"input must be a .java macro or a .toml case file, got: {input_path.name}. "
            f"{TROUBLESHOOTING_HINT}"
        )

    name = toml_name or macro.stem
    output_dir = output_dir_arg or toml_output_dir or Path("results") / name
    return Job(macro=macro, output_dir=Path(output_dir).resolve(), name=name)


def load_executable() -> Path:
    """Read the STAR-CCM+ path from config/local.toml and check that it exists."""
    data = load_toml(LOCAL_CONFIG, "local config", SETUP_HINT)
    try:
        executable = Path(data["starccm"]["executable"])
    except (KeyError, TypeError):
        raise BuildError(f"missing key 'starccm.executable' in {LOCAL_CONFIG}. {SETUP_HINT}")
    if not executable.is_file():
        raise BuildError(
            f"STAR-CCM+ executable not found: {executable} (from {LOCAL_CONFIG}). {SETUP_HINT}"
        )
    return executable


def run_starccm(command: list[str], cwd: Path, log_path: Path) -> int:
    """Run STAR-CCM+. Stream its output to the console and to log_path."""
    try:
        with log_path.open("w", encoding="utf-8") as log_file:
            process = subprocess.Popen(
                command,
                cwd=cwd,
                stdout=subprocess.PIPE,
                stderr=subprocess.STDOUT,
                text=True,
                encoding="utf-8",
            )
            for line in process.stdout:
                sys.stdout.write(line)
                log_file.write(line)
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
        help="Where to write the .sim file and build.log (default: results/<name>).",
    )
    return parser.parse_args(argv)


def main(argv: list[str] | None = None) -> int:
    args = parse_args(argv)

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

    if returncode != 0:
        print(
            f"error: STAR-CCM+ exited with code {returncode}; see {log_path}. "
            f"{TROUBLESHOOTING_HINT}",
            file=sys.stderr,
        )
        return 2

    # The macro always saves "simulation.sim". Rename it to the job name.
    produced = job.output_dir / "simulation.sim"
    if not produced.is_file():
        print(
            f"error: STAR-CCM+ finished but {produced} is missing; see {log_path}. "
            f"{TROUBLESHOOTING_HINT}",
            file=sys.stderr,
        )
        return 2
    final_path = job.output_dir / f"{job.name}.sim"
    produced.replace(final_path)

    print(f"Built {final_path}")
    return 0


if __name__ == "__main__":
    sys.exit(main())
