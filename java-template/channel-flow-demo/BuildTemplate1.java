import engine.Engine;
import star.common.Simulation;
import star.common.StarMacro;

// Entry macro for the channel-flow template.
public class BuildTemplate1 extends StarMacro {

    public void execute() {
        // "-new" on the command line gives this macro a fresh, empty simulation.
        Simulation sim = getActiveSimulation();

        // Set up the case in two passes: build every object, then configure it.
        new Engine(
            new ChannelFlowParameters(),
            new ChannelFlowGeometry(),
            new ChannelFlowContinua(),
            new ChannelFlowRegions(),
            new ChannelFlowMesh(),
            new ChannelFlowReports(),
            new ChannelFlowSolver(),
            new ChannelFlowDerivedParts(),
            new ChannelFlowPlots(),
            new ChannelFlowScenes(),
            new ChannelFlowAutomation()).run(sim);

        // Save in STAR-CCM+'s working directory. scripts/build.py sets that
        // directory to the output dir.
        sim.saveState("simulation.sim");
    }
}
