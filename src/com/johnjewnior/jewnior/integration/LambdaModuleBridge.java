package com.johnjewnior.jewnior.integration;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;

/** Reflection-based optional Lambda Client integration; no Lambda classes are linked at build time. */
public final class LambdaModuleBridge {
    private static volatile boolean initialized;
    private static volatile boolean available;

    private static Object registryInstance;
    private static Method getModulesMethod;
    private static Class<?> hudModuleClass;
    private static Method getNameMethod;
    private static Method isEnabledMethod;
    private static Method getDrawMethod;
    private static Method getKeybindMethod;
    private static Method isKeyBindMethod;
    private static Method isMouseBindMethod;
    private static Method bindGetNameMethod;

    private LambdaModuleBridge() {}

    private static void ensureInit() {
        if (initialized) return;
        synchronized (LambdaModuleBridge.class) {
            if (initialized) return;
            try {
                ClassLoader cl = LambdaModuleBridge.class.getClassLoader();
                Class<?> registryClass = Class.forName("com.lambda.module.ModuleRegistry", true, cl);
                Object instance = registryClass.getField("INSTANCE").get(null);
                Method getModules = registryClass.getMethod("getModules");
                Class<?> moduleClass = Class.forName("com.lambda.module.Module", false, cl);
                Class<?> hudClass = Class.forName("com.lambda.module.HudModule", false, cl);
                Class<?> bindClass = Class.forName("com.lambda.config.settings.complex.Bind", false, cl);

                registryInstance = instance;
                getModulesMethod = getModules;
                hudModuleClass = hudClass;
                getNameMethod = moduleClass.getMethod("getName");
                isEnabledMethod = moduleClass.getMethod("isEnabled");
                getDrawMethod = moduleClass.getMethod("getDraw");
                getKeybindMethod = moduleClass.getMethod("getKeybind");
                isKeyBindMethod = bindClass.getMethod("isKeyBind");
                isMouseBindMethod = bindClass.getMethod("isMouseBind");
                bindGetNameMethod = bindClass.getMethod("getName");
                available = true;
            } catch (Throwable ignored) {
                available = false;
            } finally {
                initialized = true;
            }
        }
    }

    public static boolean isAvailable() {
        ensureInit();
        if (!available || registryInstance == null) return false;
        try {
            return getModulesMethod.invoke(registryInstance) != null;
        } catch (Throwable ignored) {
            return false;
        }
    }

    public static List<Entry> getEntries() {
        List<Entry> entries = new ArrayList<>();
        if (!isAvailable()) return entries;
        try {
            Iterable<?> modules = (Iterable<?>) getModulesMethod.invoke(registryInstance);
            if (modules == null) return entries;
            for (Object module : modules) {
                if (module == null || hudModuleClass.isInstance(module)) continue;
                try {
                    Object nameObj = getNameMethod.invoke(module);
                    if (nameObj == null) continue;
                    String name = nameObj.toString();
                    boolean enabled = (boolean) isEnabledMethod.invoke(module);
                    boolean draw = (boolean) getDrawMethod.invoke(module);
                    String key = "";
                    Object bind = getKeybindMethod.invoke(module);
                    if (bind != null) {
                        boolean isBound = (boolean) isKeyBindMethod.invoke(bind) || (boolean) isMouseBindMethod.invoke(bind);
                        if (isBound) {
                            Object keyName = bindGetNameMethod.invoke(bind);
                            if (keyName != null) key = keyName.toString();
                        }
                    }
                    entries.add(new Entry(name, key, null, enabled, !draw));
                } catch (Throwable ignored) {}
            }
        } catch (Throwable ignored) {}
        return entries;
    }

    public record Entry(String name, String key, String metadata, boolean enabled, boolean hidden) {}
}
