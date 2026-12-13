package com.johnjewnior.jewnior.integration;

import java.awt.Color;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;

/** Reflection-based optional RusherHack integration; no RusherHack classes are linked at build time. */
public final class RusherModuleBridge {
    private RusherModuleBridge() {}

    public static boolean isAvailable() {
        try {
            Object manager = moduleManager();
            return manager != null && manager.getClass().getMethod("getFeatures").invoke(manager) != null;
        } catch (Throwable ignored) {
            return false;
        }
    }

    public static boolean hasModule(String name) {
        return find(name) != null;
    }

    public static void setToggled(String name, boolean toggled) {
        Object module = find(name);
        if (module == null) return;
        try {
            boolean current = (boolean) module.getClass().getMethod("isToggled").invoke(module);
            if (current != toggled) module.getClass().getMethod("setToggled", boolean.class).invoke(module, toggled);
        } catch (Throwable ignored) {}
    }

    public static void setSetting(String moduleName, String path, Object value) {
        Object module = find(moduleName);
        if (module == null) return;
        try {
            Object setting = null;
            for (String part : path.split("/")) {
                if (setting == null) {
                    for (Object candidate : (List<?>) module.getClass().getMethod("getSettings").invoke(module)) {
                        if (candidate.getClass().getMethod("getName").invoke(candidate).toString().equalsIgnoreCase(part)) {
                            setting = candidate;
                            break;
                        }
                    }
                } else {
                    setting = setting.getClass().getMethod("getSubSetting", String.class).invoke(setting, part);
                }
                if (setting == null) return;
            }
            setValue(setting, value);
        } catch (Throwable ignored) {}
    }

    private static void setValue(Object setting, Object value) throws Exception {
        Object current = setting.getClass().getMethod("getValue").invoke(setting);
        if (current instanceof Enum<?> && value != null) {
            Method parse = setting.getClass().getMethod("parseValue", String.class, boolean.class);
            value = parse.invoke(setting, value.toString(), false);
        } else if (current instanceof Color && value instanceof Number number) {
            value = new Color(number.intValue(), true);
        }
        setting.getClass().getMethod("setValueObj", Object.class).invoke(setting, value);
    }

    public static List<Entry> getEntries() {
        List<Entry> entries = new ArrayList<>();
        if (!isAvailable()) return entries;
        try {
            Object manager = moduleManager();
            Iterable<?> features = (Iterable<?>) manager.getClass().getMethod("getFeatures").invoke(manager);
            Class<?> api = rusherApi();
            Object bindManager = api.getMethod("getBindManager").invoke(null);
            Object registry = bindManager.getClass().getMethod("getBindRegistry").invoke(bindManager);
            Class<?> toggleableClass = Class.forName("org.rusherhack.client.api.feature.module.ToggleableModule");
            for (Object module : features) {
                if (!toggleableClass.isInstance(module)) continue;
                try {
                    String name = module.getClass().getMethod("getName").invoke(module).toString();
                    String key = "";
                    try {
                        Object bind = registry.getClass().getMethod("get", Object.class).invoke(registry, module);
                        if (bind != null) {
                            Object label = bind.getClass().getMethod("getLabel", boolean.class).invoke(bind, true);
                            if (label != null) key = label.toString();
                        }
                    } catch (Throwable ignored) {}
                    Object metaObj = module.getClass().getMethod("getMetadata").invoke(module);
                    String metadata = metaObj == null ? "" : metaObj.toString();
                    boolean enabled = (boolean) module.getClass().getMethod("isToggled").invoke(module);
                    boolean hidden = (boolean) module.getClass().getMethod("isHidden").invoke(module);
                    entries.add(new Entry(name, key, metadata.isEmpty() ? null : metadata, enabled, hidden));
                } catch (Throwable ignored) {}
            }
        } catch (Throwable ignored) {}
        return entries;
    }

    private static Object find(String name) {
        if (!isAvailable()) return null;
        try {
            Object manager = moduleManager();
            for (Object module : (Iterable<?>) manager.getClass().getMethod("getFeatures").invoke(manager)) {
                if (module.getClass().getMethod("getName").invoke(module).toString().equalsIgnoreCase(name)) return module;
            }
        } catch (Throwable ignored) {}
        return null;
    }

    private static Class<?> rusherApi() throws Exception {
        return Class.forName("org.rusherhack.client.api.RusherHackAPI");
    }

    private static Object moduleManager() throws Exception {
        return rusherApi().getMethod("getModuleManager").invoke(null);
    }

    public record Entry(String name, String key, String metadata, boolean enabled, boolean hidden) {}
}
