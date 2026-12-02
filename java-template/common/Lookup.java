package common;

import java.util.Collection;
import java.util.stream.Collectors;
import star.base.neo.NamedObject;

// Finds an object by name. A missing name fails with the names that exist.
public class Lookup {

    // Find one object by name. "kind" says what the object is, e.g. "part" or "boundary".
    public static <T extends NamedObject> T byName(Collection<T> objects, String kind, String name) {
        for (T object : objects) {
            if (object.getPresentationName().equals(name)) return object;
        }
        String known = objects.stream().map(NamedObject::getPresentationName).collect(Collectors.joining(", "));
        throw new IllegalArgumentException("no " + kind + " named '" + name + "'. Names: " + known);
    }
}
