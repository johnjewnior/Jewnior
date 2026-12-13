package com.johnjewnior.jewnior.integration;

import java.util.List;

public final class LambdaSupport {
    private LambdaSupport() {}

    public static boolean isPresent() {
        return LambdaModuleBridge.isAvailable();
    }

    public static List<LambdaModuleBridge.Entry> entries() {
        return isPresent() ? LambdaModuleBridge.getEntries() : List.of();
    }
}
