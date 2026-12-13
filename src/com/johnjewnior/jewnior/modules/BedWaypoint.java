package com.johnjewnior.jewnior.modules;

import com.johnjewnior.jewnior.JewniorAddon;
import com.johnjewnior.jewnior.navigation.RespawnWaypoints;
import meteordevelopment.meteorclient.events.entity.player.InteractBlockEvent;
import meteordevelopment.meteorclient.events.game.ReceiveMessageEvent;
import meteordevelopment.meteorclient.settings.BoolSetting;
import meteordevelopment.meteorclient.settings.EnumSetting;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.settings.SettingGroup;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.orbit.EventHandler;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.class_1937;
import net.minecraft.class_2244;
import net.minecraft.class_2248;
import net.minecraft.class_2338;
import net.minecraft.class_2561;
import net.minecraft.class_2588;
import net.minecraft.class_4969;
import net.minecraft.class_5321;

public final class BedWaypoint extends Module {
    private static final String SET_SPAWN = "block.minecraft.set_spawn";
    private static final long WINDOW_MS = 5000L;

    public enum WaypointColor {
        AQUA, RED, GOLD, YELLOW, GREEN, LIME, BLUE, LIGHT_BLUE, PURPLE, PINK, MAGENTA, WHITE, GRAY
    }

    private final SettingGroup sgGeneral = settings.getDefaultGroup();

    private final Setting<WaypointColor> color = sgGeneral.add(new EnumSetting.Builder<WaypointColor>()
        .name("color")
        .description("Waypoint color.")
        .defaultValue(WaypointColor.AQUA)
        .build());

    private final Setting<Boolean> bedNames = sgGeneral.add(new BoolSetting.Builder()
        .name("name-by-dimension")
        .description("Include the dimension name in the waypoint name.")
        .defaultValue(false)
        .build());

    private final Setting<Boolean> removeOld = sgGeneral.add(new BoolSetting.Builder()
        .name("remove-old")
        .description("Remove the previous respawn waypoint when setting a new one.")
        .defaultValue(true)
        .build());

    private final Setting<Boolean> notify = sgGeneral.add(new BoolSetting.Builder()
        .name("chat-message")
        .description("Send a chat message when the respawn waypoint is updated.")
        .defaultValue(true)
        .build());

    private class_2338 lastPos;
    private class_5321<class_1937> lastDimension;
    private long lastClick;

    public BedWaypoint() {
        super(JewniorAddon.CATEGORY, "bed-waypoint", "Automatically creates a Xaero's Minimap waypoint when you set your respawn point.");
    }

    private static boolean hasMinimap() {
        FabricLoader loader = FabricLoader.getInstance();
        return loader.isModLoaded("xaerominimap") || loader.isModLoaded("xaerominimapfair");
    }

    @Override
    public void onActivate() {
        if (!hasMinimap()) {
            warning("BedWaypoint requires Xaero's Minimap.");
            toggle();
        }
    }

    @EventHandler
    private void onInteractBlock(InteractBlockEvent event) {
        if (mc.field_1687 == null || event.result == null) return;
        class_2338 pos = event.result.method_17777();
        class_2248 block = mc.field_1687.method_8320(pos).method_26204();
        if (block instanceof class_2244 || block instanceof class_4969) {
            this.lastPos = pos.method_10062();
            this.lastDimension = mc.field_1687.method_27983();
            this.lastClick = System.currentTimeMillis();
        }
    }

    @EventHandler
    private void onReceiveMessage(ReceiveMessageEvent event) {
        if (!hasMinimap() || !hasKey(event.getMessage())) return;
        mc.execute(() -> {
            if (mc.field_1724 == null || mc.field_1687 == null) return;
            class_2338 pos = lastPos != null && System.currentTimeMillis() - lastClick <= WINDOW_MS
                && mc.field_1687.method_27983().equals(lastDimension)
                ? lastPos : mc.field_1724.method_24515();
            String name = bedNames.get() ? "Respawn " + dimensionName() : "Respawn Point";
            try {
                String error = RespawnWaypoints.set(pos, name, "R", color.get().name(), removeOld.get());
                if (notify.get()) {
                    if (error == null) {
                        info("Waypoint set at %d %d %d.", pos.method_10263(), pos.method_10264(), pos.method_10260());
                    } else {
                        warning("Could not set the waypoint: %s.", error);
                    }
                }
            } catch (LinkageError | RuntimeException e) {
                warning("Xaero's Minimap API changed: %s", e.getClass().getSimpleName());
            }
        });
    }

    private String dimensionName() {
        String path = mc.field_1687.method_27983().method_29177().method_12832();
        return switch (path) {
            case "the_nether" -> "Nether";
            case "the_end" -> "End";
            case "overworld" -> "Overworld";
            default -> path;
        };
    }

    private static boolean hasKey(class_2561 component) {
        if (component == null) return false;
        if (component.method_10851() instanceof class_2588 t && SET_SPAWN.equals(t.method_11022())) {
            return true;
        }
        for (class_2561 sibling : component.method_10855()) {
            if (hasKey(sibling)) return true;
        }
        return false;
    }
}
