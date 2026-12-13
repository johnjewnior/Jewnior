package com.johnjewnior.jewnior.modules;

import com.johnjewnior.jewnior.JewniorAddon;
import meteordevelopment.meteorclient.events.meteor.MouseClickEvent;
import meteordevelopment.meteorclient.events.world.TickEvent;
import meteordevelopment.meteorclient.settings.BoolSetting;
import meteordevelopment.meteorclient.settings.IntSetting;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.settings.SettingGroup;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.utils.misc.input.KeyAction;
import meteordevelopment.meteorclient.utils.player.FindItemResult;
import meteordevelopment.meteorclient.utils.player.InvUtils;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.class_1268;
import net.minecraft.class_1802;

/**
 * Silent-swap firework rockets for all Elytra flying (right-click air while gliding
 * or optional auto-boost), pulling rockets from inventory when needed.
 */
public final class SilentFireworks extends Module {
    private final SettingGroup sgGeneral = settings.getDefaultGroup();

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

    private int cooldownTicks;

    public SilentFireworks() {
        super(JewniorAddon.CATEGORY, "silent-fireworks", "Silently swaps to firework rockets while gliding with an elytra and swaps back.");
    }

    @Override
    public void onActivate() {
        cooldownTicks = 0;
    }

    @EventHandler
    private void onTick(TickEvent.Pre event) {
        if (mc.field_1724 == null || mc.field_1761 == null) return;
        if (cooldownTicks > 0) cooldownTicks--;

        if (autoBoost.get() && mc.field_1724.method_6128() && cooldownTicks <= 0) {
            if (fireSilentRocket()) {
                cooldownTicks = autoDelay.get();
            }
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
