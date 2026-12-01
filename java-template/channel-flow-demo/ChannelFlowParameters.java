import common.Parameters;

// Channel-flow parameters. Inputs: Re, U, L, rho. mu follows from them.
public class ChannelFlowParameters extends Parameters {

    public ChannelFlowParameters() {
        scalar("Flow",  "Re",  "10000").tag("input");
        vector("Flow",  "U",   "[30, 0, 0]").units("m/s").tag("input");
        scalar("Flow",  "L",   "0.1").units("m").tag("input");
        scalar("Fluid", "rho", "1.2").units("kg/m^3").tag("input");
        scalar("Fluid", "mu",  "${rho} * mag($${U}) * ${L} / ${Re}").units("Pa-s").tag("derived");
    }
}
