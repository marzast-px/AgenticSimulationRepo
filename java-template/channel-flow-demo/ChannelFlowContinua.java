import common.Continua;
import star.common.PhysicsContinuum;
import star.common.Simulation;
import star.common.SteadyModel;
import star.flow.ConstantDensityModel;
import star.flow.ConstantDensityProperty;
import star.flow.DynamicViscosityProperty;
import star.keturb.KEpsilonTurbulence;
import star.keturb.KeTwoLayerAllYplusWallTreatment;
import star.keturb.RkeTwoLayerTurbModel;
import star.material.ConstantMaterialPropertyMethod;
import star.material.Gas;
import star.material.MaterialProperty;
import star.material.SingleComponentGasModel;
import star.metrics.ThreeDimensionalModel;
import star.segregatedflow.SegregatedFlowModel;
import star.turbulence.RansTurbulenceModel;
import star.turbulence.TurbulentModel;

// Channel physics: steady, incompressible air, Realizable k-epsilon Two-Layer with All y+.
public class ChannelFlowContinua extends Continua {

    private static final String NAME = "channel-physics";

    public ChannelFlowContinua() {
        continuum(NAME,
            ThreeDimensionalModel.class, SteadyModel.class, SingleComponentGasModel.class,
            SegregatedFlowModel.class, ConstantDensityModel.class, TurbulentModel.class,
            RansTurbulenceModel.class, KEpsilonTurbulence.class, RkeTwoLayerTurbModel.class,
            KeTwoLayerAllYplusWallTreatment.class);
    }

    // Pass 2: set the density and the viscosity of the gas from parameters.
    @Override
    public void configure(Simulation sim) {
        // Find the continuum by name, then the material of its gas model.
        PhysicsContinuum physics = (PhysicsContinuum) sim.getContinuumManager().getContinuum(NAME);
        Gas gas = (Gas) physics.getModelManager().getModel(SingleComponentGasModel.class).getMaterial();

        // Set both properties as constants.
        setConstant(gas, ConstantDensityProperty.class, "${rho}");
        setConstant(gas, DynamicViscosityProperty.class, "${mu}");
    }

    private void setConstant(Gas gas, Class<? extends MaterialProperty> property, String definition) {
        ConstantMaterialPropertyMethod method =
            (ConstantMaterialPropertyMethod) gas.getMaterialProperties().getMaterialProperty(property).getMethod();
        method.getQuantity().setDefinition(definition);
    }
}
