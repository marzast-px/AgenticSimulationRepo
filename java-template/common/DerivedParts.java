package common;

import engine.Module;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import star.base.neo.DoubleVector;
import star.base.neo.NamedObject;
import star.common.Simulation;
import star.vis.LinePart;
import star.vis.PlaneSection;

// Derived parts of one region: line probes and plane sections.
// The case sets their positions.
public class DerivedParts implements Module {

    private String regionName;
    private final List<String> lineNames = new ArrayList<>();
    private final List<String> planeNames = new ArrayList<>();

    // Declare the region that the parts are made from.
    protected void region(String regionName) {
        this.regionName = regionName;
    }

    // Declare a line probe: its name.
    protected void line(String name) {
        lineNames.add(name);
    }

    // Declare a plane section: its name.
    protected void plane(String name) {
        planeNames.add(name);
    }

    // Pass 1: create each part on the region.
    @Override
    public void build(Simulation sim) {
        // The parts take their data from the region.
        List<NamedObject> input = Arrays.<NamedObject>asList(
            Lookup.byName(sim.getRegionManager().getObjects(), "region", regionName));

        // Create each line. STAR-CCM+ needs two points, so it gets a unit line. The case sets the real points.
        for (String name : lineNames) {
            LinePart line = sim.getPartManager().createLinePart(
                input, new DoubleVector(new double[] {0, 0, 0}), new DoubleVector(new double[] {1, 0, 0}), 20, null);
            line.setPresentationName(name);
        }

        // Create each plane. STAR-CCM+ needs a normal and an origin, so it gets the z plane at the origin.
        for (String name : planeNames) {
            PlaneSection plane = sim.getPartManager().createImplicitPart(
                input, new DoubleVector(new double[] {0, 0, 1}), new DoubleVector(new double[] {0, 0, 0}),
                0, 1, new DoubleVector(new double[] {0.0}));
            plane.setPresentationName(name);
        }
    }

    // Pass 2: sets nothing. The case overrides this method to set its values.
    @Override
    public void configure(Simulation sim) {}
}
