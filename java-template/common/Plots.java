package common;

import engine.Module;
import java.util.ArrayList;
import java.util.List;
import star.common.Simulation;
import star.common.StarPlot;

// Plots.
// The case sets what each plot shows.
public class Plots implements Module {

    private record PlotSpec(String name, Class<? extends StarPlot> type) {}

    private final List<PlotSpec> specs = new ArrayList<>();

    // Declare a plot: its name and its type.
    protected void plot(String name, Class<? extends StarPlot> type) {
        specs.add(new PlotSpec(name, type));
    }

    // Pass 1: create each plot, empty.
    @Override
    public void build(Simulation sim) {
        for (PlotSpec spec : specs) {
            StarPlot plot = sim.getPlotManager().createPlot(spec.type());
            plot.setPresentationName(spec.name());
        }
    }

    // Pass 2: sets nothing. The case overrides this method to set its values.
    @Override
    public void configure(Simulation sim) {}
}
