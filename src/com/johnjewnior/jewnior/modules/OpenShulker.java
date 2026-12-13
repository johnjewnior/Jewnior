package com.johnjewnior.jewnior.modules;

import com.johnjewnior.jewnior.JewniorAddon;
import meteordevelopment.meteorclient.events.world.TickEvent;
import meteordevelopment.meteorclient.settings.BoolSetting;
import meteordevelopment.meteorclient.settings.DoubleSetting;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.settings.SettingGroup;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.utils.player.FindItemResult;
import meteordevelopment.meteorclient.utils.player.InvUtils;
import meteordevelopment.meteorclient.utils.player.Rotations;
import meteordevelopment.meteorclient.utils.world.BlockUtils;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.class_1268;
import net.minecraft.class_1747;
import net.minecraft.class_1799;
import net.minecraft.class_2248;
import net.minecraft.class_2336;
import net.minecraft.class_2338;
import net.minecraft.class_2350;
import net.minecraft.class_243;
import net.minecraft.class_2480;
import net.minecraft.class_2680;
import net.minecraft.class_3965;
import net.minecraft.class_476;
import net.minecraft.class_495;

/**
 * Inspired by Lambda's InventoryTweaks: right-click a Shulker Box (or Ender Chest)
 * in your inventory to instantly close inventory, place it nearby, open it, and
 * optionally mine it back up when you close the container.
 */
public final class OpenShulker extends Module {
    private enum State { IDLE, PLACING, OPENING, OPEN, MINING }

    private final SettingGroup sgGeneral = settings.getDefaultGroup();

    private final Setting<Boolean> instantShulker = sgGeneral.add(new BoolSetting.Builder()
        .name("instant-shulker")
        .description("Right-click shulker boxes in your inventory to place and open them.")
        .defaultValue(true)
        .build());

    private final Setting<Boolean> instantEChest = sgGeneral.add(new BoolSetting.Builder()
        .name("instant-ender-chest")
        .description("Right-click ender chests in your inventory to place and open them.")
        .defaultValue(true)
        .build());

    private final Setting<Boolean> autoMineOnClose = sgGeneral.add(new BoolSetting.Builder()
        .name("auto-mine-on-close")
        .description("Automatically break the placed shulker box when you close it so you pick it back up.")
        .defaultValue(true)
        .build());

    private final Setting<Boolean> mineEChest = sgGeneral.add(new BoolSetting.Builder()
        .name("mine-ender-chest")
        .description("Also break placed ender chests on close (disable if you don't have Silk Touch).")
        .defaultValue(false)
        .visible(autoMineOnClose::get)
        .build());

    private final Setting<Double> placeRange = sgGeneral.add(new DoubleSetting.Builder()
        .name("place-range")
        .description("Maximum distance to place the shulker box.")
        .defaultValue(3.5)
        .range(2.0, 4.5)
        .sliderRange(2.0, 4.5)
        .build());

    private final Setting<Boolean> rotate = sgGeneral.add(new BoolSetting.Builder()
        .name("rotate")
        .description("Rotate when placing, opening, and mining.")
        .defaultValue(true)
        .build());

    private State state = State.IDLE;
    private int pendingInvSlot = -1;
    private boolean pendingIsEChest;
    private class_2338 placedPos;
    private boolean sawContainerScreen;
    private int stateTicks;
    private int originalHotbarSlot = -1;
    private int swappedFromInvSlot = -1;
    private int swappedHotbarSlot = -1;

    public OpenShulker() {
        super(JewniorAddon.CATEGORY, "openshulker", "Right-click a shulker box (or ender chest) in your inventory to place, open, and pick it back up.");
    }

    @Override
    public void onActivate() {
        reset();
    }

    @Override
    public void onDeactivate() {
        reset();
    }

    @Override
    public String getInfoString() {
        return state == State.IDLE ? null : state.name();
    }

    /**
     * Called from OpenShulkerSlotClickMixin when right-clicking a player inventory slot.
     * Returns true if the click was consumed.
     */
    public boolean handleInventoryRightClick(int playerInvSlot, class_1799 stack) {
        if (!isActive() || mc.field_1724 == null || mc.field_1687 == null) return false;
        if (stack == null || stack.method_7960()) return false;
        if (!(stack.method_7909() instanceof class_1747 blockItem)) return false;

        class_2248 block = blockItem.method_7711();
        boolean isShulker = block instanceof class_2480;
        boolean isEChest = block instanceof class_2336;
        if (isShulker && !instantShulker.get()) return false;
        if (isEChest && !instantEChest.get()) return false;
        if (!isShulker && !isEChest) return false;

        reset();
        this.pendingInvSlot = playerInvSlot;
        this.pendingIsEChest = isEChest;
        this.state = State.PLACING;
        this.stateTicks = 0;

        // Close current inventory screen so we can place & open cleanly
        mc.method_1507(null);
        return true;
    }

    @EventHandler
    private void onTick(TickEvent.Pre event) {
        if (mc.field_1724 == null || mc.field_1687 == null || mc.field_1761 == null) {
            reset();
            return;
        }
        if (state == State.IDLE) return;

        stateTicks++;

        switch (state) {
            case PLACING -> tickPlacing();
            case OPENING -> tickOpening();
            case OPEN -> tickOpen();
            case MINING -> tickMining();
            default -> reset();
        }
    }

    private void tickPlacing() {
        if (mc.field_1755 != null) {
            if (stateTicks > 10) reset();
            return;
        }

        int hotbarSlot = pendingInvSlot;
        if (pendingInvSlot >= 9) {
            int targetHotbar = findFreeHotbarSlot();
            InvUtils.move().from(pendingInvSlot).toHotbar(targetHotbar);
            swappedFromInvSlot = pendingInvSlot;
            swappedHotbarSlot = targetHotbar;
            hotbarSlot = targetHotbar;
        }

        class_1799 stack = mc.field_1724.method_31548().method_5438(hotbarSlot);
        if (stack.method_7960() || !(stack.method_7909() instanceof class_1747)) {
            warning("Shulker/Ender Chest not found in slot.");
            reset();
            return;
        }

        class_2338 pos = findBestPlacePos();
        if (pos == null) {
            warning("No valid spot nearby to place the container.");
            restoreSwappedSlot();
            reset();
            return;
        }

        originalHotbarSlot = mc.field_1724.method_31548().method_67532();
        FindItemResult item = new FindItemResult(hotbarSlot, stack.method_7947());
        boolean placed = BlockUtils.place(pos, item, rotate.get(), 50, true, true, true);
        if (!placed) {
            if (stateTicks > 6) {
                warning("Failed to place container.");
                restoreSwappedSlot();
                reset();
            }
            return;
        }

        placedPos = pos;
        state = State.OPENING;
        stateTicks = 0;
    }

    private void tickOpening() {
        if (placedPos == null) {
            reset();
            return;
        }
        if (isContainerScreenOpen()) {
            sawContainerScreen = true;
            state = State.OPEN;
            stateTicks = 0;
            return;
        }
        if (stateTicks > 25) {
            warning("Timed out waiting to open container.");
            reset();
            return;
        }

        class_2248 block = mc.field_1687.method_8320(placedPos).method_26204();
        if (!(block instanceof class_2480) && !(block instanceof class_2336)) {
            return; // Wait for server block confirmation
        }

        if (stateTicks == 1 || stateTicks % 5 == 0) {
            class_243 center = class_243.method_24953(placedPos);
            class_3965 hit = new class_3965(center, class_2350.field_11036, placedPos, false);
            Runnable open = () -> {
                if (mc.field_1724 == null || mc.field_1761 == null) return;
                mc.field_1761.method_2896(mc.field_1724, class_1268.field_5808, hit);
                mc.field_1724.method_6104(class_1268.field_5808);
            };
            if (rotate.get()) {
                Rotations.rotate(Rotations.getYaw(center), Rotations.getPitch(center), 50, open);
            } else {
                open.run();
            }
        }
    }

    private void tickOpen() {
        if (isContainerScreenOpen()) {
            sawContainerScreen = true;
            return;
        }
        if (sawContainerScreen && mc.field_1755 == null) {
            boolean shouldMine = autoMineOnClose.get() && (!pendingIsEChest || mineEChest.get());
            if (shouldMine && placedPos != null) {
                state = State.MINING;
                stateTicks = 0;
            } else {
                restoreSwappedSlot();
                reset();
            }
        }
    }

    private void tickMining() {
        if (placedPos == null || stateTicks > 200) {
            restoreHotbarSelection();
            restoreSwappedSlot();
            reset();
            return;
        }

        class_2680 blockState = mc.field_1687.method_8320(placedPos);
        class_2248 block = blockState.method_26204();
        if (!(block instanceof class_2480) && !(block instanceof class_2336)) {
            restoreHotbarSelection();
            restoreSwappedSlot();
            reset();
            return;
        }

        // Equip best tool in hotbar for breaking the container
        int bestSlot = findBestToolSlot(blockState);
        if (bestSlot != -1) {
            InvUtils.swap(bestSlot, false);
        }

        class_243 center = class_243.method_24953(placedPos);
        if (rotate.get()) {
            Rotations.rotate(Rotations.getYaw(center), Rotations.getPitch(center), 50, () -> BlockUtils.breakBlock(placedPos, true));
        } else {
            BlockUtils.breakBlock(placedPos, true);
        }
    }

    private boolean isContainerScreenOpen() {
        return mc.field_1755 instanceof class_495 || mc.field_1755 instanceof class_476;
    }

    private class_2338 findBestPlacePos() {
        class_2338 origin = mc.field_1724.method_24515();
        class_243 eye = mc.field_1724.method_33571();
        double maxDistSq = placeRange.get() * placeRange.get();
        int r = (int) Math.ceil(placeRange.get());

        class_2338 best = null;
        double bestScore = Double.MAX_VALUE;

        for (int dx = -r; dx <= r; dx++) {
            for (int dz = -r; dz <= r; dz++) {
                for (int dy = -1; dy <= 2; dy++) {
                    class_2338 pos = origin.method_10069(dx, dy, dz);
                    if (pos.equals(origin) || pos.equals(origin.method_10084())) continue;
                    double distSq = eye.method_1025(class_243.method_24953(pos));
                    if (distSq > maxDistSq) continue;
                    if (!BlockUtils.canPlace(pos, true)) continue;
                    // Ensure space above so shulker/echest lid can open
                    if (!mc.field_1687.method_8320(pos.method_10084()).method_26215()) continue;
                    if (BlockUtils.getPlaceSide(pos) == null) continue;

                    // Prefer floor level & close to player
                    double score = distSq + (dy == 0 ? 0.0 : 1.5);
                    if (score < bestScore) {
                        bestScore = score;
                        best = pos;
                    }
                }
            }
        }
        return best;
    }

    private int findFreeHotbarSlot() {
        for (int i = 0; i < 9; i++) {
            if (mc.field_1724.method_31548().method_5438(i).method_7960()) {
                return i;
            }
        }
        return 8;
    }

    private int findBestToolSlot(class_2680 state) {
        int best = -1;
        float bestSpeed = 1.0f;
        for (int i = 0; i < 9; i++) {
            class_1799 s = mc.field_1724.method_31548().method_5438(i);
            if (s.method_7960()) continue;
            float speed = s.method_7924(state);
            if (speed > bestSpeed) {
                bestSpeed = speed;
                best = i;
            }
        }
        return best;
    }

    private void restoreHotbarSelection() {
        if (originalHotbarSlot >= 0 && originalHotbarSlot < 9 && mc.field_1724 != null) {
            InvUtils.swap(originalHotbarSlot, false);
        }
    }

    private void restoreSwappedSlot() {
        if (swappedFromInvSlot >= 9 && swappedHotbarSlot >= 0 && swappedHotbarSlot < 9 && mc.field_1724 != null) {
            InvUtils.move().fromHotbar(swappedHotbarSlot).to(swappedFromInvSlot);
        }
        swappedFromInvSlot = -1;
        swappedHotbarSlot = -1;
    }

    private void reset() {
        state = State.IDLE;
        pendingInvSlot = -1;
        pendingIsEChest = false;
        placedPos = null;
        sawContainerScreen = false;
        stateTicks = 0;
        originalHotbarSlot = -1;
        swappedFromInvSlot = -1;
        swappedHotbarSlot = -1;
    }
}
