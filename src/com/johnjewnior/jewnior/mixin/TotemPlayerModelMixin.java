package com.johnjewnior.jewnior.mixin;

import com.johnjewnior.jewnior.modules.TotemPlayerModelModule;
import com.johnjewnior.jewnior.totem.TotemModelRenderer;
import com.johnjewnior.jewnior.totem.TotemSkinResolver;
import net.minecraft.class_10442;
import net.minecraft.class_10444;
import net.minecraft.class_11566;
import net.minecraft.class_1799;
import net.minecraft.class_1802;
import net.minecraft.class_1937;
import net.minecraft.class_811;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(class_10442.class)
public class TotemPlayerModelMixin {
    @Inject(method = "method_65596", at = @At("HEAD"), cancellable = true)
    private void jewnior$renderTotem(
        class_10444 renderState,
        class_1799 stack,
        class_811 displayContext,
        class_1937 level,
        class_11566 owner,
        int seed,
        CallbackInfo ci
    ) {
        if (stack.method_7960() || !stack.method_31574(class_1802.field_8288)) return;

        TotemPlayerModelModule module = TotemPlayerModelModule.get();
        if (module == null || !module.isActive()) return;
        if (displayContext == class_811.field_4317 && !module.renderInGui.get()) return;

        TotemSkinResolver.ResolvedTotem resolved = TotemSkinResolver.resolve(stack, module);
        if (resolved.style() == TotemPlayerModelModule.Style.Vanilla) return;

        renderState.method_70946(TotemModelRenderer.INSTANCE);
        renderState.method_70946(resolved);
        class_10444.class_10446 layer = renderState.method_65601();
        layer.method_65617(TotemModelRenderer.INSTANCE, resolved);
        layer.method_67995(TotemModelRenderer.EXTENTS);
        layer.method_67993(TotemModelRenderer.modelFor(resolved.style()).transform(displayContext));
        ci.cancel();
    }
}
