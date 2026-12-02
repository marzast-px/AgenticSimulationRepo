package common;

import engine.Module;
import java.util.List;
import star.common.Model;
import star.common.PhysicsContinuum;
import star.common.Simulation;

// One physics continuum. The case lists its models and sets its values.
public class Continua implements Module {

    private String name;
    private List<Class<? extends Model>> models;

    // Declare the continuum: its name and its models.
    @SafeVarargs
    protected final void continuum(String name, Class<? extends Model>... models) {
        this.name = name;
        this.models = List.of(models);
    }

    // Pass 1: create the continuum and enable its models.
    @Override
    public void build(Simulation sim) {
        // Create the continuum.
        PhysicsContinuum physics = sim.getContinuumManager().createContinuum(PhysicsContinuum.class);
        physics.setPresentationName(name);

        // Enable each model. STAR-CCM+ adds the models they need.
        for (Class<? extends Model> model : models) physics.enable(model);
    }

    // Pass 2: sets nothing. The case overrides this method to set its values.
    @Override
    public void configure(Simulation sim) {}
}
