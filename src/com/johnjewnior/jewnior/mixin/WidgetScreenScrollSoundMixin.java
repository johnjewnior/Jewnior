package com.johnjewnior.jewnior.mixin;

import com.johnjewnior.jewnior.gui.CrazyHacksGuiTheme;
import meteordevelopment.meteorclient.gui.GuiTheme;
import meteordevelopment.meteorclient.gui.WidgetScreen;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = WidgetScreen.class, remap = false)
public abstract class WidgetScreenScrollSoundMixin {
    @Shadow
    @Final
    protected GuiTheme theme;

    @Inject(method = "method_25401", at = @At("HEAD"))
    private void jewnior$onMouseScrolled(
        double mouseX,
        double mouseY,
        double horizontalAmount,
        double verticalAmount,
        CallbackInfoReturnable<Boolean> cir
    ) {
        if (this.theme instanceof CrazyHacksGuiTheme && (verticalAmount != 0.0 || horizontalAmount != 0.0)) {
            CrazyHacksGuiTheme.playScrollSound();
        }
    }
}
