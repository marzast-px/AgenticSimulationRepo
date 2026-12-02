package common;

import engine.Module;
import java.util.List;
import star.common.Model;
import star.common.PhysicsContinuum;
import star.common.Simulation;
import star.flow.ConstantDensityProperty;
import star.flow.DynamicViscosityProperty;
import star.material.ConstantMaterialPropertyMethod;
import star.material.Gas;
import star.material.MaterialProperty;
import star.material.MaterialPropertyManager;
import star.material.SingleComponentGasModel;

// One physics continuum for a gas with constant density and viscosity.
// The case lists the models. The list must include SingleComponentGasModel.
public class Continua implements Module {

    private String name;
    private String density;
    private String viscosity;
    private List<Class<? extends Model>> models;

    // Set in the build pass.
    private PhysicsContinuum physics;

    // Declare the continuum: its name, density and viscosity as expressions, and its models.
    @SafeVarargs
    protected final void continuum(
            String name, String density, String viscosity, Class<? extends Model>... models) {
        this.name = name;
        this.density = density;
        this.viscosity = viscosity;
        this.models = List.of(models);
    }

    // Pass 1: create the continuum and enable its models.
    @Override
    public void build(Simulation sim) {
        // Create the continuum.
        physics = sim.getContinuumManager().createContinuum(PhysicsContinuum.class);
        physics.setPresentationName(name);

        // Enable each model. STAR-CCM+ adds the models they need.
        for (Class<? extends Model> model : models) physics.enable(model);
    }

    // Pass 2: set the density and the viscosity of the gas.
    @Override
    public void configure(Simulation sim) {
        // Find the material of the gas model.
        Gas gas = (Gas) physics.getModelManager().getModel(SingleComponentGasModel.class).getMaterial();
        MaterialPropertyManager properties = gas.getMaterialProperties();

        // Set both properties as constants.
        setConstant(properties, ConstantDensityProperty.class, density);
        setConstant(properties, DynamicViscosityProperty.class, viscosity);
    }

    private void setConstant(
            MaterialPropertyManager properties, Class<? extends MaterialProperty> property, String definition) {
        ConstantMaterialPropertyMethod method =
            (ConstantMaterialPropertyMethod) properties.getMaterialProperty(property).getMethod();
        method.getQuantity().setDefinition(definition);
    }
}
