import common.Lookup;
import common.Plots;
import java.util.List;
import star.base.neo.ClientServerObject;
import star.common.AxisTypeMode;
import star.common.Cartesian2DPlot;
import star.common.FieldFunction;
import star.common.Part;
import star.common.PartAxisType;
import star.common.PartGroupDataSet;
import star.common.Simulation;

// Channel plots: the x-velocity profile across the channel.
public class ChannelFlowPlots extends Plots {

    static final String VELOCITY_PROFILE = "velocity-profile";

    public ChannelFlowPlots() {
        plot(VELOCITY_PROFILE, Cartesian2DPlot.class);
    }

    // Pass 2: plot the x-velocity (component 0) against y, on the line across the channel.
    @Override
    public void configure(Simulation sim) {
        // Find the plot, the line and the velocity.
        Cartesian2DPlot plot = (Cartesian2DPlot)
            Lookup.byName(sim.getPlotManager().getObjects(), "plot", VELOCITY_PROFILE);
        Part line = Lookup.byName(sim.getPartManager().getObjects(), "derived part", ChannelFlowDerivedParts.PROFILE_LINE);
        FieldFunction velocity = Lookup.byName(sim.getFieldFunctionManager().getObjects(), "field function", "Velocity");

        // Add the data series of the line. The plot has no other series.
        plot.setup(List.<ClientServerObject>of(line), List.<ClientServerObject>of(), false);
        PartGroupDataSet series = (PartGroupDataSet) plot.getDataSetCollection().get(0);

        // The bottom axis is the y direction.
        PartAxisType bottom = Lookup.byName(series.getAxisTypeManager().getObjects(), "axis", "Bottom Axis Data");
        bottom.setMode(AxisTypeMode.DIRECTION);
        bottom.getDirectionVector().setComponents(0.0, 1.0, 0.0);

        // The left axis is the x velocity.
        PartAxisType left = Lookup.byName(series.getAxisTypeManager().getObjects(), "axis", "Left Axis Data");
        left.setMode(AxisTypeMode.SCALAR);
        left.getScalarFunction().setFieldFunction(velocity.getComponentFunction(0));
    }
}
