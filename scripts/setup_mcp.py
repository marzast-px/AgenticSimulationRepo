"""Generate MCP configs for the STAR-CCM+ MCP server.

Writes .vscode/mcp.json (VS Code) and .mcp.json (Claude Code).

Reads the executable path from config/local.toml and derives the MCP
server's install root and version from it, so one path stays the source
of truth for both the build script and the MCP server.

Usage:
    python scripts/setup_mcp.py [mcp_dir]

Standard library only - no third-party dependencies. Run from the repo root.
"""

from __future__ import annotations

import argparse
import json
import sys
import tomllib
from pathlib import Path


class ConfigError(Exception):
    """Raised for anything wrong with a config file - maps to exit code 1."""


def load_executable_path(local_config: Path) -> Path:
    """Read the STAR-CCM+ executable path from config/local.toml."""
    if not local_config.exists():
        raise ConfigError(
            f"{local_config} not found - copy config/local.example.toml first"
        )
    with local_config.open("rb") as handle:
        data = tomllib.load(handle)
    try:
        executable = data["starccm"]["executable"]
    except KeyError as exc:
        raise ConfigError(f"missing 'starccm.executable' in {local_config}") from exc
    return Path(executable)


def derive_install(executable: Path) -> tuple[Path, str]:
    """Derive the MCP install root and version from a starccm+ executable path.

    Expects the layout root/<star-ccm dir>/<version>/STAR-CCM+<version>/star/bin/...
    """
    try:
        version_dir = executable.parents[3]
        product_dir = executable.parents[2]
        root = executable.parents[5]
    except IndexError as exc:
        raise ConfigError(
            f"executable path too short to derive install layout: {executable}"
        ) from exc
    version = version_dir.name
    if product_dir.name != f"STAR-CCM+{version}":
        raise ConfigError(
            f"unexpected install layout for {executable} - "
            "expected root/<dir>/<version>/STAR-CCM+<version>/star/bin/..."
        )
    return root, version


def find_mcp_dir(repo_root: Path) -> Path:
    """Find the Zephyr_MCP_Servers checkout next to this repo."""
    candidate = repo_root.parent / "Zephyr_MCP_Servers"
    if not candidate.is_dir():
        raise ConfigError(
            f"Zephyr_MCP_Servers not found at {candidate} - "
            "clone it next to this repo, or pass mcp_dir"
        )
    return candidate


def build_server(mcp_dir: Path, install_root: Path, version: str) -> dict:
    """Build the starccm server entry shared by both clients."""
    return {
        "command": "uv",
        "args": ["run", "--project", str(mcp_dir), "starccm-mcp"],
        "env": {
            "STARCCM_MCP_INSTALL_ROOTS": str(install_root),
            "STARCCM_MCP_VERSION": version,
        },
    }


def write_json(output_path: Path, config: dict) -> None:
    """Write a config dict to output_path as indented JSON."""
    with output_path.open("w") as handle:
        json.dump(config, handle, indent=4)
        handle.write("\n")


def main() -> int:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument(
        "mcp_dir",
        type=Path,
        nargs="?",
        default=None,
        help="Path to the Zephyr_MCP_Servers checkout (defaults to a sibling directory)",
    )
    args = parser.parse_args()

    repo_root = Path(__file__).resolve().parent.parent
    local_config = repo_root / "config" / "local.toml"
    vscode_path = repo_root / ".vscode" / "mcp.json"
    claude_path = repo_root / ".mcp.json"

    try:
        executable = load_executable_path(local_config)
        install_root, version = derive_install(executable)
        mcp_dir = args.mcp_dir or find_mcp_dir(repo_root)
        server = build_server(mcp_dir, install_root, version)
        write_json(vscode_path, {"servers": {"starccm": server}})
        write_json(claude_path, {"mcpServers": {"starccm": server}})
    except ConfigError as exc:
        print(f"error: {exc}", file=sys.stderr)
        return 1

    print(f"wrote {vscode_path} and {claude_path}")
    print(f"version {version}, install root {install_root}")
    return 0


if __name__ == "__main__":
    sys.exit(main())
