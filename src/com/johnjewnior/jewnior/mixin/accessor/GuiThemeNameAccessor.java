package com.johnjewnior.jewnior.mixin.accessor;

import meteordevelopment.meteorclient.gui.GuiTheme;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(value = GuiTheme.class, remap = false)
public interface GuiThemeNameAccessor {
    @Accessor("name")
    @Mutable
    void jewnior$setName(String name);
}
