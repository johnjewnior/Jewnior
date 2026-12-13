package com.johnjewnior.jewnior.mixin;

import com.johnjewnior.jewnior.modules.OpenShulker;
import meteordevelopment.meteorclient.MeteorClient;
import meteordevelopment.meteorclient.systems.modules.Modules;
import net.minecraft.class_1713;
import net.minecraft.class_1735;
import net.minecraft.class_465;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = class_465.class, remap = false)
public abstract class OpenShulkerSlotClickMixin {
    @Inject(method = "method_2383", at = @At("HEAD"), cancellable = true)
    private void jewnior$onSlotClick(class_1735 slot, int slotId, int button, class_1713 actionType, CallbackInfo ci) {
        if (slot == null || button != 1 || actionType != class_1713.field_7790) return;
        if (MeteorClient.mc == null || MeteorClient.mc.field_1724 == null) return;
        if (slot.field_7871 != MeteorClient.mc.field_1724.method_31548()) return;

        Modules modules = Modules.get();
        OpenShulker mod = modules != null ? modules.get(OpenShulker.class) : null;
        if (mod != null && mod.isActive() && mod.handleInventoryRightClick(slot.method_34266(), slot.method_7677())) {
            ci.cancel();
        }
    }
}
