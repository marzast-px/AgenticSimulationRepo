import common.AutoMesh;
import common.Lookup;
import star.common.Simulation;
import star.meshing.AutoMeshOperation;
import star.meshing.BaseSize;
import star.meshing.MaximumCellSize;
import star.meshing.MeshOperationManager;
import star.meshing.SurfaceCustomMeshControl;
import star.prismmesher.NumPrismLayers;
import star.prismmesher.PartsCustomPrismsOption;
import star.prismmesher.PartsCustomizePrismMesh;
import star.prismmesher.PrismAutoMesher;
import star.prismmesher.PrismLayerStretching;
import star.prismmesher.PrismThickness;
import star.resurfacer.ResurfacerAutoMesher;
import star.trimmer.TrimmerAutoMesher;

// Channel mesh: trimmed cells of the base size, prism layers on the two walls.
public class ChannelFlowMesh extends AutoMesh {

    private static final String NAME = "channel-mesh";
    private static final String PERIODIC_FACES = "periodic-faces";

    public ChannelFlowMesh() {
        autoMesh(NAME, "channel", ResurfacerAutoMesher.class, TrimmerAutoMesher.class, PrismAutoMesher.class);
        surfaceControl(PERIODIC_FACES, "x-min", "x-max", "z-min", "z-max");
    }

    // Pass 2: set the cell sizes, the prism layers and the periodic faces.
    @Override
    public void configure(Simulation sim) {
        AutoMeshOperation mesh = (AutoMeshOperation)
            Lookup.byName(sim.get(MeshOperationManager.class).getObjects(), "mesh operation", NAME);

        // Cells: the base size from parameters. The core cells stay at the base size.
        mesh.getDefaultValues().get(BaseSize.class).setDefinition("${baseSize}");
        mesh.getDefaultValues().get(MaximumCellSize.class).setRelativeSize(100.0);

        // Prism layers: ten layers on the walls. The stack is 200 % of the base size thick,
        // so its last layer is close to the size of the core cells.
        mesh.getDefaultValues().get(NumPrismLayers.class).setNumLayers(10);
        mesh.getDefaultValues().get(PrismThickness.class).setRelativeSize(200.0);
        mesh.getDefaultValues().get(PrismLayerStretching.class).setStretching(1.3);

        // No prism layers on the periodic faces.
        SurfaceCustomMeshControl periodicFaces = (SurfaceCustomMeshControl)
            Lookup.byName(mesh.getCustomMeshControls().getObjects(), "surface control", PERIODIC_FACES);
        periodicFaces.getCustomConditions().get(PartsCustomizePrismMesh.class).getCustomPrismOptions()
            .setSelected(PartsCustomPrismsOption.Type.DISABLE);
    }
}
