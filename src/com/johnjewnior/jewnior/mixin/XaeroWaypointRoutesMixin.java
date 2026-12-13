package com.johnjewnior.jewnior.mixin;

import com.johnjewnior.jewnior.navigation.MapRoutes;
import java.util.ArrayList;
import meteordevelopment.meteorclient.MeteorClient;
import net.minecraft.class_437;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import xaero.map.gui.IRightClickableElement;
import xaero.map.gui.dropdown.rightclick.RightClickOption;
import xaero.map.mods.gui.Waypoint;

@Pseudo
@Mixin(targets = {"xaero.map.mods.gui.WaypointReader"}, remap = false)
public abstract class XaeroWaypointRoutesMixin {
    @Inject(method = {"getRightClickOptions(Lxaero/map/mods/gui/Waypoint;Lxaero/map/gui/IRightClickableElement;)Ljava/util/ArrayList;"}, at = {@At("RETURN")}, require = 0, order = 2000)
    private void jewnior$addRoutes(Waypoint waypoint, IRightClickableElement element, CallbackInfoReturnable<ArrayList<RightClickOption>> cir) {
        class_437 screen = MeteorClient.mc.field_1755;
        if (waypoint == null || !(screen instanceof MapRoutes.DimensionView view)) {
            return;
        }
        MapRoutes.add(
            cir.getReturnValue(),
            element,
            (int) Math.floor(waypoint.getRenderX() - 0.5),
            waypoint.getY(),
            (int) Math.floor(waypoint.getRenderZ() - 0.5),
            waypoint.isyIncluded(),
            view.jewnior$viewDimension()
        );
    }
}
