package com.johnjewnior.jewnior.mixin;

import com.johnjewnior.jewnior.navigation.MapRoutes;
import java.util.ArrayList;
import net.minecraft.class_1937;
import net.minecraft.class_5321;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import xaero.map.gui.IRightClickableElement;
import xaero.map.gui.dropdown.rightclick.RightClickOption;

@Pseudo
@Mixin(targets = {"xaero.map.gui.GuiMap"}, remap = false)
public abstract class XaeroMapRoutesMixin implements MapRoutes.DimensionView {
    @Shadow
    private int rightClickX;
    @Shadow
    private int rightClickY;
    @Shadow
    private int rightClickZ;
    @Shadow
    private class_5321<class_1937> rightClickDim;
    @Shadow
    private class_5321<class_1937> lastViewedDimensionId;

    @Override
    public class_5321<class_1937> jewnior$viewDimension() {
        return this.lastViewedDimensionId;
    }

    @Inject(method = {"getRightClickOptions"}, at = {@At("RETURN")}, require = 0, order = 2000)
    private void jewnior$addRoutes(CallbackInfoReturnable<ArrayList<RightClickOption>> cir) {
        MapRoutes.add(cir.getReturnValue(), (IRightClickableElement) this, this.rightClickX, this.rightClickY, this.rightClickZ, false, this.rightClickDim);
    }
}
