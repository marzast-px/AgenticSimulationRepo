import common.Lookup;
import common.Reports;
import common.Solver;
import star.common.MonitorIterationStoppingCriterion;
import star.common.MonitorIterationStoppingCriterionAsymptoticType;
import star.common.MonitorIterationStoppingCriterionOption;
import star.common.Simulation;
import star.common.SolverStoppingCriterion;
import star.common.StepStoppingCriterion;

// Channel solver: the run ends when the pressure drop settles, or at the step limit.
public class ChannelFlowSolver extends Solver {

    private static final String CRITERION = "pressure-drop-criterion";
    private static final String MAXIMUM_STEPS = "Maximum Steps";

    public ChannelFlowSolver() {
        stopOnMonitor(CRITERION, Reports.monitorName(ChannelFlowReports.PRESSURE_DROP));
    }

    // Pass 2: set the asymptotic limit and the step limit.
    @Override
    public void configure(Simulation sim) {
        // The run stops when the pressure drop changes by less than 0.1 % over 100 iterations.
        MonitorIterationStoppingCriterion criterion = (MonitorIterationStoppingCriterion) find(sim, CRITERION);
        criterion.getCriterionOption().setSelected(MonitorIterationStoppingCriterionOption.Type.ASYMPTOTIC);
        MonitorIterationStoppingCriterionAsymptoticType asymptotic =
            (MonitorIterationStoppingCriterionAsymptoticType) criterion.getCriterionType();
        asymptotic.setNormalized(true);
        asymptotic.getMaxWidth().setValue(0.001);
        asymptotic.setNumberSamples(100);

        // The step limit ends a run that does not settle.
        ((StepStoppingCriterion) find(sim, MAXIMUM_STEPS)).setMaximumNumberSteps(3000);
    }

    private SolverStoppingCriterion find(Simulation sim, String name) {
        return Lookup.byName(sim.getSolverStoppingCriterionManager().getObjects(), "stopping criterion", name);
    }
}
