package com.johnjewnior.jewnior.mixin;

import com.johnjewnior.jewnior.modules.ProxySync;
import net.minecraft.class_634;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import xaero.hud.path.XaeroPath;

@Pseudo
@Mixin(targets = "xaero.hud.minimap.world.state.MinimapWorldStateUpdater", remap = false, priority = 500)
public abstract class ProxySyncMinimapMixin {
    @Shadow
    @Final
    private class_634 connection;

    @Inject(method = "getAutoRootContainerPath", at = @At("HEAD"), cancellable = true, require = 0)
    private void jewnior$proxyRoot(int type, CallbackInfoReturnable<XaeroPath> cir) {
        if (connection != null) {
            String id = ProxySync.xaeroId(connection.method_45734());
            if (id != null) {
                cir.setReturnValue(XaeroPath.root(id));
            }
        }
    }
}
