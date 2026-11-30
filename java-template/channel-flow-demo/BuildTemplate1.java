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

        // Save in STAR-CCM+'s working directory. scripts/build.py sets that
        // directory to the output dir and renames this file to <name>.sim.
        sim.saveState("simulation.sim");
    }
}
