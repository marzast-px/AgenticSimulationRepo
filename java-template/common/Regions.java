package common;

import engine.Module;
import java.util.ArrayList;
import java.util.List;
import star.common.Boundary;
import star.common.BoundaryInterface;
import star.common.GeometryPart;
import star.common.PhysicsContinuum;
import star.common.Region;
import star.common.Simulation;
import star.common.SimulationPartManager;

// One region made from one part, with interfaces between its boundaries.
// The case sets the values of the interfaces.
public class Regions implements Module {

    private record InterfacePair(String name, String boundary0, String boundary1) {}

    private String partName;
    private String continuumName;
    private final List<InterfacePair> pairs = new ArrayList<>();

    // Declare the region. It takes the name of its part. It uses the named continuum.
    protected void region(String partName, String continuumName) {
        this.partName = partName;
        this.continuumName = continuumName;
    }

    // Declare an interface between two boundaries of the region. Side 0 is the first boundary.
    protected void interfaceBetween(String name, String boundary0, String boundary1) {
        pairs.add(new InterfacePair(name, boundary0, boundary1));
    }

    // Pass 1: create the region from the part, then create the interfaces.
    @Override
    public void build(Simulation sim) {
        // Create the region. It and its boundaries take the names of the part and its surfaces.
        GeometryPart part = Lookup.byName(sim.get(SimulationPartManager.class).getObjects(), "part", partName);
        sim.getRegionManager().newRegionsFromParts(
            List.of(part), "OneRegionPerPart", null, "OneBoundaryPerPartSurface", null, true);
        Region region = Lookup.byName(sim.getRegionManager().getObjects(), "region", partName);

        // Create each interface. STAR-CCM+ adds a number to its name, so set the name again.
        for (InterfacePair pair : pairs) {
            Boundary boundary0 = Lookup.byName(region.getBoundaryManager().getBoundaries(), "boundary", pair.boundary0());
            Boundary boundary1 = Lookup.byName(region.getBoundaryManager().getBoundaries(), "boundary", pair.boundary1());
            BoundaryInterface boundaryInterface =
                sim.getInterfaceManager().createBoundaryInterface(boundary0, boundary1, pair.name());
            boundaryInterface.setPresentationName(pair.name());
        }
    }

    // Pass 2: assign the continuum to the region.
    @Override
    public void configure(Simulation sim) {
        Region region = Lookup.byName(sim.getRegionManager().getObjects(), "region", partName);
        region.setPhysicsContinuum(
            (PhysicsContinuum) Lookup.byName(sim.getContinuumManager().getObjects(), "continuum", continuumName));
    }
}
