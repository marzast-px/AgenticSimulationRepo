import common.Continua;
import star.common.SteadyModel;
import star.flow.ConstantDensityModel;
import star.keturb.KEpsilonTurbulence;
import star.keturb.KeTwoLayerAllYplusWallTreatment;
import star.keturb.RkeTwoLayerTurbModel;
import star.material.SingleComponentGasModel;
import star.metrics.ThreeDimensionalModel;
import star.segregatedflow.SegregatedFlowModel;
import star.turbulence.RansTurbulenceModel;
import star.turbulence.TurbulentModel;

// Channel physics: steady, incompressible air, Realizable k-epsilon Two-Layer with All y+.
public class ChannelFlowContinua extends Continua {

    public ChannelFlowContinua() {
        continuum("channel-physics", "${rho}", "${mu}",
            ThreeDimensionalModel.class, SteadyModel.class, SingleComponentGasModel.class,
            SegregatedFlowModel.class, ConstantDensityModel.class, TurbulentModel.class,
            RansTurbulenceModel.class, KEpsilonTurbulence.class, RkeTwoLayerTurbModel.class,
            KeTwoLayerAllYplusWallTreatment.class);
    }
}
