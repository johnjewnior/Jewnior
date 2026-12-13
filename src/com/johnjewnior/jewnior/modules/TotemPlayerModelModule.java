package com.johnjewnior.jewnior.modules;

import com.johnjewnior.jewnior.JewniorAddon;
import com.johnjewnior.jewnior.totem.TotemSkinResolver;
import meteordevelopment.meteorclient.settings.BoolSetting;
import meteordevelopment.meteorclient.settings.DoubleSetting;
import meteordevelopment.meteorclient.settings.EnumSetting;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.settings.SettingGroup;
import meteordevelopment.meteorclient.settings.StringSetting;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.systems.modules.Modules;

public class TotemPlayerModelModule extends Module {
    public enum Style {
        PlayerModel,
        Plushie,
        Vanilla
    }

    private final SettingGroup sgGeneral = settings.getDefaultGroup();

    public final Setting<Style> style = sgGeneral.add(new EnumSetting.Builder<Style>()
        .name("style")
        .description("3D model style used to render the Totem of Undying.")
        .defaultValue(Style.PlayerModel)
        .build()
    );

    public final Setting<Boolean> useCustomItemName = sgGeneral.add(new BoolSetting.Builder()
        .name("use-custom-item-name")
        .description("Use the anvil-renamed totem nickname for skin lookup (supports _Model and _Plushie suffixes).")
        .defaultValue(true)
        .build()
    );

    public final Setting<String> nicknameOverride = sgGeneral.add(new StringSetting.Builder()
        .name("nickname-override")
        .description("Override skin nickname (leave blank to automatically use your own nickname).")
        .defaultValue("")
        .onChanged(v -> TotemSkinResolver.clearCache())
        .build()
    );

    public final Setting<Double> scale = sgGeneral.add(new DoubleSetting.Builder()
        .name("scale")
        .description("Scale multiplier for the 3D totem model.")
        .defaultValue(1.0)
        .min(0.5)
        .max(2.0)
        .sliderMin(0.5)
        .sliderMax(2.0)
        .build()
    );

    public final Setting<Boolean> renderInGui = sgGeneral.add(new BoolSetting.Builder()
        .name("render-in-gui")
        .description("Render the 3D totem model in inventory and hotbar slots.")
        .defaultValue(true)
        .build()
    );

    public TotemPlayerModelModule() {
        super(JewniorAddon.CATEGORY, "totem-player-model", "Renders Totems of Undying as a 3D player model or plushie using your skin.");
    }

    public static TotemPlayerModelModule get() {
        return Modules.get().get(TotemPlayerModelModule.class);
    }
}
