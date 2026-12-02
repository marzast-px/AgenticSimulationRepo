package common;

import engine.Module;
import java.util.ArrayList;
import java.util.List;
import star.base.report.Report;
import star.base.report.ReportMonitor;
import star.common.Simulation;

// Reports, and the monitors made from some of them.
// The case sets what each report measures.
public class Reports implements Module {

    private record ReportSpec(String name, Class<? extends Report> type, boolean hasMonitor) {}

    private final List<ReportSpec> specs = new ArrayList<>();

    // Declare a report: its name and its type.
    protected void report(String name, Class<? extends Report> type) {
        specs.add(new ReportSpec(name, type, false));
    }

    // Declare a report with a monitor. The monitor is named "<report name> Monitor".
    protected void monitoredReport(String name, Class<? extends Report> type) {
        specs.add(new ReportSpec(name, type, true));
    }

    // Pass 1: create each report and each monitor.
    @Override
    public void build(Simulation sim) {
        for (ReportSpec spec : specs) {
            // Create the report.
            Report report = sim.getReportManager().createReport(spec.type());
            report.setPresentationName(spec.name());

            // Create its monitor.
            if (spec.hasMonitor()) {
                ReportMonitor monitor = report.createMonitor();
                monitor.setPresentationName(spec.name() + " Monitor");
            }
        }
    }

    // Pass 2: sets nothing. The case overrides this method to set its values.
    @Override
    public void configure(Simulation sim) {}
}
