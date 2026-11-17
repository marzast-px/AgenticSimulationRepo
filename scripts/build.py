"""Build a STAR-CCM+ .sim file from a case config, in batch mode.

Usage:
    python scripts/build.py --case java-template/channel-flow-demo/channel_flow_demo.toml [--dry-run]

Standard library only - no third-party dependencies. Run from the repo root.
"""

from __future__ import annotations

import argparse
import subprocess
import sys
import tomllib
from dataclasses import dataclass
from pathlib import Path


class ConfigError(Exception):
    """Raised for anything wrong with a config file - maps to exit code 1."""


# --- STAR-CCM+ command-line flags ---------------------------------------------------
# UNVERIFIED: not checked against `starccm+ -help` or the official documentation -
# no STAR-CCM+ install was available while writing this script. Confirm these on a
# machine with STAR-CCM+ installed before relying on them.
STARCCM_REQUIRED_FLAGS: list[str] = ["-new", "-batch"]
# -------------------------------------------------------------------------------------


@dataclass
class CaseConfig:
    name: str
    macro: Path
    output_dir: Path
    extra_args: list[str]


@dataclass
class LocalConfig:
    executable: Path


def get_required(data: dict, *keys: str, context: str):
    """Walk a nested dict by `keys`, raising ConfigError with a one-line message if absent."""
    node = data
    for key in keys:
        if not isinstance(node, dict) or key not in node:
            dotted = ".".join(keys)
            raise ConfigError(f"missing required key '{dotted}' in {context}")
        node = node[key]
    return node


def load_toml(path: Path, *, context: str) -> dict:
    """Parse a TOML file, turning missing-file and parse errors into ConfigError."""
    if not path.exists():
        raise ConfigError(f"{context} not found: {path}")
    try:
        with path.open("rb") as handle:
            return tomllib.load(handle)
    except tomllib.TOMLDecodeError as exc:
        raise ConfigError(f"{context} at {path} is not valid TOML: {exc}") from exc


def load_case_config(path: Path) -> CaseConfig:
    """Read and validate a case config (e.g. java-template/channel-flow-demo/channel_flow_demo.toml)."""
    context = f"case config {path}"
    data = load_toml(path, context=context)
    name = get_required(data, "template", "name", context=context)
    macro = get_required(data, "build", "macro", context=context)
    output_dir = get_required(data, "build", "output_dir", context=context)
    extra_args = data.get("build", {}).get("extra_args", [])
    return CaseConfig(
        name=name,
        macro=Path(macro),
        output_dir=Path(output_dir),
        extra_args=list(extra_args),
    )


def load_local_config(path: Path) -> LocalConfig:
    """Read and validate the machine-local STAR-CCM+ config (gitignored)."""
    context = f"STAR-CCM+ local config {path}"
    data = load_toml(path, context=context)
    executable = get_required(data, "starccm", "executable", context=context)
    return LocalConfig(executable=Path(executable))


def build_command(executable: Path, macro: Path, extra_args: list[str]) -> list[str]:
    """Assemble the STAR-CCM+ argument list. The only place STAR flags are chosen."""
    return [str(executable), *STARCCM_REQUIRED_FLAGS, str(macro), *extra_args]


def format_command(command: list[str]) -> str:
    """Render a command list for human-readable display (not used for execution)."""
    return " ".join(f'"{part}"' if " " in part else part for part in command)


def run_starccm(command: list[str], cwd: Path, log_path: Path) -> int:
    """Run STAR-CCM+, streaming its output to the console and to log_path at once."""
    with log_path.open("w", encoding="utf-8") as log_file:
        process = subprocess.Popen(
            command,
            cwd=cwd,
            stdout=subprocess.PIPE,
            stderr=subprocess.STDOUT,
            text=True,
            encoding="utf-8",
        )
        assert process.stdout is not None
        for line in process.stdout:
            sys.stdout.write(line)
            log_file.write(line)
        process.wait()
        return process.returncode


def parse_args(argv: list[str] | None) -> argparse.Namespace:
    parser = argparse.ArgumentParser(
        description="Build a STAR-CCM+ .sim file from a case config."
    )
    parser.add_argument(
        "--case", required=True, type=Path, help="Path to the case TOML config."
    )
    parser.add_argument(
        "--local-config",
        type=Path,
        default=Path("config/local.toml"),
        help="Path to the machine-local STAR-CCM+ config (default: config/local.toml).",
    )
    parser.add_argument(
        "--output-dir",
        type=Path,
        default=None,
        help="Override the case's build.output_dir.",
    )
    parser.add_argument(
        "--dry-run",
        action="store_true",
        help="Print the STAR-CCM+ command without running it.",
    )
    parser.add_argument(
        "-v", "--verbose", action="store_true", help="Print the STAR-CCM+ command before running it."
    )
    return parser.parse_args(argv)


def main(argv: list[str] | None = None) -> int:
    args = parse_args(argv)

    # Validate both config files before touching the filesystem or STAR-CCM+.
    try:
        case = load_case_config(args.case)
        local = load_local_config(args.local_config)
        macro_path = case.macro.resolve()
        if not macro_path.exists():
            raise ConfigError(f"macro not found: {macro_path} (from {args.case})")
    except ConfigError as exc:
        print(f"error: {exc}", file=sys.stderr)
        return 1

    output_dir = (args.output_dir or case.output_dir).resolve()
    command = build_command(local.executable, macro_path, case.extra_args)

    if args.verbose or args.dry_run:
        print(format_command(command))

    if args.dry_run:
        return 0

    # Everything from here on touches the filesystem or runs STAR-CCM+.
    output_dir.mkdir(parents=True, exist_ok=True)
    log_path = output_dir / "build.log"

    try:
        returncode = run_starccm(command, output_dir, log_path)
    except FileNotFoundError:
        print(
            f"error: STAR-CCM+ executable not found: {local.executable} "
            f"(check {args.local_config})",
            file=sys.stderr,
        )
        return 1

    if returncode != 0:
        print(f"error: STAR-CCM+ exited with code {returncode}; see {log_path}", file=sys.stderr)
        return 2

    # The stub macro always saves "simulation.sim" in its working directory;
    # rename it here to the case name so each case produces a distinct file.
    produced = output_dir / "simulation.sim"
    if not produced.exists():
        print(f"error: expected simulation file not found: {produced}", file=sys.stderr)
        return 2
    final_path = output_dir / f"{case.name}.sim"
    produced.replace(final_path)

    print(f"Built {final_path}")
    return 0


if __name__ == "__main__":
    sys.exit(main())
