package com.johnjewnior.jewnior.mixin;

import com.johnjewnior.jewnior.navigation.ElytraPath;
import meteordevelopment.meteorclient.systems.modules.Modules;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = {"xaeroplus.util.BaritoneExecutor"}, remap = false)
public abstract class XaeroBaritoneElytraMixin {
    @Inject(method = {"elytra(II)V"}, at = {@At("HEAD")}, cancellable = true, require = 0)
    private static void jewnior$routeXaeroElytraXZ(int x, int z, CallbackInfo ci) {
        Modules modules = Modules.get();
        ElytraPath path = modules != null ? modules.get(ElytraPath.class) : null;
        if (path != null) {
            path.go(x, 0, z, false, false);
            ci.cancel();
        }
    }

    @Inject(method = {"elytra(III)V"}, at = {@At("HEAD")}, cancellable = true, require = 0)
    private static void jewnior$routeXaeroElytraXYZ(int x, int y, int z, CallbackInfo ci) {
        Modules modules = Modules.get();
        ElytraPath path = modules != null ? modules.get(ElytraPath.class) : null;
        if (path != null) {
            path.go(x, y, z, true, false);
            ci.cancel();
        }
    }
}
