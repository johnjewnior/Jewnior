package com.johnjewnior.jewnior.navigation;

import baritone.api.BaritoneAPI;
import baritone.api.IBaritone;
import baritone.api.Settings;
import baritone.api.pathing.goals.GoalXZ;
import baritone.api.process.ICustomGoalProcess;
import baritone.api.process.IElytraProcess;
import meteordevelopment.meteorclient.MeteorClient;
import net.minecraft.class_1304;
import net.minecraft.class_1799;
import net.minecraft.class_1802;
import net.minecraft.class_2338;

final class BaritoneFlight {
    private final IBaritone bot = BaritoneAPI.getProvider().getPrimaryBaritone();
    private final IElytraProcess process = this.bot.getElytraProcess();
    private final ICustomGoalProcess customGoal = this.bot.getCustomGoalProcess();
    private class_2338 ownedDestination;
    private boolean groundPathActive;
    private Boolean prevAllowBreak;
    private Boolean prevAllowPlace;

    BaritoneFlight() {
    }

    void checkEquipment() {
        if (!this.process.isLoaded()) {
            throw new IllegalStateException("Baritone's Elytra process is unavailable on this installation.");
        }
        Settings settings = BaritoneAPI.getSettings();
        settings.elytraTermsAccepted.value = Boolean.TRUE;
        settings.elytraAutoSwap.value = Boolean.TRUE;
        if (!MeteorClient.mc.field_1724.method_6118(class_1304.field_6174).method_31574(class_1802.field_8833)) {
            throw new IllegalStateException("Equip an elytra first.");
        }
        int count = BaritoneFlight.rocketCount(MeteorClient.mc.field_1724.method_6079());
        for (int i = 0; i < 36; ++i) {
            count += BaritoneFlight.rocketCount(MeteorClient.mc.field_1724.method_31548().method_5438(i));
        }
        if (count <= (Integer) settings.elytraMinFireworksBeforeLanding.value) {
            throw new IllegalStateException("You need more fireworks than Baritone's configured landing reserve.");
        }
    }

    private static int rocketCount(class_1799 stack) {
        return stack.method_31574(class_1802.field_8639) ? stack.method_7947() : 0;
    }

    void checkIdle() {
        if (this.process.isActive() || this.bot.getPathingBehavior().isPathing()) {
            throw new IllegalStateException("Baritone is already controlling another route.");
        }
    }

    void start(class_2338 dest) {
        this.stopGroundPath();
        this.ownedDestination = dest;
        this.process.pathTo(dest);
    }

    boolean isFlying() {
        return this.ownedDestination != null
            && this.process.isActive()
            && this.ownedDestination.equals(this.process.currentDestination());
    }

    void startGroundPath(class_2338 dest) {
        if (this.process.isActive()) {
            this.process.onLostControl();
        }
        Settings settings = BaritoneAPI.getSettings();
        if (!this.groundPathActive) {
            this.prevAllowBreak = settings.allowBreak.value;
            this.prevAllowPlace = settings.allowPlace.value;
            this.groundPathActive = true;
        }
        settings.allowBreak.value = Boolean.TRUE;
        settings.allowPlace.value = Boolean.TRUE;
        this.customGoal.setGoalAndPath(new GoalXZ(dest.method_10263(), dest.method_10260()));
    }

    boolean isGroundPathing() {
        return this.groundPathActive && (this.customGoal.isActive() || this.bot.getPathingBehavior().isPathing());
    }

    void stopGroundPath() {
        if (!this.groundPathActive) return;
        this.groundPathActive = false;
        this.customGoal.onLostControl();
        this.bot.getPathingBehavior().cancelEverything();
        Settings settings = BaritoneAPI.getSettings();
        if (this.prevAllowBreak != null) {
            settings.allowBreak.value = this.prevAllowBreak;
            this.prevAllowBreak = null;
        }
        if (this.prevAllowPlace != null) {
            settings.allowPlace.value = this.prevAllowPlace;
            this.prevAllowPlace = null;
        }
    }

    void stop() {
        this.stopGroundPath();
        if (this.isFlying()) {
            this.process.onLostControl();
        }
        this.ownedDestination = null;
    }
}
