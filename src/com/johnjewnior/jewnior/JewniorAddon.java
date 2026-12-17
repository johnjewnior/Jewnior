package com.johnjewnior.jewnior;

import com.johnjewnior.jewnior.gui.CrazyHacksGuiTheme;
import com.johnjewnior.jewnior.hud.CombinedBindListHud;
import com.johnjewnior.jewnior.hud.NowPlayingHud;
import com.johnjewnior.jewnior.modules.AutoFarm;
import com.johnjewnior.jewnior.modules.BedWaypoint;
import com.johnjewnior.jewnior.modules.ElytraSwap;
import com.johnjewnior.jewnior.modules.OpenShulker;
import com.johnjewnior.jewnior.modules.ProxySync;
import com.johnjewnior.jewnior.modules.SilentFireworks;
import com.johnjewnior.jewnior.modules.StripWood;
import com.johnjewnior.jewnior.modules.TotemPlayerModelModule;
import com.johnjewnior.jewnior.navigation.ElytraPath;
import com.johnjewnior.jewnior.navigation.RouteCommand;
import meteordevelopment.meteorclient.addons.MeteorAddon;
import meteordevelopment.meteorclient.commands.Commands;
import meteordevelopment.meteorclient.gui.GuiThemes;
import meteordevelopment.meteorclient.systems.hud.Hud;
import meteordevelopment.meteorclient.systems.hud.HudGroup;
import meteordevelopment.meteorclient.systems.modules.Category;
import meteordevelopment.meteorclient.systems.modules.Modules;
import meteordevelopment.meteorclient.utils.misc.MeteorStarscript;
import net.minecraft.class_1802;
import org.meteordev.starscript.value.Value;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;

public class JewniorAddon extends MeteorAddon {
    public static final Category CATEGORY = new Category("Jewnior", class_1802.field_8556.method_7854());
    public static final HudGroup HUD_GROUP = new HudGroup("Jewnior");

    @Override
    public void onRegisterCategories() {
        Modules.registerCategory(CATEGORY);
    }

    @Override
    public void onInitialize() {
        Modules.get().add(new StripWood());
        Modules.get().add(new AutoFarm());
        Modules.get().add(new OpenShulker());
        Modules.get().add(new SilentFireworks());
        Modules.get().add(new ElytraSwap());
        Modules.get().add(new ProxySync());
        Modules.get().add(new BedWaypoint());
        Modules.get().add(new TotemPlayerModelModule());

        ElytraPath elytraPath = new ElytraPath();
        Modules.get().add(elytraPath);
        Commands.add(new RouteCommand("elytrapath", elytraPath));

        Hud.get().register(CombinedBindListHud.INFO);
        Hud.get().register(NowPlayingHud.INFO);
        GuiThemes.add(new CrazyHacksGuiTheme());

        DateTimeFormatter fmtTime24 = DateTimeFormatter.ofPattern("HH:mm");
        DateTimeFormatter fmtTime24s = DateTimeFormatter.ofPattern("HH:mm:ss");
        DateTimeFormatter fmtDateSlash = DateTimeFormatter.ofPattern("dd/MM/yyyy");
        DateTimeFormatter fmtDateMdy = DateTimeFormatter.ofPattern("MM/dd/yy");
        MeteorStarscript.ss.set("time24", () -> Value.string(LocalTime.now().format(fmtTime24)));
        MeteorStarscript.ss.set("time24s", () -> Value.string(LocalTime.now().format(fmtTime24s)));
        MeteorStarscript.ss.set("date_slash", () -> Value.string(LocalDate.now().format(fmtDateSlash)));
        MeteorStarscript.ss.set("date_mdy", () -> Value.string(LocalDate.now().format(fmtDateMdy)));
        MeteorStarscript.ss.set("music_title", () -> Value.string(NowPlayingHud.getCurrentState().title()));
        MeteorStarscript.ss.set("music_artist", () -> Value.string(NowPlayingHud.getCurrentState().artist()));
    }

    @Override
    public String getPackage() {
        return "com.johnjewnior.jewnior";
    }
}
