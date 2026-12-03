import common.Lookup;
import star.automation.SimDriverWorkflow;
import star.automation.SimDriverWorkflowManager;
import star.common.GlobalParameterManager;
import star.common.ScalarGlobalParameter;
import star.common.Simulation;
import star.common.StarMacro;
import star.common.StepStoppingCriterion;
import testing.RunFacts;
import testing.SetupXml;

// Smoke run of the channel-flow demo, on the built simulation. A coarse mesh and a
// lower step limit keep the run short. The case code is not changed.
public class SmokeChannelFlow extends StarMacro {

    // Names from the case. The case folder is not on the classpath of this macro.
    private static final String BASE_SIZE = "baseSize";
    private static final String STEP_LIMIT = "Maximum Steps";
    private static final String SEQUENCE = "channel-flow-run";

    public void execute() {
        Simulation sim = getActiveSimulation();

        // Write the setup as it was built, before this macro changes it.
        SetupXml.write(sim, "setup.xml");

        // Make the mesh coarser: 10 cells over the channel height instead of 20.
        ScalarGlobalParameter baseSize = (ScalarGlobalParameter) Lookup.byName(
            sim.get(GlobalParameterManager.class).getObjects(), "parameter", BASE_SIZE);
        baseSize.getQuantity().setDefinition("${H} / 10");

        // Lower the step limit. A run that does not settle ends early.
        StepStoppingCriterion stepLimit = (StepStoppingCriterion) Lookup.byName(
            sim.getSolverStoppingCriterionManager().getObjects(), "stopping criterion", STEP_LIMIT);
        stepLimit.setMaximumNumberSteps(1000);

        // Run the sequence: mesh, solve, save and export.
        SimDriverWorkflowManager sequences = sim.get(SimDriverWorkflowManager.class);
        SimDriverWorkflow sequence = (SimDriverWorkflow) Lookup.byName(sequences.getObjects(), "sequence", SEQUENCE);
        sequences.setSelectedWorkflow(sequence);
        sequence.execute();

        // Write what the run did. The Python test reads this file.
        RunFacts.write(sim, "run_facts.json");
    }
}
