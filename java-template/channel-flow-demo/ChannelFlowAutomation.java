import common.Automation;
import common.Lookup;
import java.util.List;
import star.automation.AutomationBlock;
import star.automation.MeshAutomationBlock;
import star.automation.SimDriverWorkflow;
import star.automation.SimDriverWorkflowManager;
import star.common.SaveSimulationAutomationBlock;
import star.common.Simulation;
import star.common.SolvePhysics;

// Channel run sequence: mesh, solve until the stopping criterion, then save.
public class ChannelFlowAutomation extends Automation {

    private static final String SEQUENCE = "channel-flow-run";
    private static final String MESH = "Mesh";
    private static final String RUN = "Run";
    private static final String SAVE = "Save";

    public ChannelFlowAutomation() {
        sequence(SEQUENCE);
        block(MeshAutomationBlock.class, MESH);
        block(SolvePhysics.class, RUN);
        block(SaveSimulationAutomationBlock.class, SAVE);
    }

    // Pass 2: set what the run block solves and what the save block writes.
    @Override
    public void configure(Simulation sim) {
        // The run block solves the channel continuum.
        SolvePhysics run = (SolvePhysics) find(sim, RUN);
        run.getSimulationObjects().setObjects(List.of(
            Lookup.byName(sim.getContinuumManager().getObjects(), "continuum", ChannelFlowContinua.NAME)));

        // The save block writes the solved simulation next to the built one. The built one stays as it is.
        SaveSimulationAutomationBlock save = (SaveSimulationAutomationBlock) find(sim, SAVE);
        save.setBaseFilename("simulation_solved");
    }

    private AutomationBlock find(Simulation sim, String name) {
        SimDriverWorkflow sequence = (SimDriverWorkflow)
            Lookup.byName(sim.get(SimDriverWorkflowManager.class).getObjects(), "sequence", SEQUENCE);
        return Lookup.byName(sequence.getBlocks().getObjects(), "block", name);
    }
}
