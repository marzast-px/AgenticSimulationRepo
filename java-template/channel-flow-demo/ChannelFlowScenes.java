import common.Lookup;
import common.Scenes;
import star.common.Boundary;
import star.common.FieldFunction;
import star.common.Part;
import star.common.Region;
import star.common.Simulation;
import star.vis.PartColorMode;
import star.vis.PartDisplayer;
import star.vis.ScalarDisplayer;
import star.vis.Scene;
import star.vis.VectorDisplayer;

// Channel scene: pressure and velocity vectors on the mid-span plane, and the two walls.
public class ChannelFlowScenes extends Scenes {

    static final String MID_SPAN_SCENE = "mid-span-scene";
    private static final String PRESSURE = "pressure";
    private static final String VELOCITY = "velocity";
    private static final String WALLS = "walls";

    public ChannelFlowScenes() {
        scene(MID_SPAN_SCENE);
        scalarDisplayer(MID_SPAN_SCENE, PRESSURE);
        vectorDisplayer(MID_SPAN_SCENE, VELOCITY);
        partDisplayer(MID_SPAN_SCENE, WALLS);
    }

    // Pass 2: set what each displayer shows.
    @Override
    public void configure(Simulation sim) {
        // Find the scene, the plane, the two walls and the fields.
        Scene scene = (Scene) Lookup.byName(sim.getSceneManager().getObjects(), "scene", MID_SPAN_SCENE);
        Part plane = Lookup.byName(sim.getPartManager().getObjects(), "derived part", ChannelFlowDerivedParts.MID_SPAN);
        Region region = Lookup.byName(sim.getRegionManager().getObjects(), "region", "channel");
        Boundary wallBottom = Lookup.byName(region.getBoundaryManager().getBoundaries(), "boundary", "wall-bottom");
        Boundary wallTop = Lookup.byName(region.getBoundaryManager().getBoundaries(), "boundary", "wall-top");
        FieldFunction pressure = Lookup.byName(sim.getFieldFunctionManager().getObjects(), "field function", "Pressure");
        FieldFunction velocity = Lookup.byName(sim.getFieldFunctionManager().getObjects(), "field function", "Velocity");

        // Pressure on the plane.
        ScalarDisplayer pressureDisplayer = (ScalarDisplayer)
            Lookup.byName(scene.getDisplayerManager().getObjects(), "displayer", PRESSURE);
        pressureDisplayer.getInputParts().setObjects(plane);
        pressureDisplayer.getScalarDisplayQuantity().setFieldFunction(pressure);

        // Velocity vectors on the plane.
        VectorDisplayer velocityDisplayer = (VectorDisplayer)
            Lookup.byName(scene.getDisplayerManager().getObjects(), "displayer", VELOCITY);
        velocityDisplayer.getInputParts().setObjects(plane);
        velocityDisplayer.getVectorDisplayQuantity().setFieldFunction(velocity);

        // The two walls as solid surfaces, in one colour.
        PartDisplayer wallsDisplayer = (PartDisplayer)
            Lookup.byName(scene.getDisplayerManager().getObjects(), "displayer", WALLS);
        wallsDisplayer.getInputParts().setObjects(wallBottom, wallTop);
        wallsDisplayer.setSurface(true);
        wallsDisplayer.setOutline(false);
        wallsDisplayer.setColorMode(PartColorMode.CONSTANT);

        // Fit the view to what the scene shows.
        scene.resetCamera();
    }
}
