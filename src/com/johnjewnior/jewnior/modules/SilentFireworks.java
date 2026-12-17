package com.johnjewnior.jewnior.modules;

import com.johnjewnior.jewnior.JewniorAddon;
import meteordevelopment.meteorclient.events.meteor.KeyEvent;
import meteordevelopment.meteorclient.events.meteor.MouseClickEvent;
import meteordevelopment.meteorclient.events.world.TickEvent;
import meteordevelopment.meteorclient.settings.BoolSetting;
import meteordevelopment.meteorclient.settings.IntSetting;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.settings.SettingGroup;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.systems.modules.Modules;
import meteordevelopment.meteorclient.utils.misc.input.KeyAction;
import meteordevelopment.meteorclient.utils.player.FindItemResult;
import meteordevelopment.meteorclient.utils.player.InvUtils;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.class_1268;
import net.minecraft.class_1304;
import net.minecraft.class_1792;
import net.minecraft.class_1799;
import net.minecraft.class_1802;
import net.minecraft.class_2848;
import net.minecraft.class_634;

import java.lang.reflect.Method;

/**
 * Silent-swap firework rockets for Elytra flying, plus Lambda AutoElytraSwap-style
 * mid-air Space takeoff (swap elytra -> glide -> silent firework -> restore chestplate on land).
 * Compatible with BepHax ElytraSwap, ElytraBounce, and ControlFly.
 */
public final class SilentFireworks extends Module {
    private static final int GLFW_KEY_SPACE = 32;

    private final SettingGroup sgGeneral = settings.getDefaultGroup();
    private final SettingGroup sgTakeoff = settings.createGroup("AutoElytraSwap");

    private final Setting<Boolean> rightClickBoost = sgGeneral.add(new BoolSetting.Builder()
        .name("right-click-boost")
        .description("Right-clicking while gliding with an elytra silently swaps to a firework rocket, fires it, and swaps back.")
        .defaultValue(true)
        .build());

    private final Setting<Integer> clickCooldown = sgGeneral.add(new IntSetting.Builder()
        .name("click-cooldown")
        .description("Minimum ticks between right-click silent firework boosts.")
        .defaultValue(6)
        .range(0, 40)
        .sliderRange(0, 20)
        .visible(rightClickBoost::get)
        .build());

    private final Setting<Boolean> autoBoost = sgGeneral.add(new BoolSetting.Builder()
        .name("auto-boost")
        .description("Automatically fire silent-swap firework rockets while gliding.")
        .defaultValue(false)
        .build());

    private final Setting<Integer> autoDelay = sgGeneral.add(new IntSetting.Builder()
        .name("auto-delay")
        .description("Ticks between automatic silent firework boosts while gliding.")
        .defaultValue(30)
        .range(5, 100)
        .sliderRange(10, 60)
        .visible(autoBoost::get)
        .build());

    private final Setting<Boolean> pullFromInventory = sgGeneral.add(new BoolSetting.Builder()
        .name("pull-from-inventory")
        .description("Move rockets from main inventory to hotbar when hotbar runs out.")
        .defaultValue(true)
        .build());

    private final Setting<Boolean> autoElytraSwap = sgTakeoff.add(new BoolSetting.Builder()
        .name("auto-elytra-swap")
        .description("Pressing Space in mid-air (double-Space) equips an elytra, starts gliding, fires a silent rocket, and restores your chestplate when you land.")
        .defaultValue(true)
        .build());

    private final Setting<Integer> glideDelay = sgTakeoff.add(new IntSetting.Builder()
        .name("glide-delay")
        .description("Ticks to wait between swapping to elytra and sending the start-glide packet (0 = instant, like Lambda).")
        .defaultValue(0)
        .range(0, 10)
        .sliderRange(0, 5)
        .visible(autoElytraSwap::get)
        .build());

    private final Setting<Boolean> fireRocketOnTakeoff = sgTakeoff.add(new BoolSetting.Builder()
        .name("fire-rocket-on-takeoff")
        .description("Automatically launch a silent firework rocket when starting to glide.")
        .defaultValue(true)
        .visible(autoElytraSwap::get)
        .build());

    private final Setting<Boolean> swapBackOnLand = sgTakeoff.add(new BoolSetting.Builder()
        .name("swap-chestplate-on-land")
        .description("Automatically re-equip your chestplate when you stop gliding and land.")
        .defaultValue(true)
        .visible(autoElytraSwap::get)
        .build());

    private int cooldownTicks;

    // Lambda GlideHandler-style state
    private boolean swapped;
    private int savedChestplateSlot = -1;
    private int pendingGlideTicks = -1;
    private boolean pendingRocket;
    private int glideGraceTicks;

    // Optional BepHax reflection cache (no hard dependency)
    private static boolean bephaxLookedUp;
    private static Method bephaxOwnsChestSlot;
    private static Method bephaxReconcilerGet;
    private static Method bephaxReconcilerReady;
    private static Class<?> bephaxElytraBounceClass;

    public SilentFireworks() {
        super(JewniorAddon.CATEGORY, "silent-fireworks", "Silently swaps to firework rockets while gliding and supports Lambda-style AutoElytraSwap takeoff.");
    }

    @Override
    public void onActivate() {
        cooldownTicks = 0;
        clearSwapState();
    }

    @Override
    public void onDeactivate() {
        if (swapped && swapBackOnLand.get() && !isBephaxChestBusy() && !isElytraBounceActive()) {
            tryRestoreChestplate();
        }
        clearSwapState();
    }

    private void clearSwapState() {
        swapped = false;
        savedChestplateSlot = -1;
        pendingGlideTicks = -1;
        pendingRocket = false;
        glideGraceTicks = 0;
    }

    @EventHandler
    private void onKey(KeyEvent event) {
        if (!autoElytraSwap.get()) return;
        if (event.action != KeyAction.Press || event.key() != GLFW_KEY_SPACE) return;
        if (mc.field_1724 == null || mc.field_1761 == null || mc.field_1755 != null) return;
        if (pendingGlideTicks >= 0) return;
        if (!canStartGliding()) return;
        if (isElytraBounceActive() || isBephaxChestBusy()) return;

        onGlideAttempt();
    }

    private boolean canStartGliding() {
        if (mc.field_1724 == null) return false;
        if (mc.field_1724.method_6128()) return false; // already gliding
        if (mc.field_1724.method_24828()) return false; // still on ground (first Space jumps)
        if (mc.field_1724.method_31549().field_7479) return false; // creative flight
        if (mc.field_1724.method_5799()) return false; // in water
        if (mc.field_1724.method_5765()) return false; // riding vehicle
        return true;
    }

    private void onGlideAttempt() {
        class_1799 chest = mc.field_1724.method_6118(class_1304.field_6174);
        boolean didSwap = false;

        if (!isWorkingElytra(chest)) {
            int elytraSlot = findWorkingElytraSlot();
            if (elytraSlot < 0) return;

            if (isChestplate(chest)) {
                swapped = true;
                savedChestplateSlot = elytraSlot;
            }
            InvUtils.move().from(elytraSlot).toArmor(2);
            didSwap = true;
        }

        int delay = didSwap ? glideDelay.get() : 0;
        pendingRocket = fireRocketOnTakeoff.get();
        glideGraceTicks = 12;

        if (delay <= 0) {
            sendStartGlide();
            pendingGlideTicks = -1;
        } else {
            pendingGlideTicks = delay;
        }
    }

    private void sendStartGlide() {
        if (mc.field_1724 == null) return;
        class_634 net = mc.method_1562();
        if (net != null) {
            net.method_52787(new class_2848(mc.field_1724, class_2848.class_2849.field_12982));
        }
        if (pendingRocket) {
            if (fireSilentRocket()) {
                pendingRocket = false;
                cooldownTicks = Math.max(cooldownTicks, clickCooldown.get());
            }
        }
    }

    @EventHandler
    private void onTick(TickEvent.Pre event) {
        if (mc.field_1724 == null || mc.field_1761 == null) return;
        if (cooldownTicks > 0) cooldownTicks--;

        // Yield to BepHax ElytraBounce if active
        if (isElytraBounceActive()) {
            clearSwapState();
        } else {
            if (pendingGlideTicks > 0) {
                pendingGlideTicks--;
                if (pendingGlideTicks == 0) {
                    pendingGlideTicks = -1;
                    if (!mc.field_1724.method_24828() && !mc.field_1724.method_6128()) {
                        sendStartGlide();
                    }
                }
            }

            if (pendingRocket && mc.field_1724.method_6128()) {
                if (fireSilentRocket()) {
                    pendingRocket = false;
                    cooldownTicks = Math.max(cooldownTicks, clickCooldown.get());
                }
            }

            if (glideGraceTicks > 0) {
                glideGraceTicks--;
                if (mc.field_1724.method_6128()) {
                    glideGraceTicks = 0;
                }
            }

            // Lambda GlideHandler-style restore: once no longer gliding (and past initial takeoff grace), put chestplate back
            if (swapped && swapBackOnLand.get() && pendingGlideTicks < 0 && glideGraceTicks <= 0) {
                if (!mc.field_1724.method_6128() && !isBephaxChestBusy()) {
                    tryRestoreChestplate();
                    clearSwapState();
                }
            }
        }

        if (autoBoost.get() && mc.field_1724.method_6128() && cooldownTicks <= 0) {
            if (fireSilentRocket()) {
                cooldownTicks = autoDelay.get();
            }
        }
    }

    private void tryRestoreChestplate() {
        if (mc.field_1724 == null) return;
        class_1799 chest = mc.field_1724.method_6118(class_1304.field_6174);
        if (isChestplate(chest)) return;

        int slot = -1;
        if (savedChestplateSlot >= 0 && savedChestplateSlot < 36) {
            class_1799 candidate = mc.field_1724.method_31548().method_5438(savedChestplateSlot);
            if (isChestplate(candidate)) {
                slot = savedChestplateSlot;
            }
        }
        if (slot < 0) {
            slot = findBestChestplateSlot();
        }
        if (slot >= 0) {
            InvUtils.move().from(slot).toArmor(2);
        }
    }

    private int findWorkingElytraSlot() {
        if (mc.field_1724 == null) return -1;
        int bestSlot = -1;
        int bestRemaining = -1;
        for (int i = 0; i < 36; i++) {
            class_1799 stack = mc.field_1724.method_31548().method_5438(i);
            if (isWorkingElytra(stack)) {
                int remaining = stack.method_7936() - stack.method_7919();
                if (remaining > bestRemaining) {
                    bestRemaining = remaining;
                    bestSlot = i;
                }
            }
        }
        return bestSlot;
    }

    private int findBestChestplateSlot() {
        if (mc.field_1724 == null) return -1;
        int bestSlot = -1;
        int bestScore = -1;
        for (int i = 0; i < 36; i++) {
            class_1799 stack = mc.field_1724.method_31548().method_5438(i);
            int score = chestplateScore(stack);
            if (score > bestScore) {
                bestScore = score;
                bestSlot = i;
            }
        }
        return bestSlot;
    }

    private static boolean isWorkingElytra(class_1799 stack) {
        if (stack == null || stack.method_7960()) return false;
        if (!stack.method_31574(class_1802.field_8833)) return false;
        return stack.method_7919() < stack.method_7936() - 1;
    }

    private static boolean isChestplate(class_1799 stack) {
        return chestplateScore(stack) > 0;
    }

    private static int chestplateScore(class_1799 stack) {
        if (stack == null || stack.method_7960()) return 0;
        class_1792 item = stack.method_7909();
        if (item == class_1802.field_22028) return 6; // netherite
        if (item == class_1802.field_8058) return 5;  // diamond
        if (item == class_1802.field_8523) return 4;  // iron
        if (item == class_1802.field_8678) return 3;  // golden
        if (item == class_1802.field_8873) return 2;  // chainmail
        if (item == class_1802.field_8577) return 1;  // leather
        return 0;
    }

    private static void initBephaxReflection() {
        if (bephaxLookedUp) return;
        bephaxLookedUp = true;
        try {
            Class<?> glide = Class.forName("bep.hax.util.ChestSwapGlide");
            bephaxOwnsChestSlot = glide.getMethod("ownsChestSlot");
        } catch (Throwable ignored) {}
        try {
            Class<?> rec = Class.forName("bep.hax.util.ChestSwapReconciler");
            bephaxReconcilerGet = rec.getMethod("get");
            bephaxReconcilerReady = rec.getMethod("ready");
        } catch (Throwable ignored) {}
        try {
            bephaxElytraBounceClass = Class.forName("bep.hax.modules.ElytraBounce");
        } catch (Throwable ignored) {}
    }

    private static boolean isBephaxChestBusy() {
        initBephaxReflection();
        try {
            if (bephaxOwnsChestSlot != null && Boolean.TRUE.equals(bephaxOwnsChestSlot.invoke(null))) {
                return true;
            }
        } catch (Throwable ignored) {}
        try {
            if (bephaxReconcilerGet != null && bephaxReconcilerReady != null) {
                Object rec = bephaxReconcilerGet.invoke(null);
                if (rec != null && Boolean.FALSE.equals(bephaxReconcilerReady.invoke(rec))) {
                    return true;
                }
            }
        } catch (Throwable ignored) {}
        return false;
    }

    @SuppressWarnings("unchecked")
    private static boolean isElytraBounceActive() {
        initBephaxReflection();
        if (bephaxElytraBounceClass == null) return false;
        try {
            Modules modules = Modules.get();
            if (modules == null) return false;
            Module mod = modules.get((Class<? extends Module>) bephaxElytraBounceClass);
            return mod != null && mod.isActive();
        } catch (Throwable ignored) {
            return false;
        }
    }

    @EventHandler
    private void onMouseClick(MouseClickEvent event) {
        if (!rightClickBoost.get()) return;
        if (event.action != KeyAction.Press || event.button() != 1) return;
        if (mc.field_1724 == null || mc.field_1761 == null || mc.field_1755 != null) return;
        if (!mc.field_1724.method_6128()) return;
        if (cooldownTicks > 0) return;

        // If already holding a rocket in mainhand or offhand, let vanilla use it directly
        if (mc.field_1724.method_6047().method_31574(class_1802.field_8639)
            || mc.field_1724.method_6079().method_31574(class_1802.field_8639)) {
            return;
        }

        if (fireSilentRocket()) {
            event.cancel();
            cooldownTicks = clickCooldown.get();
        }
    }

    public boolean fireSilentRocket() {
        if (mc.field_1724 == null || mc.field_1761 == null) return false;
        FindItemResult rocket = ensureRocketInHotbar();
        if (!rocket.found()) return false;

        if (rocket.isOffhand()) {
            mc.field_1761.method_2919(mc.field_1724, class_1268.field_5810);
        } else {
            InvUtils.swap(rocket.slot(), true);
            mc.field_1761.method_2919(mc.field_1724, class_1268.field_5808);
            InvUtils.swapBack();
        }
        return true;
    }

    private FindItemResult ensureRocketInHotbar() {
        FindItemResult hotbar = InvUtils.findInHotbar(class_1802.field_8639);
        if (hotbar.found() || !pullFromInventory.get() || mc.field_1724 == null) {
            return hotbar;
        }
        FindItemResult inv = InvUtils.find(class_1802.field_8639);
        if (!inv.found()) return hotbar;

        int targetSlot = 8;
        for (int i = 0; i < 9; i++) {
            if (mc.field_1724.method_31548().method_5438(i).method_7960()) {
                targetSlot = i;
                break;
            }
        }
        InvUtils.move().from(inv.slot()).toHotbar(targetSlot);
        return InvUtils.findInHotbar(class_1802.field_8639);
    }
}
