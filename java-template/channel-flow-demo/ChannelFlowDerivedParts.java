import common.DerivedParts;
import common.Lookup;
import star.common.Part;
import star.common.Simulation;
import star.vis.LinePart;
import star.vis.PlaneSection;

// Channel derived parts: a line across the channel and a plane at mid-span.
public class ChannelFlowDerivedParts extends DerivedParts {

    static final String PROFILE_LINE = "profile-line";
    static final String MID_SPAN = "mid-span";

    public ChannelFlowDerivedParts() {
        region("channel");
        line(PROFILE_LINE);
        plane(MID_SPAN);
    }

    // Pass 2: set the positions from the parameters.
    @Override
    public void configure(Simulation sim) {
        // The line runs across the channel (y) at mid-length and mid-span.
        LinePart line = (LinePart) find(sim, PROFILE_LINE);
        line.getPoint1Coordinate().setDefinition("[${Lx} / 2, 0, ${W} / 2]");
        line.getPoint2Coordinate().setDefinition("[${Lx} / 2, ${H}, ${W} / 2]");
        line.setResolution(100);

        // The plane is normal to z, at mid-span.
        PlaneSection plane = (PlaneSection) find(sim, MID_SPAN);
        plane.getOrientationCoordinate().setDefinition("[0, 0, 1]");
        plane.getOriginCoordinate().setDefinition("[0, 0, ${W} / 2]");
    }

    private Part find(Simulation sim, String name) {
        return Lookup.byName(sim.getPartManager().getObjects(), "derived part", name);
    }
}
