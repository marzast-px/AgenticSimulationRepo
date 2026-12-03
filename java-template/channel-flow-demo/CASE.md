# Case: fully developed turbulent channel flow

A small but complete STAR-CCM+ case. It is the test case for the template.

## Physical problem
Steady, incompressible, turbulent flow between two parallel flat walls, far
from any inlet. The flow is fully developed: it does not change along the
channel. A fixed mass flow drives the flow through a streamwise periodic
pair.

| Item | Value |
|---|---|
| Domain | Box. Height H = 0.1 m (y, wall-normal). Length Lx = 3H (x, streamwise). Span W = H (z). |
| Walls | y = 0 and y = H. No-slip, smooth. |
| Streamwise (x) | Periodic pair. Fully developed flow, fixed mass flow `mdot`. STAR-CCM+ computes the pressure jump. |
| Spanwise (z) | Periodic pair. |
| Fluid | Constant density rho = 1.2 kg/m^3. mu derived from Re: mu = rho * U_b * H / Re = 3.6e-4 Pa-s. |
| Flow | Bulk velocity U_b = 30 m/s along x. Re_b = 10 000, based on the full height H. |
| Mass flow | mdot = rho * U_b * H * W = 0.36 kg/s. |
| Physics | Steady, segregated flow, constant density. Realizable k-epsilon, Two-Layer, All y+ wall treatment. |
| Mesh | Trimmed cells of 5 mm. Ten prism layers on both walls, a stack 10 mm thick (stretching 1.3). About 43 k cells. |
| Stopping | The pressure drop settles (asymptotic limit on its monitor), or the step limit is reached. |

## Outputs
- **Mass flow monitor** on the downstream side of the x periodic interface
  (`x-max`). It must equal 0.36 kg/s. It is a check, not a result.
- **Pressure drop monitor**: the area-average pressure on `x-min` minus that
  on `x-max`, in Pa. This is the main result. The solver stops on it.
- **XY plot** `velocity-profile`: x-velocity against y, on the line
  `profile-line` across the channel at mid-length and mid-span. The run
  exports it as a PNG file.
- **Scene** `mid-span-scene`: plane `mid-span` (z = W/2). Pressure, velocity
  vectors, and the two walls as solid surfaces. The run exports it as a PNG
  file.

## Sanity check
Dean's correlation: Cf = 0.073 Re_b^-0.25 = 0.0073 at Re_b = 10 000.

- Wall shear stress: tau_w = Cf * 0.5 * rho * U_b^2 = 3.94 Pa.
- Force balance: dp/dx = 2 * tau_w / H = 78.8 Pa/m.
- Expected pressure drop over Lx = 0.3 m: about 23.7 Pa.

Pass band: +-10 %. This is a plausibility check, not validation. *To confirm:*
the correlation's Reynolds-number range.

## How to run
Build the `.sim`, then run the macro on it. The macro runs the sequence
`channel-flow-run`. The sequence meshes, solves until the pressure drop
settles, saves, and exports the scene and the plot:

    python scripts/build.py java-template/channel-flow-demo/channel_flow_demo.toml
    starccm+ -batch java-macros/runChannelFlow.java results/channel_flow_demo/simulation.sim

The solved simulation is `results/channel_flow_demo/simulation_solved.sim`.
The two PNG files are next to it: `channel_flow_mid-span-scene.png` and
`channel_flow_velocity-profile.png`.
The built `simulation.sim` does not change, so you can run it again. If
STAR-CCM+ gets no licence, add `-power` to the `starccm+` command.

## Modules
The engine runs them in this order. `build` creates objects. `configure` sets
values and links objects by name.

| # | Module | In `common/` (generic) | In this case (specific) |
|---|---|---|---|
| 1 | Parameters | Table API (exists) | Values: Re, U, H, Lx, W, rho, mu, mdot, mesh size |
| 2 | Geometry | Block part with named faces | Sizes from parameters, face names |
| 3 | Continua | Creates the continuum, enables the listed models | Model list; properties from parameters |
| 4 | Regions | Region from a part, interfaces between named boundaries | Both periodic pairs; fully developed flow with `mdot` |
| 5 | Mesh | Automated mesh operation, surface controls | Base size, prism layers, no prism layers on the periodic faces |
| 6 | Reports | Reports and monitors | Mass flow on `x-max`. Pressure drop between the two x interface sides. |
| 7 | Solver | Stopping criterion from a monitor | Asymptotic limit on the pressure drop. Step limit. |
| 8 | Derived parts | Line probe, plane section | Positions |
| 9 | Plots | XY plot | Velocity profile on the line |
| 10 | Scenes | Scalar, vector and solid-surface displayers | Mid-span plane, walls |
| 11 | Automation | Sequence of blocks, in order | Mesh, Run (solves the channel continuum), Save (`simulation_solved`), Export (PNG of the scene and the plot) |

Modules find each other's objects by name in the STAR-CCM+ tree. The case
declares the names. Common modules receive them as strings.

## Delivery
- **F1, case setup:** Parameters additions, Geometry, Continua, Regions, Mesh.
- **F2, solve and measure:** Solver, Reports, Automation. Gate: the case
  solves, mass flow = 0.36 kg/s, pressure drop within +-10 % of 23.7 Pa.
- **F3, post-processing:** Derived parts, XY plot, scene.
