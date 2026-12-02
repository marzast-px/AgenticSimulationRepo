import common.Lookup;
import common.Regions;
import star.common.BoundaryInterface;
import star.common.FullyDevelopedInterface;
import star.common.InterfaceConfigurationOption;
import star.common.Simulation;
import star.flow.FullyDevelopedFlowOption;
import star.flow.FullyDevelopedMassFlowRate;

// Channel region: periodic in x with a fixed mass flow, periodic in z.
public class ChannelFlowRegions extends Regions {

    private static final String X_PAIR = "x-periodic";
    private static final String Z_PAIR = "z-periodic";

    public ChannelFlowRegions() {
        region("channel", "channel-physics");

        // Side 0 is upstream, so the flow runs from x-min to x-max.
        interfaceBetween(X_PAIR, "x-min", "x-max");
        interfaceBetween(Z_PAIR, "z-min", "z-max");
    }

    // Pass 2: set the two periodic pairs.
    @Override
    public void configure(Simulation sim) {
        // Assign the continuum to the region.
        super.configure(sim);

        // The x pair is periodic, with fully developed flow at the mass flow from parameters.
        BoundaryInterface xPair = find(sim, X_PAIR);
        xPair.getTopology().setSelected(InterfaceConfigurationOption.Type.PERIODIC);
        xPair.setInterfaceType(FullyDevelopedInterface.class);
        xPair.getConditions().get(FullyDevelopedFlowOption.class)
            .setSelected(FullyDevelopedFlowOption.Type.MASS_FLOW_RATE);
        xPair.getValues().get(FullyDevelopedMassFlowRate.class)
            .getFullyDevelopedMassFlowRate().setDefinition("${mdot}");

        // The z pair is periodic.
        find(sim, Z_PAIR).getTopology().setSelected(InterfaceConfigurationOption.Type.PERIODIC);
    }

    private BoundaryInterface find(Simulation sim, String name) {
        return (BoundaryInterface) Lookup.byName(sim.getInterfaceManager().getObjects(), "interface", name);
    }
}
