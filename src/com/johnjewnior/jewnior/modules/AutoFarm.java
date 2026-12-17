package com.johnjewnior.jewnior.modules;

import baritone.api.BaritoneAPI;
import baritone.api.IBaritone;
import baritone.api.pathing.goals.Goal;
import baritone.api.pathing.goals.GoalNear;
import baritone.api.process.IBaritoneProcess;
import baritone.api.process.PathingCommand;
import baritone.api.process.PathingCommandType;
import baritone.api.selection.ISelection;
import com.johnjewnior.jewnior.JewniorAddon;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import baritone.api.Settings;
import meteordevelopment.meteorclient.settings.BoolSetting;
import meteordevelopment.meteorclient.settings.IntSetting;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.settings.SettingGroup;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.utils.player.FindItemResult;
import meteordevelopment.meteorclient.utils.player.InvUtils;
import meteordevelopment.meteorclient.utils.player.Rotations;
import meteordevelopment.meteorclient.utils.world.BlockUtils;
import net.minecraft.class_1268;
import net.minecraft.class_1743;
import net.minecraft.class_1792;
import net.minecraft.class_1799;
import net.minecraft.class_2248;
import net.minecraft.class_2302;
import net.minecraft.class_2338;
import net.minecraft.class_2350;
import net.minecraft.class_243;
import net.minecraft.class_2680;
import net.minecraft.class_2769;
import net.minecraft.class_3965;
import net.minecraft.class_7923;

/** Farms crops inside the active Baritone #sel selection. */
public final class AutoFarm extends Module {
    private static final Set<String> CROPS = Set.of("wheat", "carrots", "potatoes", "beetroots", "nether_wart");
    private static final Set<String> SEEDS = Set.of("wheat_seeds", "carrot", "potato", "beetroot_seeds", "nether_wart");
    private static final Set<String> TILLABLE = Set.of("dirt", "grass_block", "dirt_path", "coarse_dirt", "rooted_dirt");
    // Conservative reach so server anticheats don't reject interactions.
    private static final double REACH_SQ = 3.5 * 3.5;
    private static final int STUCK_TICKS = 160;
    private static final int BLACKLIST_TICKS = 600;

    private final SettingGroup sgGeneral = settings.getDefaultGroup();

    private final Setting<Boolean> harvest = sgGeneral.add(new BoolSetting.Builder()
        .name("harvest")
        .description("Break mature wheat, carrots, potatoes, beetroots and nether wart.")
        .defaultValue(true)
        .build());

    private final Setting<Boolean> replant = sgGeneral.add(new BoolSetting.Builder()
        .name("replant")
        .description("Plant seeds from the hotbar on empty farmland and soul sand.")
        .defaultValue(true)
        .build());

    private final Setting<Boolean> till = sgGeneral.add(new BoolSetting.Builder()
        .name("till")
        .description("Use a hoe from the hotbar on dirt and grass inside #sel.")
        .defaultValue(true)
        .build());

    private final Setting<Boolean> rotate = sgGeneral.add(new BoolSetting.Builder()
        .name("rotate")
        .description("Rotate towards the block before harvesting, planting or tilling.")
        .defaultValue(true)
        .build());

    private final Setting<Integer> delay = sgGeneral.add(new IntSetting.Builder()
        .name("delay")
        .description("Ticks between block interactions.")
        .defaultValue(4)
        .range(0, 20)
        .sliderRange(0, 10)
        .build());

    private final Setting<Integer> rotationDelay = sgGeneral.add(new IntSetting.Builder()
        .name("rotation-delay")
        .description("Ticks to wait after rotating before interacting (lets the rotation settle server-side).")
        .defaultValue(1)
        .range(0, 10)
        .sliderRange(0, 10)
        .visible(rotate::get)
        .build());

    private Target pendingRotation;
    private int rotationWait;

    private final FarmProcess process = new FarmProcess();
    private IBaritone registeredBaritone;
    private int cooldown;
    private boolean warnedSelection;
    private boolean warnedSeeds;
    private boolean warnedHoe;
    private final Map<class_2338, Integer> blacklist = new HashMap<>();
    private int ticks;
    private int targetTicks;
    // Baritone settings overridden while farming (restored on disable).
    private boolean savedSprint, savedParkour, savedParkourAscend, savedParkourPlace, savedBreak, savedPlace;
    private boolean settingsSaved;

    public AutoFarm() {
        super(JewniorAddon.CATEGORY, "AutoFarm", "Harvests, replants and tills inside the active Baritone #sel selection.");
    }

    @Override
    public void onActivate() {
        IBaritone baritone = getBaritone();
        if (baritone == null) {
            error("Baritone is required for AutoFarm.");
            toggle();
            return;
        }
        ISelection[] selections = baritone.getSelectionManager().getSelections();
        if (selections == null || selections.length == 0) {
            error("Create a Baritone selection first with #sel.");
            toggle();
            return;
        }

        cooldown = 0;
        warnedSelection = false;
        warnedSeeds = false;
        warnedHoe = false;
        process.reset();
        blacklist.clear();
        pendingRotation = null;
        rotationWait = 0;
        ticks = 0;
        targetTicks = 0;
        applySafeBaritoneSettings();
        process.active = true;
        if (registeredBaritone != baritone) {
            baritone.getPathingControlManager().registerProcess(process);
            registeredBaritone = baritone;
        }
        info("Farming the active #sel selection.");
    }

    @Override
    public void onDeactivate() {
        process.active = false;
        process.reset();
        IBaritone baritone = getBaritone();
        if (baritone != null) baritone.getPathingBehavior().cancelEverything();
        restoreBaritoneSettings();
    }

    /** No sprint/parkour jumps (they trample farmland) and no breaking/placing blocks while pathing. */
    private void applySafeBaritoneSettings() {
        try {
            Settings st = BaritoneAPI.getSettings();
            if (!settingsSaved) {
                savedSprint = st.allowSprint.value;
                savedParkour = st.allowParkour.value;
                savedParkourAscend = st.allowParkourAscend.value;
                savedParkourPlace = st.allowParkourPlace.value;
                savedBreak = st.allowBreak.value;
                savedPlace = st.allowPlace.value;
                settingsSaved = true;
            }
            st.allowSprint.value = false;
            st.allowParkour.value = false;
            st.allowParkourAscend.value = false;
            st.allowParkourPlace.value = false;
            st.allowBreak.value = false;
            st.allowPlace.value = false;
        } catch (Throwable ignored) {}
    }

    private void restoreBaritoneSettings() {
        if (!settingsSaved) return;
        try {
            Settings st = BaritoneAPI.getSettings();
            st.allowSprint.value = savedSprint;
            st.allowParkour.value = savedParkour;
            st.allowParkourAscend.value = savedParkourAscend;
            st.allowParkourPlace.value = savedParkourPlace;
            st.allowBreak.value = savedBreak;
            st.allowPlace.value = savedPlace;
        } catch (Throwable ignored) {}
        settingsSaved = false;
    }

    private boolean isBlacklisted(class_2338 pos) {
        Integer until = blacklist.get(pos);
        if (until == null) return false;
        if (until <= ticks) { blacklist.remove(pos); return false; }
        return true;
    }

    private static IBaritone getBaritone() {
        try {
            return BaritoneAPI.getProvider().getPrimaryBaritone();
        } catch (Throwable ignored) {
            return null;
        }
    }

    private static String blockId(class_2680 state) {
        return class_7923.field_41175.method_10221(state.method_26204()).method_12832();
    }

    private static String itemId(class_1799 stack) {
        return class_7923.field_41178.method_10221(stack.method_7909()).method_12832();
    }

    private static boolean isCrop(class_2680 state) {
        return CROPS.contains(blockId(state));
    }

    private static boolean isMature(class_2680 state) {
        class_2248 block = state.method_26204();
        if (block instanceof class_2302 crop) return crop.method_9825(state);
        if (!"nether_wart".equals(blockId(state))) return false;
        class_2769<?> property = block.method_9595().method_11663("age");
        return property != null && state.method_11654((class_2769<Integer>) property) == 3;
    }

    private FindItemResult findSeeds(boolean netherWart) {
        return InvUtils.findInHotbar(stack -> {
            if (stack.method_7960()) return false;
            String id = itemId(stack);
            return netherWart ? "nether_wart".equals(id) : SEEDS.contains(id) && !"nether_wart".equals(id);
        });
    }

    private static FindItemResult findHoe() {
        return InvUtils.findInHotbar(stack -> !stack.method_7960() && itemId(stack).endsWith("_hoe"));
    }

    private enum Action { HARVEST, PLANT, TILL }

    private record Target(Action action, class_2338 pos, boolean netherWart) {}

    private Target findTarget(ISelection[] selections, Action wanted) {
        Target nearest = null;
        double nearestDistance = Double.MAX_VALUE;
        class_243 playerPos = mc.field_1724.method_33571();

        for (ISelection selection : selections) {
            class_2338 min = selection.min();
            class_2338 max = selection.max();
            for (int x = min.method_10263(); x <= max.method_10263(); x++) {
                for (int y = min.method_10264(); y <= max.method_10264(); y++) {
                    for (int z = min.method_10260(); z <= max.method_10260(); z++) {
                        class_2338 pos = new class_2338(x, y, z);
                        double distance = pos.method_19770(playerPos);
                        if (distance >= nearestDistance || isBlacklisted(pos)) continue;

                        class_2680 state = mc.field_1687.method_8320(pos);
                        String id = blockId(state);
                        Target candidate = null;

                        if (wanted == Action.HARVEST && harvest.get() && isCrop(state) && isMature(state)) {
                            candidate = new Target(Action.HARVEST, pos, "nether_wart".equals(id));
                        } else if (wanted == Action.PLANT && replant.get() && mc.field_1687.method_8320(pos.method_10084()).method_26215()) {
                            if ("farmland".equals(id) && findSeeds(false).found()) {
                                candidate = new Target(Action.PLANT, pos, false);
                            } else if ("soul_sand".equals(id) && findSeeds(true).found()) {
                                candidate = new Target(Action.PLANT, pos, true);
                            }
                        } else if (wanted == Action.TILL && till.get() && TILLABLE.contains(id)
                            && mc.field_1687.method_8320(pos.method_10084()).method_26215() && findHoe().found()) {
                            candidate = new Target(Action.TILL, pos, false);
                        }

                        if (candidate != null) {
                            nearest = candidate;
                            nearestDistance = distance;
                        }
                    }
                }
            }
        }
        return nearest;
    }

    private Target findTarget(ISelection[] selections) {
        Target target = findTarget(selections, Action.HARVEST);
        if (target == null) target = findTarget(selections, Action.PLANT);
        if (target == null) target = findTarget(selections, Action.TILL);
        return target;
    }

    private void interact(Target target) {
        if (mc.field_1724 == null || mc.field_1761 == null) return;
        FindItemResult item = switch (target.action()) {
            case HARVEST -> null;
            case PLANT -> findSeeds(target.netherWart());
            case TILL -> findHoe();
        };
        if (target.action() != Action.HARVEST && (item == null || !item.found())) return;


        Runnable action = () -> {
            if (target.action() != Action.HARVEST) InvUtils.swap(item.slot(), true);
            if (target.action() == Action.HARVEST) {
                mc.field_1761.method_2910(target.pos(), class_2350.field_11036);
            } else {
                class_243 hit = new class_243(target.pos().method_10263() + 0.5,
                    target.pos().method_10264() + 1.0, target.pos().method_10260() + 0.5);
                BlockUtils.interact(new class_3965(hit, class_2350.field_11036, target.pos(), false), class_1268.field_5808, true);
            }
            if (target.action() == Action.HARVEST) mc.field_1724.method_6104(class_1268.field_5808);
            if (target.action() != Action.HARVEST) InvUtils.swapBack();
            cooldown = delay.get();
        };

        if (rotate.get()) {
            // KekPrinter (musheor Printer) method: tick 1 = send rotation only and remember the target;
            // after the rotation delay, re-apply the same rotation and interact in that packet's tick.
            class_243 aim = new class_243(target.pos().method_10263() + 0.5,
                target.pos().method_10264() + (target.action() == Action.HARVEST ? 0.5 : 1.0), target.pos().method_10260() + 0.5);
            double yaw = Rotations.getYaw(aim), pitch = Rotations.getPitch(aim);
            if (!target.equals(pendingRotation)) {
                pendingRotation = target;
                rotationWait = rotationDelay.get();
                Rotations.rotate(yaw, pitch, 50, null);
                return;
            }
            if (rotationWait > 0) {
                rotationWait--;
                Rotations.rotate(yaw, pitch, 50, null);
                return;
            }
            pendingRotation = null;
            Rotations.rotate(yaw, pitch, 50, action);
        } else {
            action.run();
        }
    }

    private final class FarmProcess implements IBaritoneProcess {
        private boolean active;
        private Target target;
        private Goal goal;

        void reset() {
            target = null;
            goal = null;
        }

        @Override
        public boolean isActive() {
            return active && mc.field_1724 != null && mc.field_1687 != null;
        }

        @Override
        public PathingCommand onTick(boolean failed, boolean safeToCancel) {
            IBaritone baritone = getBaritone();
            if (baritone == null) return new PathingCommand(null, PathingCommandType.DEFER);
            ISelection[] selections = baritone.getSelectionManager().getSelections();
            if (selections == null || selections.length == 0) {
                if (!warnedSelection) {
                    error("No Baritone selection found; AutoFarm is waiting for #sel.");
                    warnedSelection = true;
                }
                return new PathingCommand(null, PathingCommandType.DEFER);
            }
            warnedSelection = false;

            if (!replant.get() && !findSeeds(false).found() && !findSeeds(true).found()) warnedSeeds = false;
            if (replant.get() && !findSeeds(false).found() && !findSeeds(true).found() && !warnedSeeds) {
                error("No supported seeds in the hotbar; harvesting will continue.");
                warnedSeeds = true;
            }
            if (till.get() && !findHoe().found() && !warnedHoe) {
                error("No hoe in the hotbar; tilling is paused.");
                warnedHoe = true;
            } else if (findHoe().found()) {
                warnedHoe = false;
            }

            ticks++;
            if (cooldown > 0) cooldown--;
            // Unreachable or stuck target: skip it for a while instead of looping forever.
            if (target != null && (failed || ++targetTicks > STUCK_TICKS)) {
                blacklist.put(target.pos(), ticks + BLACKLIST_TICKS);
                target = null;
            }
            if (target == null || !isStillValid(target)) {
                target = findTarget(selections);
                goal = null;
                targetTicks = 0;
            }
            if (target == null) return new PathingCommand(null, PathingCommandType.DEFER);

            if (target.pos().method_19770(mc.field_1724.method_33571()) <= REACH_SQ) {
                // Only interact when standing still and on the ground: avoids rubberband and trampling.
                boolean settled = mc.field_1724.method_24828()
                    && mc.field_1724.method_18798().method_37268() < 0.0025;
                if (cooldown == 0 && settled) {
                    interact(target);
                    targetTicks = 0;
                }
                return new PathingCommand(null, PathingCommandType.REQUEST_PAUSE);
            }

            Goal wanted = new GoalNear(target.pos(), 2);
            if (!wanted.equals(goal)) goal = wanted;
            return new PathingCommand(goal, PathingCommandType.SET_GOAL_AND_PATH);
        }

        private boolean isStillValid(Target current) {
            if (current.pos().method_19770(mc.field_1724.method_33571()) > 128 * 128) return false;
            class_2680 state = mc.field_1687.method_8320(current.pos());
            return switch (current.action()) {
                case HARVEST -> harvest.get() && isCrop(state) && isMature(state);
                case PLANT -> replant.get() && mc.field_1687.method_8320(current.pos().method_10084()).method_26215()
                    && (current.netherWart() ? "soul_sand" : "farmland").equals(blockId(state));
                case TILL -> till.get() && TILLABLE.contains(blockId(state))
                    && mc.field_1687.method_8320(current.pos().method_10084()).method_26215();
            };
        }

        @Override public void onLostControl() {}
        @Override public boolean isTemporary() { return false; }
        @Override public String displayName0() { return "Jewnior AutoFarm"; }
        @Override public double priority() { return 1.0; }
    }
}
