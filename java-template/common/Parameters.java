package common;

import engine.Module;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import star.common.CompiledValueFunction;
import star.common.Dimensions;
import star.common.GlobalParameterBase;
import star.common.GlobalParameterManager;
import star.common.ScalarGlobalParameter;
import star.common.Simulation;
import star.common.Tag;
import star.common.TagManager;
import star.common.Units;
import star.common.UnitsManager;
import star.common.VectorGlobalParameter;

// Parameters declared as a table. Every declared parameter is built and configured.
public class Parameters implements Module {

    // Kinds of quantity the unit lookup searches. Add a line for a new kind.
    private static final List<Dimensions> KNOWN_KINDS = List.of(
        Dimensions.Builder().length(1).build(),
        Dimensions.Builder().velocity(1).build(),
        Dimensions.Builder().mass(1).length(-3).build(),
        Dimensions.Builder().pressure(1).time(1).build(),
        Dimensions.Builder().mass(1).time(-1).build());

    private final List<ParameterSpec> specs = new ArrayList<>();

    // Declare a scalar parameter. A case calls this in its constructor.
    protected ParameterSpec scalar(String group, String name, String definition) {
        return declare(ScalarGlobalParameter.class, group, name, definition);
    }

    // Declare a vector parameter, e.g. definition "[30, 0, 0]".
    protected ParameterSpec vector(String group, String name, String definition) {
        return declare(VectorGlobalParameter.class, group, name, definition);
    }

    private ParameterSpec declare(
            Class<? extends GlobalParameterBase> type, String group, String name, String definition) {
        ParameterSpec spec = new ParameterSpec(type, group, name, definition);
        specs.add(spec);
        return spec;
    }

    // Pass 1: create every parameter, its group, its tags and its units.
    @Override
    public void build(Simulation sim) {
        GlobalParameterManager manager = sim.get(GlobalParameterManager.class);

        // Create the parameters and sort them by group.
        Map<String, List<GlobalParameterBase<?, ?>>> groups = new LinkedHashMap<>();
        for (ParameterSpec spec : specs) {
            spec.parameter = manager.createGlobalParameter(spec.type, spec.name);
            groups.computeIfAbsent(spec.group, g -> new ArrayList<>()).add(spec.parameter);
        }

        // Create each group once. STAR-CCM+ makes a new group on every call.
        groups.forEach((name, members) -> manager.getGroupsManager().groupObjects(name, members));

        // Create each tag that does not exist yet.
        TagManager tagManager = sim.getTagManager();
        for (ParameterSpec spec : specs) {
            for (String tag : spec.tags) {
                if (!tagManager.has(tag)) tagManager.createNewUserTag(tag);
            }
        }

        // Resolve the units. This can create unit objects, so it belongs in this pass.
        for (ParameterSpec spec : specs) {
            if (spec.unitsName != null) spec.units = resolveUnits(sim, spec);
        }
    }

    // Pass 2: set units, definitions and tags of every parameter.
    @Override
    public void configure(Simulation sim) {
        TagManager tagManager = sim.getTagManager();
        for (ParameterSpec spec : specs) {
            CompiledValueFunction quantity = spec.parameter.getQuantity();

            // Units first: the definition is checked against their dimensions.
            if (spec.units != null) {
                spec.parameter.setDimensions(spec.units.getDimensions());
                quantity.setUnits(spec.units);
            }
            quantity.setDefinition(spec.definition);

            // Attach the tags.
            List<Tag> tags = new ArrayList<>();
            for (String tag : spec.tags) tags.add(tagManager.getObject(tag));
            tagManager.addTags(spec.parameter, tags);
        }
    }

    // Find units by STAR-CCM+ name, e.g. "m/s", "mm" or "kph".
    private Units resolveUnits(Simulation sim, ParameterSpec spec) {
        UnitsManager manager = sim.getUnitsManager();

        // Use units that STAR-CCM+ already has.
        if (manager.has(spec.unitsName)) return manager.getObject(spec.unitsName);

        // Search each known kind. Asking for its SI units creates them, e.g. "m/s".
        List<String> known = new ArrayList<>();
        for (Dimensions kind : KNOWN_KINDS) {
            for (Units units : manager.getCompatibleUnits(manager.getPreferredUnits(kind))) {
                if (units.getPresentationName().equals(spec.unitsName)) return units;
                known.add(units.getPresentationName());
            }
        }
        throw new IllegalArgumentException("unknown units '" + spec.unitsName + "' for parameter "
            + spec.name + ". Known: " + String.join(", ", known));
    }
}
