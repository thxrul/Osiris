package myau.property;

import myau.module.Module;

import java.util.ArrayList;
import java.util.LinkedHashMap;

public class PropertyManager {
    public LinkedHashMap<Module, ArrayList<Property<?>>> properties = new LinkedHashMap<>();

    public Property<?> getProperty(Module module, String string) {
        ArrayList<Property<?>> list = properties.get(module);
        if (list == null || string == null) {
            return null;
        }
        String target = normalize(string);
        for (Property<?> property : list) {
            if (normalize(property.getName()).equalsIgnoreCase(target)) {
                return property;
            }
        }
        return null;
    }

    private static String normalize(String value) {
        return value.replace("-", "").replace("_", "").replace(" ", "");
    }
}