# channel-flow-demo (phase 1)

A minimal, public-safe STAR-CCM+ template demonstrating "simulation as code":
the Java macro and the Python build script are the source of truth; the
`.sim` file is a rebuildable build product and is never committed.

This is **phase 1 only**: a cross-platform build script and a stub macro. No
engine, scenarios, add-ons or telemetry exist yet - see
[Sample Repository Set-up Channel Flow Demo.md](Sample%20Repository%20Set-up%20Channel%20Flow%20Demo.md)
for the full plan.

## Setup

### Prerequisites

- Python 3.11+. Alternatively, you can use [uv](https://docs.astral.sh/uv/) for newer version of python e.g.:

      uv run --python 3.12 python scripts/build.py java-template/channel-flow-demo/channel_flow_demo.toml

- A local STAR-CCM+ install.
  - **Windows**: typical path looks like
    `C:\Program Files\Siemens\<version>\STAR-CCM+<version>\star\bin\starccm+.exe`.
  - **Linux**: typical path looks like
    `/opt/siemens/<version>/STAR-CCM+<version>/star/bin/starccm+`.

### Initial configuration

After cloning this repo:

1. Set local configuration:
  - copy [`config/local.example.toml`](config/local.example.toml) to
   `config/local.toml`.
  - Set `starccm.executable` in `config/local.toml` to the STAR-CCM+ path
   on your machine 

2. Update your local VS Code settings. *(Provisional - revisit once sample
   `.vscode` settings are added to the repo.)*

#### STAR-CCM+ MCP server 

An MCP server gives an AI agent live access to the STAR-CCM+ user guide,
Java API docs, and macro compile-checking. It lives in [Zephyr_MCP_Servers](https://github.com/PhysicsXLtd/Zephyr_MCP_Servers)

Setup on a new machine:

1. Clone the repo next to this one, then run `uv sync` inside it.
2. Index a local STAR-CCM+ install (adjust the install root and version
   for your machine):

       STARCCM_MCP_INSTALL_ROOTS=/mnt/storage01/applications/Siemens \
         uv run starccm-mcp-index all --version 21.04.007

3. Generate the MCP configs from your `config/local.toml`:

       python scripts/setup_mcp.py

   This writes `.vscode/mcp.json` (VS Code) and `.mcp.json` (Claude Code).
   Both files are gitignored.

4. Start the server:
   - VS Code: start it from the MCP panel.
   - Claude Code: restart the session, then approve the `starccm` server
     (or run `/mcp`).

## Usage

Build with options on the command line:

    python scripts/build.py java-template/channel-flow-demo/BuildTemplate1.java --output-dir results/demo

This runs one macro directly. You set the options on the command line.

Build from a case file:

    python scripts/build.py java-template/channel-flow-demo/channel_flow_demo.toml

This reads the macro and the options from a TOML file. CLI options still
override it. See the docstring in [scripts/build.py](scripts/build.py) for
the details.

If STAR-CCM+ gets no licence, the script runs it again as a Power Session
(`-power`).

Run macros live in [java-macros/](java-macros/).

## Development

Placeholder - guidance on using this template as a starting point for your
own simulation-as-code setup will go here.

### Layers

Java code lives in [java-template/](java-template/), in three layers:

- `<case>/`: one folder per case. It holds the entry macro, the case
  modules and the case values.
- `common/`: modules that any case can reuse.
- `engine/`: runs the modules in two passes. First every `build`, then
  every `configure`.

A case uses `common/` and `engine/`. Those two never use a case. Generic
modules live in `common/`. Case-specific settings stay in the case folder.