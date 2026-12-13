package com.johnjewnior.jewnior.mixin;

import com.johnjewnior.jewnior.modules.ProxySync;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Pseudo
@Mixin(targets = "red.jackf.chesttracker.impl.memory.MemoryBankAccessImpl", remap = false, priority = 500)
public abstract class ProxySyncChestTrackerMixin {
    @ModifyVariable(method = "loadOrCreate", at = @At("HEAD"), argsOnly = true, ordinal = 0, require = 0)
    private String jewnior$proxyBankId(String id) {
        return ProxySync.chestTrackerId(id);
    }
}
