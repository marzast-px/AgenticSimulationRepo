// UNVERIFIED: the StarMacro base class, execute() entry point, getActiveSimulation(),
// and saveState() signature below follow the common STAR-CCM+ recorded-macro pattern,
// but have not been checked against an install or the official API docs. Confirm on
// first real run and adjust if STAR-CCM+ rejects any of these calls.
import star.common.Simulation;
import star.common.StarMacro;

// Minimal stub: proves the build pipeline end-to-end by saving an empty simulation.
// Replace with the real scenario/engine entry point in a later phase.
public class BuildTemplate1 extends StarMacro {

    public void execute() {
        // "-new" on the command line gives this macro a fresh, empty simulation.
        Simulation sim = getActiveSimulation();

        // Confirm in the STAR output that this macro, not a hand edit, built the file.
        sim.println("BuildTemplate1: stub macro building channel-flow-demo template.");

        // Save relative to STAR-CCM+'s working directory; scripts/build.py sets that
        // directory to the case's output_dir and renames this file to <name>.sim.
        sim.saveState("simulation.sim");
    }
}
