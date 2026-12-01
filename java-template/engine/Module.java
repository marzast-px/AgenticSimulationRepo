package engine;

import star.common.Simulation;

// One unit of setup. The engine calls build() on all modules, then configure().
public interface Module {

    // Pass 1: create objects. Set no values.
    void build(Simulation sim);

    // Pass 2: set values. Create nothing.
    void configure(Simulation sim);
}
