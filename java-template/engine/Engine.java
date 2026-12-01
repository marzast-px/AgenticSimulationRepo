package engine;

import java.util.List;
import star.common.Simulation;

// Runs the two-pass contract. Each module is listed once, so no pass is missed.
public class Engine {

    private final List<Module> modules;

    public Engine(Module... modules) {
        this.modules = List.of(modules);
    }

    public void run(Simulation sim) {
        // Pass 1: create every object.
        sim.println("Engine: build pass");
        for (Module module : modules) module.build(sim);

        // Pass 2: set every value.
        sim.println("Engine: configure pass");
        for (Module module : modules) module.configure(sim);
    }
}
