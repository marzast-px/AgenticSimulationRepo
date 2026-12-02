package common;

import engine.Module;
import star.base.report.Monitor;
import star.common.MonitorIterationStoppingCriterion;
import star.common.Simulation;

// The stopping criterion that ends the run: one criterion made from a monitor.
// The case sets its values and the step limit.
public class Solver implements Module {

    private String criterionName;
    private String monitorName;

    // Declare the criterion: its name and the monitor it reads.
    protected void stopOnMonitor(String criterionName, String monitorName) {
        this.criterionName = criterionName;
        this.monitorName = monitorName;
    }

    // Pass 1: create the criterion from the monitor.
    @Override
    public void build(Simulation sim) {
        Monitor monitor = Lookup.byName(sim.getMonitorManager().getObjects(), "monitor", monitorName);
        MonitorIterationStoppingCriterion criterion =
            sim.getSolverStoppingCriterionManager().createIterationStoppingCriterion(monitor);
        criterion.setPresentationName(criterionName);
    }

    // Pass 2: sets nothing. The case overrides this method to set its values.
    @Override
    public void configure(Simulation sim) {}
}
