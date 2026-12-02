package common;

import engine.Module;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import star.common.PartSurface;
import star.common.Simulation;
import star.common.SimulationPartManager;
import star.meshing.MeshPartFactory;
import star.meshing.SimpleBlockPart;

// One block part, sized by expressions, with a name for each of its six faces.
public class BlockGeometry implements Module {

    // The six faces of the block. Each one maps to its STAR-CCM+ patch number.
    public enum Face {
        MIN_X, MAX_X, MIN_Y, MAX_Y, MIN_Z, MAX_Z;

        int patch(SimpleBlockPart block) {
            return switch (this) {
                case MIN_X -> block.getMinXFace();
                case MAX_X -> block.getMaxXFace();
                case MIN_Y -> block.getMinYFace();
                case MAX_Y -> block.getMaxYFace();
                case MIN_Z -> block.getMinZFace();
                case MAX_Z -> block.getMaxZFace();
            };
        }
    }

    private String partName;
    private String corner1;
    private String corner2;
    private final Map<Face, String> faceNames = new EnumMap<>(Face.class);

    // Set in the build pass.
    private SimpleBlockPart block;

    // Declare the part: its name and its two corners as vector expressions, e.g. "[${Lx}, ${H}, ${W}]".
    protected void block(String partName, String corner1, String corner2) {
        this.partName = partName;
        this.corner1 = corner1;
        this.corner2 = corner2;
    }

    // Declare the name of one face. A case names all six.
    protected void face(Face face, String name) {
        faceNames.put(face, name);
    }

    // Pass 1: create the part and split its surface into one named surface per face.
    @Override
    public void build(Simulation sim) {
        // Stop early when a face has no name.
        checkAllFacesNamed();

        // Create the part. It has no surface until it is rebuilt.
        block = sim.get(MeshPartFactory.class).createNewBlockPart(sim.get(SimulationPartManager.class));
        block.setPresentationName(partName);
        block.rebuildSimpleShapePart();

        // Split off every face but the last. The last face stays in the first surface.
        PartSurface rest = block.getPartSurfaceManager().getObjects().iterator().next();
        for (Face face : Face.values()) {
            if (face == Face.MAX_Z) continue;
            block.splitPartSurfaceByPatch(rest, List.of(face.patch(block)), faceNames.get(face));
        }
        rest.setPresentationName(faceNames.get(Face.MAX_Z));
    }

    // Pass 2: set the two corners.
    @Override
    public void configure(Simulation sim) {
        block.getCorner1().setDefinition(corner1);
        block.getCorner2().setDefinition(corner2);
    }

    private void checkAllFacesNamed() {
        EnumSet<Face> missing = EnumSet.allOf(Face.class);
        missing.removeAll(faceNames.keySet());
        if (!missing.isEmpty()) {
            throw new IllegalArgumentException("block '" + partName + "' has no name for faces: " + missing);
        }
    }
}
