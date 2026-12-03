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

`testing/` is outside these layers. It holds helpers for the test macros in
`tests/`. The code of a case never uses it.

### Testing

Run the tests with [uv](https://docs.astral.sh/uv/). It installs pytest from
[pyproject.toml](pyproject.toml). Without uv, install pytest and run `pytest`.

    uv run pytest                 # all tests, about 45 s
    uv run pytest -m "not smoke"  # no STAR-CCM+ needed, under 1 s
    uv run pytest -m smoke        # smoke tests only

There are two kinds of test:

- **Unit tests** (`tests/test_build.py`) test `scripts/build.py`. They need
  no STAR-CCM+.
- **Smoke tests** (`tests/smoke/<case>/`) build a case, run a small version
  of it, and check the results. They need STAR-CCM+. When STAR-CCM+ is not
  set up, they skip. Run `uv run pytest -rs` to see the reason.

A smoke test checks two things:

- **The setup.** The XML setup of the built `.sim` must equal the committed
  file `setup_reference.xml`. A change to the `.sim` that is not in the
  reference fails the test.
- **The behaviour.** A short run writes facts to `run_facts.json`. The test
  checks them, for example which stopping criterion ended the run, the
  report values, the cell count and the exported files.

The files of the last run are in `results/smoke/<case>/`. They are not
committed.

#### Change the `.sim` on purpose

When a change to the code changes the `.sim`, the setup test fails. It shows
the changed lines. Read them. If the change is what you want, copy the new
setup over the reference. The failure message has the command:

    cp results/smoke/channel_flow_demo/setup.xml tests/smoke/channel_flow_demo/setup_reference.xml

Commit the new reference with the code change. The reviewer then reads the
change to the `.sim` as a diff. A new STAR-CCM+ version can also change the
setup. The reference comes from STAR-CCM+ 2606. After an upgrade, make it
again in the same way.

#### Write a smoke test for your own case

1. Copy the macro and the test from `tests/smoke/channel_flow_demo/` to
   `tests/smoke/<your_case>/`. Do not copy `setup_reference.xml`.
   Give the test file a unique name, for example `test_<your_case>_smoke.py`.
2. In the macro, rename the class with the file. Change the names of the
   parameter, the step limit and the sequence. Change what makes the run
   small.
3. In the test, change the case file, the output folder and the checks.
4. Run `uv run pytest -m smoke`. The setup test fails, because there is no
   reference. Read `setup.xml`. Then make the first reference with the
   command in the failure message.

Keep a smoke test small: about one minute and about 10 000 cells. The
channel-flow demo takes 12 s to build and 35 s to run, with 7 800 cells.
Run a larger case by hand.

The macro and the test use two helpers from
[java-template/testing/](java-template/testing/). `RunFacts` writes the run
facts. `SetupXml` writes the setup XML.
