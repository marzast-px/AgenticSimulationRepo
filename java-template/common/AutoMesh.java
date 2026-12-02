package common;

import engine.Module;
import java.util.ArrayList;
import java.util.List;
import star.common.GeometryPart;
import star.common.Simulation;
import star.common.SimulationPartManager;
import star.meshing.AutoMeshOperation;
import star.meshing.MeshOperationManager;
import star.meshing.SurfaceCustomMeshControl;

// One automated mesh operation on one part, with surface controls on named part surfaces.
// The case sets the values of the operation and of its controls.
public class AutoMesh implements Module {

    private record SurfaceControl(String name, List<String> surfaces) {}

    private String name;
    private String partName;
    private List<Class<?>> meshers;
    private final List<SurfaceControl> controls = new ArrayList<>();

    // Declare the operation: its name, its part and its meshers.
    protected void autoMesh(String name, String partName, Class<?>... meshers) {
        this.name = name;
        this.partName = partName;
        this.meshers = List.of(meshers);
    }

    // Declare a surface control on named surfaces of the part.
    protected void surfaceControl(String name, String... surfaceNames) {
        controls.add(new SurfaceControl(name, List.of(surfaceNames)));
    }

    // Pass 1: create the operation and its surface controls.
    @Override
    public void build(Simulation sim) {
        // Create the operation on the part.
        GeometryPart part = Lookup.byName(sim.get(SimulationPartManager.class).getObjects(), "part", partName);
        List<String> mesherNames = meshers.stream().map(Class::getName).toList();
        AutoMeshOperation operation =
            sim.get(MeshOperationManager.class).createAutoMeshOperation(mesherNames, List.of(part));
        operation.setPresentationName(name);

        // Create each surface control on its part surfaces.
        for (SurfaceControl control : controls) {
            SurfaceCustomMeshControl surfaceControl = operation.getCustomMeshControls().createSurfaceControl();
            surfaceControl.setPresentationName(control.name());
            surfaceControl.getGeometryObjects().setQuery(null);
            for (String surface : control.surfaces()) {
                surfaceControl.getGeometryObjects().add(Lookup.byName(part.getPartSurfaces(), "part surface", surface));
            }
        }
    }

    // Pass 2: sets nothing. The case overrides this method to set its values.
    @Override
    public void configure(Simulation sim) {}
}
