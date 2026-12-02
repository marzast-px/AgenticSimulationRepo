import static common.BlockGeometry.Face.*;

import common.BlockGeometry;

// Channel box: Lx along x, H along y (wall-normal), W along z.
public class ChannelFlowGeometry extends BlockGeometry {

    public ChannelFlowGeometry() {
        block("channel", "[0, 0, 0]", "[${Lx}, ${H}, ${W}]");
        face(MIN_X, "x-min");        face(MAX_X, "x-max");
        face(MIN_Y, "wall-bottom");  face(MAX_Y, "wall-top");
        face(MIN_Z, "z-min");        face(MAX_Z, "z-max");
    }
}
