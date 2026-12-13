package com.johnjewnior.jewnior.totem;

import com.johnjewnior.jewnior.modules.TotemPlayerModelModule;
import java.util.function.Consumer;
import java.util.function.Supplier;
import net.minecraft.class_10515;
import net.minecraft.class_11659;
import net.minecraft.class_12249;
import net.minecraft.class_1799;
import net.minecraft.class_4587;
import net.minecraft.class_811;
import org.joml.Vector3f;
import org.joml.Vector3fc;

public final class TotemModelRenderer implements class_10515<TotemSkinResolver.ResolvedTotem> {
    public static final TotemModelRenderer INSTANCE = new TotemModelRenderer();
    public static final Supplier<Vector3fc[]> EXTENTS = () -> new Vector3fc[] {
        new Vector3f(0, 0, 0), new Vector3f(1, 1, 1)
    };

    private TotemModelRenderer() {}

    public static JsonTotemModel modelFor(TotemPlayerModelModule.Style style) {
        return style == TotemPlayerModelModule.Style.Plushie ? JsonTotemModel.PLUSHIE : JsonTotemModel.PLAYER_3D;
    }

    @Override
    public TotemSkinResolver.ResolvedTotem method_65695(class_1799 stack) {
        TotemPlayerModelModule module = TotemPlayerModelModule.get();
        if (module == null) return null;
        return TotemSkinResolver.resolve(stack, module);
    }

    @Override
    public void method_65694(
        TotemSkinResolver.ResolvedTotem resolved,
        class_811 displayContext,
        class_4587 poseStack,
        class_11659 collector,
        int light,
        int overlay,
        boolean glint,
        int outlineColor
    ) {
        if (resolved == null) return;
        JsonTotemModel model = modelFor(resolved.style());
        TotemPlayerModelModule module = TotemPlayerModelModule.get();
        float s = module != null ? module.scale.get().floatValue() : 1.0f;
        poseStack.method_22903();
        if (s != 1.0f) {
            poseStack.method_46416(0.5f, 0.0f, 0.5f);
            poseStack.method_22905(s, s, s);
            poseStack.method_46416(-0.5f, 0.0f, -0.5f);
        }
        collector.method_73483(poseStack, class_12249.method_76000(resolved.skinTexture()),
            (pose, vc) -> model.render(pose, vc, light, overlay));
        poseStack.method_22909();
    }

    @Override
    public void method_72175(Consumer<Vector3fc> output) {
        for (Vector3fc v : EXTENTS.get()) output.accept(v);
    }
}
