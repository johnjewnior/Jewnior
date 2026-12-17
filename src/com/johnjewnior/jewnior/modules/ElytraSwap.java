package com.johnjewnior.jewnior.modules;

import com.johnjewnior.jewnior.JewniorAddon;
import meteordevelopment.meteorclient.events.world.TickEvent;
import meteordevelopment.meteorclient.settings.BoolSetting;
import meteordevelopment.meteorclient.settings.EnumSetting;
import meteordevelopment.meteorclient.settings.IntSetting;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.settings.SettingGroup;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.utils.player.InvUtils;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.class_1304;
import net.minecraft.class_1799;
import net.minecraft.class_1802;

/**
 * Automatically replaces a low-durability elytra with another usable elytra from inventory,
 * defaulting to lowest-durability-first (reverse order) so worn elytras are used up first.
 */
public final class ElytraSwap extends Module {
    public enum SelectionMode {
        LowestDurability,
        HighestDurability
    }

    private final SettingGroup sgGeneral = settings.getDefaultGroup();

    private final Setting<Integer> minDurability = sgGeneral.add(new IntSetting.Builder()
        .name("min-durability")
        .description("Swap out the equipped elytra when its remaining durability is at or below this value.")
        .defaultValue(10)
        .range(1, 431)
        .sliderRange(1, 100)
        .build());

    private final Setting<SelectionMode> selectionMode = sgGeneral.add(new EnumSetting.Builder<SelectionMode>()
        .name("selection-mode")
        .description("Which usable elytra to equip next. LowestDurability uses the most worn usable elytra first.")
        .defaultValue(SelectionMode.LowestDurability)
        .build());

    private final Setting<Boolean> onlyWhileGliding = sgGeneral.add(new BoolSetting.Builder()
        .name("only-while-gliding")
        .description("Only swap elytras while actively gliding.")
        .defaultValue(false)
        .build());

    private final Setting<Integer> swapDelay = sgGeneral.add(new IntSetting.Builder()
        .name("swap-delay")
        .description("Cooldown in ticks after swapping an elytra.")
        .defaultValue(5)
        .range(0, 40)
        .sliderRange(0, 20)
        .build());

    private final Setting<Boolean> notify = sgGeneral.add(new BoolSetting.Builder()
        .name("notify")
        .description("Send a chat message when swapping elytras.")
        .defaultValue(true)
        .build());

    private int cooldownTicks;

    public ElytraSwap() {
        super(JewniorAddon.CATEGORY, "elytra-swap", "Automatically swaps low-durability elytras, equipping the lowest-durability usable elytra first.");
    }

    @Override
    public void onActivate() {
        cooldownTicks = 0;
    }

    @EventHandler
    private void onTick(TickEvent.Pre event) {
        if (mc.field_1724 == null || mc.field_1761 == null) return;
        if (cooldownTicks > 0) {
            cooldownTicks--;
            return;
        }
        if (mc.field_1755 != null) return;
        if (onlyWhileGliding.get() && !mc.field_1724.method_6128()) return;

        class_1799 chest = mc.field_1724.method_6118(class_1304.field_6174);
        if (chest == null || chest.method_7960() || !chest.method_31574(class_1802.field_8833)) return;

        int threshold = minDurability.get();
        int currentRemaining = chest.method_7936() - chest.method_7919();
        if (currentRemaining > threshold) return;

        int bestSlot = -1;
        int bestRemaining = selectionMode.get() == SelectionMode.LowestDurability
            ? Integer.MAX_VALUE
            : Integer.MIN_VALUE;

        for (int i = 0; i < 36; i++) {
            class_1799 stack = mc.field_1724.method_31548().method_5438(i);
            if (stack == null || stack.method_7960() || !stack.method_31574(class_1802.field_8833)) continue;

            int remaining = stack.method_7936() - stack.method_7919();
            if (remaining <= threshold || remaining <= 1) continue;

            if (selectionMode.get() == SelectionMode.LowestDurability) {
                if (remaining < bestRemaining) {
                    bestRemaining = remaining;
                    bestSlot = i;
                }
            } else {
                if (remaining > bestRemaining) {
                    bestRemaining = remaining;
                    bestSlot = i;
                }
            }
        }

        if (bestSlot >= 0) {
            InvUtils.move().from(bestSlot).toArmor(2);
            cooldownTicks = swapDelay.get();
            if (notify.get()) {
                info("Swapped elytra (remaining durability: %d).", bestRemaining);
            }
        }
    }
}
