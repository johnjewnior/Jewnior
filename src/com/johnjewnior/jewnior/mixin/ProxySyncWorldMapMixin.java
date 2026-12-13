package com.johnjewnior.jewnior.mixin;

import com.johnjewnior.jewnior.modules.ProxySync;
import net.minecraft.class_634;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets = "xaero.map.MapProcessor", remap = false, priority = 500)
public abstract class ProxySyncWorldMapMixin {
    @Inject(method = "getMainId(ILnet/minecraft/class_634;)Ljava/lang/String;",
            at = @At("HEAD"), cancellable = true, require = 0)
    private void jewnior$proxyMainId(int type, class_634 connection, CallbackInfoReturnable<String> cir) {
        if (connection != null) {
            String id = ProxySync.xaeroId(connection.method_45734());
            if (id != null) {
                cir.setReturnValue(id);
            }
        }
    }
}
