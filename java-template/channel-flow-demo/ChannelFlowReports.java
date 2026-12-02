import common.Lookup;
import common.Reports;
import star.base.report.AreaAverageReport;
import star.base.report.ExpressionReport;
import star.base.report.Report;
import star.common.Boundary;
import star.common.Dimensions;
import star.common.FieldFunction;
import star.common.Region;
import star.common.Simulation;
import star.common.Units;
import star.flow.MassFlowReport;

// Channel reports: the mass flow and the pressure drop between the x interface sides.
public class ChannelFlowReports extends Reports {

    private static final String MASS_FLOW = "MassFlow";
    private static final String PRESSURE_X_MIN = "PressureXMin";
    private static final String PRESSURE_X_MAX = "PressureXMax";
    private static final String PRESSURE_DROP = "PressureDrop";

    public ChannelFlowReports() {
        monitoredReport(MASS_FLOW, MassFlowReport.class);
        report(PRESSURE_X_MIN, AreaAverageReport.class);
        report(PRESSURE_X_MAX, AreaAverageReport.class);
        monitoredReport(PRESSURE_DROP, ExpressionReport.class);
    }

    // Pass 2: set where each report measures, and the pressure drop definition.
    @Override
    public void configure(Simulation sim) {
        // Find the two boundaries of the x interface. The flow runs from x-min to x-max.
        Region region = Lookup.byName(sim.getRegionManager().getObjects(), "region", "channel");
        Boundary xMin = Lookup.byName(region.getBoundaryManager().getBoundaries(), "boundary", "x-min [x-periodic]");
        Boundary xMax = Lookup.byName(region.getBoundaryManager().getBoundaries(), "boundary", "x-max [x-periodic]");
        FieldFunction pressure = Lookup.byName(sim.getFieldFunctionManager().getObjects(), "field function", "Pressure");

        // The mass flow is measured on the downstream side, where it is positive.
        MassFlowReport massFlow = (MassFlowReport) find(sim, MASS_FLOW);
        massFlow.getParts().setObjects(xMax);

        // The area-average pressure on each side of the interface.
        AreaAverageReport pressureXMin = (AreaAverageReport) find(sim, PRESSURE_X_MIN);
        pressureXMin.setFieldFunction(pressure);
        pressureXMin.getParts().setObjects(xMin);
        AreaAverageReport pressureXMax = (AreaAverageReport) find(sim, PRESSURE_X_MAX);
        pressureXMax.setFieldFunction(pressure);
        pressureXMax.getParts().setObjects(xMax);

        // The pressure drop is the upstream pressure minus the downstream pressure, in Pa.
        ExpressionReport pressureDrop = (ExpressionReport) find(sim, PRESSURE_DROP);
        pressureDrop.setDefinition("${" + PRESSURE_X_MIN + "} - ${" + PRESSURE_X_MAX + "}");
        pressureDrop.setDimensions(new Dimensions.Builder().pressure(1).build());
        pressureDrop.setUnits((Units) Lookup.byName(sim.getUnitsManager().getObjects(), "unit", "Pa"));
    }

    private Report find(Simulation sim, String name) {
        return Lookup.byName(sim.getReportManager().getObjects(), "report", name);
    }
}
