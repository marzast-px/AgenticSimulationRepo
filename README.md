# channel-flow-demo (phase 1)

A minimal, public-safe STAR-CCM+ template demonstrating "simulation as code":
the Java macro and the Python build script are the source of truth; the
`.sim` file is a rebuildable build product and is never committed.

This is **phase 1 only**: a cross-platform build script and a stub macro. No
engine, scenarios, add-ons or telemetry exist yet - see
[Sample Repository Set-up Channel Flow Demo.md](Sample%20Repository%20Set-up%20Channel%20Flow%20Demo.md)
for the full plan.

## Prerequisites

- Python 3.11 or later (standard library only - nothing to `pip install`).
- A local STAR-CCM+ install.
  - **Windows**: typical path looks like
    `C:\Program Files\Siemens\<version>\STAR-CCM+<version>\star\bin\starccm+.exe`.
  - **Linux**: typical path looks like
    `/opt/siemens/<version>/STAR-CCM+<version>/star/bin/starccm+`.
- Copy [`config/local.example.toml`](config/local.example.toml) to
  `config/local.toml` and set `starccm.executable` to your actual path.
  `config/local.toml` is gitignored; it is never committed.

## Build

    python scripts/build.py --case config/channel_baseline.toml

Add `--dry-run` to print the STAR-CCM+ command without running it - this
works even with no STAR-CCM+ installed, so it's a quick way to check your
config.

A successful build writes `results/channel_baseline/channel_baseline.sim`
and `results/channel_baseline/build.log`.

## Test

    python -m unittest

The unit tests mock STAR-CCM+ entirely; they do not need an install.

## Troubleshooting

| Symptom | Likely cause |
| --- | --- |
| `STAR-CCM+ local config ... not found` | You haven't copied `config/local.example.toml` to `config/local.toml` yet. |
| `STAR-CCM+ executable not found` | `starccm.executable` in `config/local.toml` is wrong, or STAR-CCM+ isn't installed at that path. |
| `missing required key '...'` | `config/channel_baseline.toml` or `config/local.toml` is missing a field - the message names which one. |
| `macro not found` | `build.macro` in the case config doesn't point at a real file. |
| Build exits non-zero with no obvious STAR error | Check `results/<case>/build.log` for the full STAR-CCM+ output. |
