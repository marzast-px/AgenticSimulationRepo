import common.Parameters;

// Channel-flow parameters. Inputs: Re, U, H, rho. The other values follow from them.
public class ChannelFlowParameters extends Parameters {

    public ChannelFlowParameters() {
        scalar("Flow",     "Re",       "10000").tag("input");
        vector("Flow",     "U",        "[30, 0, 0]").units("m/s").tag("input");
        scalar("Flow",     "mdot",     "${rho} * mag($${U}) * ${H} * ${W}").units("kg/s").tag("derived");
        scalar("Geometry", "H",        "0.1").units("m").tag("input");
        scalar("Geometry", "Lx",       "3 * ${H}").units("m").tag("derived");
        scalar("Geometry", "W",        "${H}").units("m").tag("derived");
        scalar("Fluid",    "rho",      "1.2").units("kg/m^3").tag("input");
        scalar("Fluid",    "mu",       "${rho} * mag($${U}) * ${H} / ${Re}").units("Pa-s").tag("derived");
        scalar("Mesh",     "baseSize", "${H} / 20").units("m").tag("derived");
    }
}
