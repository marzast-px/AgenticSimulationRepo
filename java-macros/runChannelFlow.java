import star.automation.SimDriverWorkflow;
import star.automation.SimDriverWorkflowManager;
import star.common.Simulation;
import star.common.StarMacro;

// Run macro for the channel-flow demo: it runs the sequence that the build made into the simulation.
public class runChannelFlow extends StarMacro {

    private static final String SEQUENCE = "channel-flow-run";

    public void execute() {
        Simulation sim = getActiveSimulation();

        // Find the sequence by name. It meshes, solves, saves and exports.
        SimDriverWorkflowManager sequences = sim.get(SimDriverWorkflowManager.class);
        SimDriverWorkflow sequence = (SimDriverWorkflow) sequences.hasObject(SEQUENCE);
        if (sequence == null) {
            throw new IllegalArgumentException(
                "no sequence named '" + SEQUENCE + "' in this simulation. Build it first. See README.md, Usage.");
        }

        // Make it the active sequence and run it. The call returns when the sequence ends.
        sequences.setSelectedWorkflow(sequence);
        sequence.execute();
    }
}
