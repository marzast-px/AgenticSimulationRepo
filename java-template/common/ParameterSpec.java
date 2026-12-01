package common;

import java.util.ArrayList;
import java.util.List;
import star.common.GlobalParameterBase;
import star.common.Units;

// One parameter: its type, group, name, definition and optional extras.
public class ParameterSpec {

    final Class<? extends GlobalParameterBase> type;
    final String group;
    final String name;
    final String definition;
    String unitsName;
    final List<String> tags = new ArrayList<>();

    // Set in the build pass.
    GlobalParameterBase<?, ?> parameter;
    Units units;

    ParameterSpec(Class<? extends GlobalParameterBase> type, String group, String name, String definition) {
        this.type = type;
        this.group = group;
        this.name = name;
        this.definition = definition;
    }

    // Set the units by STAR-CCM+ name, e.g. "m/s" or "mm". Without units the parameter is dimensionless.
    public ParameterSpec units(String unitsName) {
        this.unitsName = unitsName;
        return this;
    }

    // Add a tag. Returns this spec, so calls can chain.
    public ParameterSpec tag(String tag) {
        tags.add(tag);
        return this;
    }
}
