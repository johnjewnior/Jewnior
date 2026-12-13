package com.johnjewnior.jewnior.integration;

import java.util.List;

public final class RusherSupport {
    private RusherSupport() {}

    public static boolean isPresent() {
        try {
            Class.forName("org.rusherhack.client.api.RusherHackAPI", false, RusherSupport.class.getClassLoader());
            return RusherModuleBridge.isAvailable();
        } catch (Throwable ignored) {
            return false;
        }
    }

    public static boolean hasModule(String name) {
        return isPresent() && RusherModuleBridge.hasModule(name);
    }

    public static void setToggled(String name, boolean toggled) {
        if (isPresent()) RusherModuleBridge.setToggled(name, toggled);
    }

    public static void setSetting(String module, String path, Object value) {
        if (isPresent()) RusherModuleBridge.setSetting(module, path, value);
    }

    public static List<RusherModuleBridge.Entry> entries() {
        return isPresent() ? RusherModuleBridge.getEntries() : List.of();
    }
}
