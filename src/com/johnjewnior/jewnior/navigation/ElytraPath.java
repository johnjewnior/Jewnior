package com.johnjewnior.jewnior.navigation;

import meteordevelopment.meteorclient.settings.BoolSetting;
import meteordevelopment.meteorclient.settings.IntSetting;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.systems.modules.Modules;
import meteordevelopment.meteorclient.systems.modules.movement.AutoWalk;
import meteordevelopment.meteorclient.systems.modules.movement.elytrafly.ElytraFly;
import meteordevelopment.meteorclient.systems.modules.player.Rotation;
import meteordevelopment.meteorclient.utils.player.FindItemResult;
import meteordevelopment.meteorclient.utils.player.InvUtils;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.class_1268;
import net.minecraft.class_1802;
import net.minecraft.class_2338;

public final class ElytraPath extends RouteModule {
    private final Setting<Boolean> silentRockets;
    private final Setting<Integer> rocketDelay;
    private final Setting<Boolean> baritoneBreakout;
    private final Setting<Integer> breakoutRetryTicks;
    private BaritoneFlight flight;
    private int graceTicks;
    private int rocketCooldown;
    private boolean digging;
    private int retryTicks;
    private int failedDigAttempts;
    private double lastDigX;
    private double lastDigZ;

    public ElytraPath() {
        super("elytra-path", "Fly queued Xaero destinations using Baritone Elytra with silent-swap fireworks.", 3.0, 16.0);
        this.silentRockets = this.settings.getDefaultGroup().add(new BoolSetting.Builder()
            .name("silent-rockets")
            .description("Use firework rockets with silent hotbar swap.")
            .defaultValue(true)
            .build());
        this.rocketDelay = this.settings.getDefaultGroup().add(new IntSetting.Builder()
            .name("rocket-delay")
            .description("Ticks between silent-swap firework boosts while gliding.")
            .defaultValue(30)
            .range(5, 100)
            .sliderRange(10, 60)
            .visible(this.silentRockets::get)
            .build());
        this.baritoneBreakout = this.settings.getDefaultGroup().add(new BoolSetting.Builder()
            .name("baritone-breakout")
            .description("Use Baritone ground pathing (breaking blocks) when Elytra Path is blocked, then resume flying.")
            .defaultValue(true)
            .build());
        this.breakoutRetryTicks = this.settings.getDefaultGroup().add(new IntSetting.Builder()
            .name("breakout-retry-ticks")
            .description("Ticks to let Baritone dig/walk before retrying Elytra Path.")
            .defaultValue(80)
            .range(20, 400)
            .sliderRange(40, 200)
            .visible(this.baritoneBreakout::get)
            .build());
    }

    @Override
    protected RouteModule.Stop createStop(int x, int y, int z, boolean hasY) {
        int targetY = this.currentY.get() || !hasY ? (int) Math.floor(this.mc.field_1724.method_23318()) : y;
        return new RouteModule.Stop(new class_2338(x, targetY, z), true);
    }

    @Override
    protected boolean startWhenQueued() {
        return false;
    }

    @Override
    protected void prepareRoute() {
        FabricLoader fabricLoader = FabricLoader.getInstance();
        if (!fabricLoader.isModLoaded("baritone-meteor") && !fabricLoader.isModLoaded("baritone")) {
            throw new IllegalStateException("Elytra Path needs Baritone for Fabric 1.21.11.");
        }
        BaritoneFlight baritoneFlight = new BaritoneFlight();
        baritoneFlight.checkEquipment();
        baritoneFlight.checkIdle();
        this.flight = baritoneFlight;
        this.rocketCooldown = 0;
        ElytraPath.suspendOtherControllers();
    }

    private static void suspendOtherControllers() {
        Modules modules = Modules.get();
        ElytraPath.disable(modules, ElytraFly.class);
        ElytraPath.disable(modules, AutoWalk.class);
        ElytraPath.disable(modules, Rotation.class);
        ElytraPath.disableByName(modules, "elytra-bounce");
        ElytraPath.disableByClassName(modules, "bep.hax.modules.ElytraBounce");
        ElytraPath.disableByClassName(modules, "com.hunterbuddy.modules.ElytraBounce");
        ElytraPath.disableByName(modules, "rocket-fly");
        ElytraPath.disableByName(modules, "elytra-auto-fly");
        ElytraPath.disableByName(modules, "300km-fly");
    }

    @Override
    protected void startLeg() {
        this.flight.checkEquipment();
        this.flight.checkIdle();
        ElytraPath.suspendOtherControllers();
        this.digging = false;
        this.retryTicks = 0;
        this.failedDigAttempts = 0;
        this.ensureRocketInHotbar();
        this.flight.start(this.stop.position());
        this.graceTicks = 20;
        this.rocketCooldown = 0;
    }

    @Override
    protected void tickLeg() {
        if (this.digging) {
            if (this.retryTicks > 0) --this.retryTicks;
            if (this.retryTicks <= 0 || !this.flight.isGroundPathing()) {
                double moved = this.mc.field_1724 == null ? 0.0 : Math.hypot(
                    this.mc.field_1724.method_23317() - this.lastDigX,
                    this.mc.field_1724.method_23321() - this.lastDigZ
                );
                if (moved >= 1.5) {
                    this.failedDigAttempts = 0;
                } else {
                    ++this.failedDigAttempts;
                }
                this.flight.stopGroundPath();
                this.digging = false;
                if (this.failedDigAttempts >= 5) {
                    this.pause("Baritone could not break through to resume Elytra Path.");
                    return;
                }
                this.flight.start(this.stop.position());
                this.graceTicks = 25;
            }
            return;
        }

        if (this.graceTicks > 0) {
            --this.graceTicks;
        } else if (!this.flight.isFlying()) {
            if (this.baritoneBreakout.get()) {
                this.digging = true;
                this.retryTicks = this.breakoutRetryTicks.get();
                if (this.mc.field_1724 != null) {
                    this.lastDigX = this.mc.field_1724.method_23317();
                    this.lastDigZ = this.mc.field_1724.method_23321();
                }
                this.flight.startGroundPath(this.stop.position());
                this.info("Elytra blocked, using Baritone to break through...");
                return;
            }
            this.pause("Baritone stopped before arrival.");
            return;
        }

        if (this.silentRockets.get() && this.mc.field_1724 != null && this.mc.field_1761 != null) {
            FindItemResult rocket = this.ensureRocketInHotbar();
            if (this.mc.field_1724.method_6128()) {
                if (this.rocketCooldown > 0) {
                    --this.rocketCooldown;
                } else if (rocket.found()) {
                    if (rocket.isOffhand()) {
                        this.mc.field_1761.method_2919(this.mc.field_1724, class_1268.field_5810);
                    } else {
                        InvUtils.swap(rocket.slot(), true);
                        this.mc.field_1761.method_2919(this.mc.field_1724, class_1268.field_5808);
                        InvUtils.swapBack();
                    }
                    this.rocketCooldown = this.rocketDelay.get();
                }
            }
        }
    }

    @Override
    protected void stopLeg() {
        if (this.flight != null) {
            this.flight.stop();
        }
    }

    @Override
    protected void releaseRoute() {
        this.flight = null;
        this.rocketCooldown = 0;
    }

    private FindItemResult ensureRocketInHotbar() {
        FindItemResult hotbar = InvUtils.findInHotbar(class_1802.field_8639);
        if (hotbar.found() || this.mc.field_1724 == null) {
            return hotbar;
        }
        FindItemResult inv = InvUtils.find(class_1802.field_8639);
        if (!inv.found()) {
            return hotbar;
        }
        int targetSlot = 8;
        for (int i = 0; i < 9; ++i) {
            if (this.mc.field_1724.method_31548().method_5438(i).method_7960()) {
                targetSlot = i;
                break;
            }
        }
        InvUtils.move().from(inv.slot()).toHotbar(targetSlot);
        return InvUtils.findInHotbar(class_1802.field_8639);
    }

    private static void disable(Modules modules, Class<? extends Module> clazz) {
        Module module = modules.get(clazz);
        if (module != null) module.disable();
    }

    private static void disableByName(Modules modules, String name) {
        Module module = modules.get(name);
        if (module != null) module.disable();
    }

    @SuppressWarnings("unchecked")
    private static void disableByClassName(Modules modules, String className) {
        try {
            Class<?> clazz = Class.forName(className);
            if (Module.class.isAssignableFrom(clazz)) {
                Module module = modules.get((Class<? extends Module>) clazz);
                if (module != null) module.disable();
            }
        } catch (ClassNotFoundException | LinkageError ignored) {
        }
    }
}
