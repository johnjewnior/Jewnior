package com.johnjewnior.jewnior.modules;

import baritone.api.BaritoneAPI;
import baritone.api.IBaritone;
import baritone.api.pathing.goals.Goal;
import baritone.api.pathing.goals.GoalComposite;
import baritone.api.pathing.goals.GoalNear;
import baritone.api.selection.ISelection;
import com.johnjewnior.jewnior.JewniorAddon;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import meteordevelopment.meteorclient.events.entity.player.SendMovementPacketsEvent;
import meteordevelopment.meteorclient.events.render.Render3DEvent;
import meteordevelopment.meteorclient.events.world.TickEvent;
import meteordevelopment.meteorclient.renderer.ShapeMode;
import meteordevelopment.meteorclient.settings.BoolSetting;
import meteordevelopment.meteorclient.settings.ColorSetting;
import meteordevelopment.meteorclient.settings.EnumSetting;
import meteordevelopment.meteorclient.settings.IntSetting;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.settings.SettingGroup;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.utils.player.FindItemResult;
import meteordevelopment.meteorclient.utils.player.InvUtils;
import meteordevelopment.meteorclient.utils.player.Rotations;
import meteordevelopment.meteorclient.utils.render.color.SettingColor;
import meteordevelopment.orbit.EventHandler;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.class_1268;
import net.minecraft.class_1269;
import net.minecraft.class_1743;
import net.minecraft.class_2248;
import net.minecraft.class_2338;
import net.minecraft.class_2350;
import net.minecraft.class_238;
import net.minecraft.class_239;
import net.minecraft.class_243;
import net.minecraft.class_259;
import net.minecraft.class_265;
import net.minecraft.class_2680;
import net.minecraft.class_3532;
import net.minecraft.class_3959;
import net.minecraft.class_3965;
import net.minecraft.class_7923;

/**
 * Strips logs/wood around or ahead of the player using RusherHack Scaffold's
 * Expand & smooth server-side Rotation engine, cleanly coordinated with Baritone
 * (GoalComposite + zero rotation conflicts while pathing).
 */
public final class StripWood extends Module {
    private static final long UNREACHABLE_COOLDOWN_MS = 15_000L;
    private static final long STUCK_TIMEOUT_MS = 3_000L;
    private static final int MAX_ATTEMPTS_PER_BLOCK = 4;
    private static final int MAX_COMPOSITE_GOALS = 24;
    private static final int REPATH_COOLDOWN_TICKS = 2;
    private static final int CLUSTER_STOP_THRESHOLD = 5;
    private static final double CLOSE_STOP_DIST_SQ = 2.4 * 2.4;

    private final SettingGroup sgGeneral = settings.getDefaultGroup();
    private final SettingGroup sgExpand = settings.createGroup("Expand");
    private final SettingGroup sgRotations = settings.createGroup("Rotations");
    private final SettingGroup sgBaritone = settings.createGroup("Baritone");
    private final SettingGroup sgRender = settings.createGroup("Render");

    // General
    private final Setting<Integer> delay = sgGeneral.add(new IntSetting.Builder()
        .name("delay")
        .description("Tick delay between stripping blocks.")
        .defaultValue(1)
        .range(0, 10)
        .sliderRange(0, 10)
        .build());

    private final Setting<Boolean> strictDir = sgGeneral.add(new BoolSetting.Builder()
        .name("strict-dir")
        .description("Only strip block faces visible from your eye position.")
        .defaultValue(true)
        .build());

    private final Setting<Boolean> raytrace = sgGeneral.add(new BoolSetting.Builder()
        .name("raytrace")
        .description("Verify line-of-sight before stripping.")
        .defaultValue(false)
        .build());

    private final Setting<Boolean> includeWoodAndBamboo = sgGeneral.add(new BoolSetting.Builder()
        .name("include-wood-and-bamboo")
        .description("Also strip *_wood, *_hyphae, and bamboo_block in addition to *_log and *_stem.")
        .defaultValue(true)
        .build());

    private final Setting<Boolean> swap = sgGeneral.add(new BoolSetting.Builder()
        .name("swap")
        .description("Automatically swap to an axe in your hotbar.")
        .defaultValue(true)
        .build());

    private final Setting<Boolean> silent = sgGeneral.add(new BoolSetting.Builder()
        .name("silent")
        .description("Swap back to your previous hotbar slot after stripping.")
        .defaultValue(false)
        .visible(swap::get)
        .build());

    private final Setting<Boolean> autoDisable = sgGeneral.add(new BoolSetting.Builder()
        .name("auto-disable")
        .description("Disable once no unstripped wood remains in range.")
        .defaultValue(false)
        .build());

    // Expand (RusherHack Scaffold style)
    private final Setting<Boolean> expand = sgExpand.add(new BoolSetting.Builder()
        .name("expand")
        .description("Strip wood ahead of or around you.")
        .defaultValue(true)
        .build());

    private final Setting<Integer> expandRange = sgExpand.add(new IntSetting.Builder()
        .name("expand-range")
        .description("How many blocks horizontally to expand.")
        .defaultValue(4)
        .range(1, 5)
        .sliderRange(1, 5)
        .visible(expand::get)
        .build());

    private final Setting<Integer> verticalExpand = sgExpand.add(new IntSetting.Builder()
        .name("vertical-expand")
        .description("How many blocks vertically around you to expand.")
        .defaultValue(3)
        .range(0, 5)
        .sliderRange(0, 5)
        .visible(expand::get)
        .build());

    private final Setting<Boolean> onlyForward = sgExpand.add(new BoolSetting.Builder()
        .name("only-forward")
        .description("Only expand in your facing direction.")
        .defaultValue(false)
        .visible(expand::get)
        .build());

    private final Setting<Boolean> whileMoving = sgExpand.add(new BoolSetting.Builder()
        .name("while-moving")
        .description("Only expand while moving.")
        .defaultValue(false)
        .visible(expand::get)
        .build());

    // Rotations (RusherHack Scaffold style)
    private final Setting<Boolean> rotate = sgRotations.add(new BoolSetting.Builder()
        .name("rotate")
        .description("Rotate smoothly towards wood blocks before stripping.")
        .defaultValue(true)
        .build());

    private final Setting<Integer> rotateSpeed = sgRotations.add(new IntSetting.Builder()
        .name("speed")
        .description("Maximum rotation speed in degrees per tick.")
        .defaultValue(65)
        .range(1, 180)
        .sliderRange(5, 180)
        .visible(rotate::get)
        .build());

    private final Setting<Boolean> constantRotate = sgRotations.add(new BoolSetting.Builder()
        .name("constant")
        .description("Hold last rotation for N ticks while stripping a cluster.")
        .defaultValue(true)
        .visible(rotate::get)
        .build());

    private final Setting<Integer> constantTicks = sgRotations.add(new IntSetting.Builder()
        .name("ticks")
        .description("How many ticks to hold the last rotation.")
        .defaultValue(2)
        .range(1, 10)
        .sliderRange(1, 10)
        .visible(() -> rotate.get() && constantRotate.get())
        .build());

    private final Setting<Boolean> rotateStrict = sgRotations.add(new BoolSetting.Builder()
        .name("strict")
        .description("Aim at the exact visible face and verify raycast before stripping.")
        .defaultValue(false)
        .visible(rotate::get)
        .build());

    // Baritone
    private final Setting<Boolean> useBaritone = sgBaritone.add(new BoolSetting.Builder()
        .name("use-baritone")
        .description("Walk to remaining unstripped wood using Baritone.")
        .defaultValue(true)
        .build());

    private final Setting<Boolean> pauseOnStrip = sgBaritone.add(new BoolSetting.Builder()
        .name("pause-on-strip")
        .description("Pause our Baritone path while stripping blocks in reach so rotations never conflict.")
        .defaultValue(true)
        .visible(useBaritone::get)
        .build());

    private final Setting<Boolean> useSelection = sgBaritone.add(new BoolSetting.Builder()
        .name("use-baritone-selection")
        .description("If a Baritone #sel selection is active, only strip wood inside it.")
        .defaultValue(true)
        .visible(useBaritone::get)
        .build());

    private final Setting<Integer> scanRadius = sgBaritone.add(new IntSetting.Builder()
        .name("scan-radius")
        .description("Horizontal radius to search for wood when walking with Baritone.")
        .defaultValue(32)
        .range(4, 128)
        .sliderRange(8, 64)
        .visible(useBaritone::get)
        .build());

    private final Setting<Integer> verticalRadius = sgBaritone.add(new IntSetting.Builder()
        .name("vertical-radius")
        .description("Vertical radius to search for wood when walking with Baritone.")
        .defaultValue(12)
        .range(2, 64)
        .sliderRange(4, 32)
        .visible(useBaritone::get)
        .build());

    // Render
    private final Setting<Boolean> render = sgRender.add(new BoolSetting.Builder()
        .name("render")
        .description("Highlight wood blocks queued for stripping.")
        .defaultValue(true)
        .build());

    private final Setting<ShapeMode> shapeMode = sgRender.add(new EnumSetting.Builder<ShapeMode>()
        .name("shape-mode")
        .description("How the target blocks are rendered.")
        .defaultValue(ShapeMode.Both)
        .visible(render::get)
        .build());

    private final Setting<SettingColor> sideColor = sgRender.add(new ColorSetting.Builder()
        .name("side-color")
        .description("Fill color of target blocks.")
        .defaultValue(new SettingColor(51, 148, 219, 50))
        .visible(render::get)
        .build());

    private final Setting<SettingColor> lineColor = sgRender.add(new ColorSetting.Builder()
        .name("line-color")
        .description("Outline color of target blocks.")
        .defaultValue(new SettingColor(51, 148, 219, 200))
        .visible(render::get)
        .build());

    private final Map<class_2338, class_3965> targets = new LinkedHashMap<>();
    private final Map<class_2338, Long> unreachable = new HashMap<>();
    private final Map<class_2338, Integer> attempts = new HashMap<>();

    private class_2338 currentTargetPos;
    private class_2338 primaryGoalPos;
    private long goalStartedAt;
    private boolean weStartedPathing;
    private int repathCooldown;

    private class_243 lastMoveCheckPos;
    private long lastMovedAt;

    private int delayTicks;
    private int rotateHoldTicks;
    private float heldYaw;
    private float heldPitch;
    private boolean hasHeldRot;

    private int strippedCount;
    private boolean warnedNoAxe;
    private boolean notifiedDone;

    public StripWood() {
        super(JewniorAddon.CATEGORY, "StripWood", "Strips wood around/ahead of you (RusherScaffold Expand + smooth rotations) with Baritone pathing.");
    }

    private static boolean hasBaritone() {
        FabricLoader loader = FabricLoader.getInstance();
        return loader.isModLoaded("baritone") || loader.isModLoaded("baritone-meteor");
    }

    @Override
    public void onActivate() {
        targets.clear();
        unreachable.clear();
        attempts.clear();
        currentTargetPos = null;
        primaryGoalPos = null;
        goalStartedAt = 0L;
        weStartedPathing = false;
        repathCooldown = 0;
        lastMoveCheckPos = null;
        lastMovedAt = System.currentTimeMillis();
        delayTicks = 0;
        rotateHoldTicks = 0;
        hasHeldRot = false;
        strippedCount = 0;
        warnedNoAxe = false;
        notifiedDone = false;
    }

    @Override
    public void onDeactivate() {
        cancelOurBaritone();
        targets.clear();
        unreachable.clear();
        attempts.clear();
        currentTargetPos = null;
        primaryGoalPos = null;
        rotateHoldTicks = 0;
        hasHeldRot = false;
    }

    @Override
    public String getInfoString() {
        return strippedCount > 0 ? Integer.toString(strippedCount) : null;
    }

    @EventHandler
    private void onSendMovementPacketsPre(SendMovementPacketsEvent.Pre event) {
        if (mc.field_1724 == null || targets.isEmpty()) return;
        // Never hold rotations while Baritone is actively walking
        if (isBaritoneWalking()) return;
        if (rotate.get() && constantRotate.get() && rotateHoldTicks > 0 && hasHeldRot && !Rotations.rotating) {
            Rotations.rotate(heldYaw, heldPitch, 50);
        }
    }

    @EventHandler
    private void onTick(TickEvent.Pre event) {
        if (mc.field_1724 == null || mc.field_1687 == null || mc.field_1761 == null) return;

        if (delayTicks > 0) delayTicks--;
        if (rotateHoldTicks > 0) rotateHoldTicks--;
        if (repathCooldown > 0) repathCooldown--;
        currentTargetPos = null;
        pruneUnreachable();

        FindItemResult axe = findAxe();
        if (!axe.found()) {
            targets.clear();
            cancelOurBaritone();
            if (!warnedNoAxe) {
                warning("No axe found in hotbar.");
                warnedNoAxe = true;
            }
            return;
        }
        if (!swap.get() && !axe.isMainHand() && !axe.isOffhand()) {
            targets.clear();
            cancelOurBaritone();
            if (!warnedNoAxe) {
                warning("Hold an axe in your hand (or enable swap).");
                warnedNoAxe = true;
            }
            return;
        }
        warnedNoAxe = false;

        computeExpandTargets();

        // While our Baritone path is walking toward a cluster, don't interrupt it on the very first
        // edge log 4 blocks away — let it walk into the cluster until we're close (<= 2.4 blocks)
        // or have a good cluster in reach (>= 5 logs) or Baritone finishes walking.
        if (!targets.isEmpty() && weStartedPathing && isBaritoneWalking() && pauseOnStrip.get()) {
            class_2338 closest = targets.keySet().iterator().next();
            double closestDistSq = mc.field_1724.method_33571().method_1025(class_243.method_24953(closest));
            if (targets.size() < CLUSTER_STOP_THRESHOLD && closestDistSq > CLOSE_STOP_DIST_SQ) {
                // Keep walking into the cluster without interfering
                rotateHoldTicks = 0;
                hasHeldRot = false;
                return;
            }
        }

        if (!targets.isEmpty()) {
            // Pause Baritone once we're actually inside/next to the cluster
            if (useBaritone.get() && pauseOnStrip.get() && weStartedPathing) {
                cancelOurBaritone();
                primaryGoalPos = null;
            }

            // If Baritone is still actively walking (e.g. user's own #goto or pause-on-strip=false),
            // do NOT spoof rotations that fight Baritone's movement!
            boolean baritoneMoving = isBaritoneWalking();
            if (baritoneMoving && rotate.get()) {
                rotateHoldTicks = 0;
                hasHeldRot = false;
                return;
            }

            Map.Entry<class_2338, class_3965> first = null;
            Map.Entry<class_2338, class_3965> second = null;
            for (Map.Entry<class_2338, class_3965> entry : targets.entrySet()) {
                if (first == null) {
                    if (entry.getValue() != null) first = entry;
                } else {
                    second = entry;
                    break;
                }
            }
            if (first == null) return;
            currentTargetPos = first.getKey();

            class_2338 targetPos = first.getKey();
            class_3965 hit = first.getValue();
            class_243 eyes = mc.field_1724.method_33571();

            if (rotate.get()) {
                class_243 aimPoint = rotateStrict.get()
                    ? faceCenter(targetPos, hit.method_17780())
                    : blockCenter(targetPos);
                float[] rots = computeRotations(eyes, aimPoint);
                float targetYaw = rots[0];
                float targetPitch = rots[1];

                float baseYaw = Rotations.rotating ? Rotations.serverYaw : mc.field_1724.method_36454();
                float basePitch = Rotations.rotating ? Rotations.serverPitch : mc.field_1724.method_36455();
                float[] stepped = stepAngle(baseYaw, basePitch, targetYaw, targetPitch, rotateSpeed.get());
                float nextYaw = stepped[0];
                float nextPitch = stepped[1];

                heldYaw = nextYaw;
                heldPitch = nextPitch;
                hasHeldRot = true;
                rotateHoldTicks = constantRotate.get() ? constantTicks.get() : 0;

                class_3965 currentServerCast = raycastSingleBlock(eyes, targetPos, Rotations.serverYaw, Rotations.serverPitch);
                boolean serverAlreadyLooking = currentServerCast != null
                    && (!rotateStrict.get() || currentServerCast.method_17780() == hit.method_17780());

                if (delayTicks > 0) {
                    Rotations.rotate(nextYaw, nextPitch, 50);
                    return;
                }

                if (serverAlreadyLooking) {
                    stripBlock(axe, targetPos, hit);

                    if (second != null && second.getValue() != null) {
                        float[] nextRots = computeRotations(extrapolateEyes(1), second.getValue().method_17784());
                        float[] preStepped = stepAngle(Rotations.serverYaw, Rotations.serverPitch, nextRots[0], nextRots[1], rotateSpeed.get());
                        heldYaw = preStepped[0];
                        heldPitch = preStepped[1];
                        Rotations.rotate(preStepped[0], preStepped[1], 50);
                    } else {
                        Rotations.rotate(nextYaw, nextPitch, 50);
                    }

                    delayTicks = delay.get();
                    repathCooldown = REPATH_COOLDOWN_TICKS;
                    return;
                }

                class_3965 nextCast = raycastSingleBlock(eyes, targetPos, nextYaw, nextPitch);
                boolean nextWillLook = nextCast != null
                    && (!rotateStrict.get() || nextCast.method_17780() == hit.method_17780());

                if (nextWillLook) {
                    final FindItemResult finalAxe = axe;
                    final class_2338 finalPos = targetPos;
                    final class_3965 finalHit = hit;
                    Rotations.rotate(nextYaw, nextPitch, 50, () -> stripBlock(finalAxe, finalPos, finalHit));
                    delayTicks = delay.get();
                    repathCooldown = REPATH_COOLDOWN_TICKS;
                    return;
                }

                Rotations.rotate(nextYaw, nextPitch, 50);
                return;
            }

            if (delayTicks > 0) return;
            stripBlock(axe, targetPos, hit);
            delayTicks = delay.get();
            repathCooldown = REPATH_COOLDOWN_TICKS;
            return;
        }

        // No targets in expand range: immediately release rotation hold so Baritone has 100% clean camera control
        rotateHoldTicks = 0;
        hasHeldRot = false;

        if (!useBaritone.get() || !hasBaritone()) {
            return;
        }
        if (repathCooldown > 0) {
            return;
        }

        IBaritone baritone = getBaritone();
        if (baritone == null) return;

        // Track player movement to detect stuck Baritone goals quickly
        class_243 curPos = new class_243(mc.field_1724.method_23317(), mc.field_1724.method_23318(), mc.field_1724.method_23321());
        if (lastMoveCheckPos == null || curPos.method_1022(lastMoveCheckPos) > 0.35) {
            lastMoveCheckPos = curPos;
            lastMovedAt = System.currentTimeMillis();
        }

        // Don't hijack a user-started Baritone goal
        boolean pathing = baritone.getPathingBehavior().isPathing();
        if (!weStartedPathing && pathing) {
            return;
        }

        if (weStartedPathing) {
            long elapsed = System.currentTimeMillis() - goalStartedAt;
            long stillMs = System.currentTimeMillis() - lastMovedAt;

            if (primaryGoalPos != null && !isStrippable(primaryGoalPos)) {
                primaryGoalPos = null;
                weStartedPathing = false;
            } else if ((!pathing && elapsed > 1000L) || (stillMs > STUCK_TIMEOUT_MS && elapsed > 1500L)) {
                if (primaryGoalPos != null) {
                    unreachable.put(primaryGoalPos, System.currentTimeMillis() + UNREACHABLE_COOLDOWN_MS);
                }
                cancelOurBaritone();
                primaryGoalPos = null;
            } else {
                // Baritone is actively walking cleanly — do not interfere!
                return;
            }
        }

        // Start a fresh GoalComposite of nearby reachable logs that are NOT already in-goal
        List<class_2338> candidates = findBaritoneCandidates();
        if (!candidates.isEmpty()) {
            class_2338 playerFeet = mc.field_1724.method_24515();
            int near = 1;
            List<Goal> goals = new ArrayList<>(candidates.size());
            class_2338 firstValid = null;

            for (class_2338 pos : candidates) {
                GoalNear g = new GoalNear(pos, near);
                if (g.isInGoal(playerFeet.method_10263(), playerFeet.method_10264(), playerFeet.method_10260())) {
                    // Already right next to this log yet computeExpandTargets couldn't hit it -> skip temporarily
                    unreachable.put(pos, System.currentTimeMillis() + UNREACHABLE_COOLDOWN_MS);
                    continue;
                }
                if (firstValid == null) firstValid = pos;
                goals.add(g);
                if (goals.size() >= MAX_COMPOSITE_GOALS) break;
            }

            if (!goals.isEmpty()) {
                primaryGoalPos = firstValid;
                goalStartedAt = System.currentTimeMillis();
                lastMoveCheckPos = curPos;
                lastMovedAt = goalStartedAt;
                notifiedDone = false;
                Goal goal = goals.size() == 1 ? goals.get(0) : new GoalComposite(goals.toArray(new Goal[0]));
                baritone.getCustomGoalProcess().setGoalAndPath(goal);
                weStartedPathing = true;
                return;
            }
        }

        cancelOurBaritone();
        if (!notifiedDone) {
            info("Finished stripping wood (%d blocks).", strippedCount);
            notifiedDone = true;
        }
        if (autoDisable.get()) {
            toggle();
        }
    }

    private void stripBlock(FindItemResult axe, class_2338 pos, class_3965 hit) {
        if (mc.field_1724 == null || mc.field_1687 == null || mc.field_1761 == null) return;

        class_1268 hand = axe.isOffhand() ? class_1268.field_5810 : class_1268.field_5808;
        boolean swapped = false;
        if (hand == class_1268.field_5808 && !axe.isMainHand()) {
            InvUtils.swap(axe.slot(), silent.get());
            swapped = true;
        }

        class_1269 result = mc.field_1761.method_2896(mc.field_1724, hand, hit);
        if (result.method_23665()) {
            mc.field_1724.method_6104(hand);
        }

        if (swapped && silent.get()) {
            InvUtils.swapBack();
        }

        notifiedDone = false;
        int tries = attempts.getOrDefault(pos, 0) + 1;
        if (!isStrippable(pos)) {
            strippedCount++;
            attempts.remove(pos);
            if (pos.equals(primaryGoalPos)) primaryGoalPos = null;
        } else if (tries >= MAX_ATTEMPTS_PER_BLOCK) {
            attempts.remove(pos);
            unreachable.put(pos, System.currentTimeMillis() + UNREACHABLE_COOLDOWN_MS);
            if (pos.equals(primaryGoalPos)) primaryGoalPos = null;
        } else {
            attempts.put(pos, tries);
        }
    }

    private void computeExpandTargets() {
        targets.clear();

        int baseX = class_3532.method_15357(mc.field_1724.method_23317());
        int baseY = class_3532.method_15357(mc.field_1724.method_23318());
        int baseZ = class_3532.method_15357(mc.field_1724.method_23321());
        ISelection[] selections = getActiveSelections();

        class_243 eyes = mc.field_1724.method_33571();
        Map<class_2338, class_3965> sorted = new TreeMap<>(Comparator.comparingDouble(
            p -> p.method_19770(eyes)));

        class_2338 under = new class_2338(baseX, baseY - 1, baseZ);
        tryAddTarget(under, selections, sorted);

        if (!expand.get() || (whileMoving.get() && !hasHorizontalInput())) {
            targets.putAll(sorted);
            return;
        }

        int range = expandRange.get();
        int vRange = verticalExpand.get();

        if (onlyForward.get()) {
            class_2350 facing = mc.field_1724.method_5735();
            for (int i = 0; i <= range; i++) {
                for (int dy = -1; dy <= vRange; dy++) {
                    class_2338 p = new class_2338(
                        baseX + facing.method_10148() * i,
                        baseY + dy,
                        baseZ + facing.method_10165() * i
                    );
                    tryAddTarget(p, selections, sorted);
                }
            }
        } else {
            for (int ox = -range; ox <= range; ox++) {
                for (int oz = -range; oz <= range; oz++) {
                    if (ox * ox + oz * oz > range * range) continue;
                    for (int dy = -1; dy <= vRange; dy++) {
                        class_2338 p = new class_2338(baseX + ox, baseY + dy, baseZ + oz);
                        tryAddTarget(p, selections, sorted);
                    }
                }
            }
        }

        targets.putAll(sorted);
    }

    private void tryAddTarget(class_2338 pos, ISelection[] selections, Map<class_2338, class_3965> out) {
        if (out.containsKey(pos) || unreachable.containsKey(pos)) return;
        if (selections != null && !isInSelections(pos, selections)) return;
        if (!isStrippable(pos)) return;
        class_3965 hit = findHit(pos);
        if (hit != null) {
            out.put(pos, hit);
        }
    }

    private class_3965 findHit(class_2338 pos) {
        if (!mc.field_1687.method_8621().method_11952(pos)) return null;

        class_243 eyes = mc.field_1724.method_33571();
        double maxReach = mc.field_1724.method_55754();
        class_3965 best = null;
        double bestDist = maxReach;

        for (class_2350 face : class_2350.values()) {
            if (strictDir.get() && !isFaceVisible(pos, face)) continue;

            class_243 hitPos = faceCenter(pos, face);
            double dist = eyes.method_1022(hitPos);
            if (dist > bestDist) continue;

            if (raytrace.get()) {
                class_3965 cast = mc.field_1687.method_17742(new class_3959(
                    eyes, hitPos, class_3959.class_3960.field_17559, class_3959.class_242.field_1348, mc.field_1724));
                if (cast != null && cast.method_17783() == class_239.class_240.field_1332
                    && (!cast.method_17777().equals(pos) || cast.method_17780() != face)) {
                    continue;
                }
            }

            bestDist = dist;
            best = new class_3965(hitPos, face, pos, false);
        }
        return best;
    }

    private List<class_2338> findBaritoneCandidates() {
        class_243 eyes = mc.field_1724.method_33571();
        ISelection[] selections = getActiveSelections();
        List<class_2338> found = new ArrayList<>();
        class_2338.class_2339 cursor = new class_2338.class_2339();

        if (selections != null && selections.length > 0) {
            for (ISelection sel : selections) {
                class_2338 min = sel.min();
                class_2338 max = sel.max();
                for (int x = min.method_10263(); x <= max.method_10263(); x++) {
                    for (int z = min.method_10260(); z <= max.method_10260(); z++) {
                        for (int y = min.method_10264(); y <= max.method_10264(); y++) {
                            cursor.method_10103(x, y, z);
                            if (unreachable.containsKey(cursor)) continue;
                            if (isStrippable(cursor)) {
                                found.add(cursor.method_10062());
                            }
                        }
                    }
                }
            }
        } else {
            int rH = scanRadius.get();
            int rV = verticalRadius.get();
            class_2338 origin = mc.field_1724.method_24515();
            int ox = origin.method_10263();
            int oy = origin.method_10264();
            int oz = origin.method_10260();

            for (int dx = -rH; dx <= rH; dx++) {
                for (int dz = -rH; dz <= rH; dz++) {
                    for (int dy = -rV; dy <= rV; dy++) {
                        cursor.method_10103(ox + dx, oy + dy, oz + dz);
                        if (unreachable.containsKey(cursor)) continue;
                        if (isStrippable(cursor)) {
                            found.add(cursor.method_10062());
                        }
                    }
                }
            }
        }

        found.sort(Comparator.comparingDouble(p -> p.method_19770(eyes)));
        return found;
    }

    private boolean isStrippable(class_2338 pos) {
        class_2248 block = mc.field_1687.method_8320(pos).method_26204();
        String path = class_7923.field_41175.method_10221(block).method_12832();
        if (path.startsWith("stripped_")) return false;
        if (path.endsWith("_log") || path.endsWith("_stem")) return true;
        return includeWoodAndBamboo.get()
            && (path.endsWith("_wood") || path.endsWith("_hyphae") || path.equals("bamboo_block"));
    }

    private boolean isFaceVisible(class_2338 pos, class_2350 face) {
        class_265 shape = mc.field_1687.method_8320(pos).method_26218(mc.field_1687, pos);
        class_238 blockBox = shape.method_1110()
            ? new class_238(pos)
            : shape.method_1096(pos.method_10263(), pos.method_10264(), pos.method_10260()).method_1107();

        double px = mc.field_1724.method_23317();
        double py = mc.field_1724.method_23318();
        double pz = mc.field_1724.method_23321();
        class_238 eyeBox = new class_238(px, py + 0.4, pz, px, py + 1.62, pz);

        if (eyeBox.method_994(blockBox)) return true;

        return switch (face) {
            case field_11033 -> eyeBox.field_1322 <= blockBox.field_1322; // DOWN
            case field_11036 -> eyeBox.field_1325 >= blockBox.field_1325; // UP
            case field_11043 -> eyeBox.field_1321 <= blockBox.field_1321; // NORTH
            case field_11035 -> eyeBox.field_1324 >= blockBox.field_1324; // SOUTH
            case field_11039 -> eyeBox.field_1323 <= blockBox.field_1323; // WEST
            case field_11034 -> eyeBox.field_1320 >= blockBox.field_1320; // EAST
        };
    }

    private class_3965 raycastSingleBlock(class_243 eyes, class_2338 pos, float yaw, float pitch) {
        class_243 lookVec = class_243.method_1030(pitch, yaw);
        double dist = eyes.method_1022(class_243.method_24953(pos)) + 0.5;
        class_243 end = eyes.method_1019(lookVec.method_1021(dist));
        class_2680 state = mc.field_1687.method_8320(pos);
        class_265 shape = state.method_26218(mc.field_1687, pos);
        if (shape.method_1110()) shape = class_259.method_1077();
        return shape.method_1092(eyes, end, pos);
    }

    private class_243 extrapolateEyes(int ticks) {
        class_243 eyes = mc.field_1724.method_33571();
        class_243 vel = mc.field_1724.method_18798();
        return eyes.method_1031(vel.field_1352 * ticks, 0.0, vel.field_1350 * ticks);
    }

    private static float[] computeRotations(class_243 from, class_243 to) {
        double dx = to.field_1352 - from.field_1352;
        double dy = to.field_1351 - from.field_1351;
        double dz = to.field_1350 - from.field_1350;
        double horiz = Math.sqrt(dx * dx + dz * dz);
        float yaw = class_3532.method_15393((float) (Math.toDegrees(Math.atan2(dz, dx)) - 90.0));
        float pitch = class_3532.method_15363((float) -Math.toDegrees(Math.atan2(dy, horiz)), -90.0F, 90.0F);
        return new float[] { yaw, pitch };
    }

    private static float[] stepAngle(float curYaw, float curPitch, float targetYaw, float targetPitch, int maxDeg) {
        float step = Math.max(1.0F, (float) maxDeg);
        float dYaw = class_3532.method_15393(targetYaw - curYaw);
        float dPitch = targetPitch - curPitch;
        float outYaw = curYaw + class_3532.method_15363(dYaw, -step, step);
        float outPitch = class_3532.method_15363(curPitch + class_3532.method_15363(dPitch, -step, step), -90.0F, 90.0F);
        return new float[] { outYaw, outPitch };
    }

    private class_243 blockCenter(class_2338 pos) {
        class_265 shape = mc.field_1687.method_8320(pos).method_26218(mc.field_1687, pos);
        class_238 box = shape.method_1110() ? class_259.method_1077().method_1107() : shape.method_1107();
        return box.method_996(pos).method_1005();
    }

    private class_243 faceCenter(class_2338 pos, class_2350 face) {
        class_265 shape = mc.field_1687.method_8320(pos).method_26218(mc.field_1687, pos);
        class_238 box = shape.method_1110() ? class_259.method_1077().method_1107() : shape.method_1107();
        class_238 worldBox = box.method_996(pos);
        class_243 center = worldBox.method_1005();
        class_2350.class_2351 axis = face.method_10166();
        double halfExtent = (worldBox.method_990(axis) - worldBox.method_1001(axis)) / 2.0;
        return center.method_1031(
            face.method_10148() * halfExtent,
            face.method_10164() * halfExtent,
            face.method_10165() * halfExtent
        );
    }

    private boolean hasHorizontalInput() {
        return mc.field_1690.field_1894.method_1434()
            || mc.field_1690.field_1881.method_1434()
            || mc.field_1690.field_1913.method_1434()
            || mc.field_1690.field_1849.method_1434();
    }

    private FindItemResult findAxe() {
        return InvUtils.findInHotbar(stack -> !stack.method_7960() && stack.method_7909() instanceof class_1743);
    }

    private ISelection[] getActiveSelections() {
        if (!useSelection.get() || !hasBaritone()) return null;
        IBaritone baritone = getBaritone();
        if (baritone == null || baritone.getSelectionManager() == null) return null;
        ISelection[] selections = baritone.getSelectionManager().getSelections();
        return selections != null && selections.length > 0 ? selections : null;
    }

    private static boolean isInSelections(class_2338 pos, ISelection[] selections) {
        int x = pos.method_10263();
        int y = pos.method_10264();
        int z = pos.method_10260();
        for (ISelection sel : selections) {
            class_2338 min = sel.min();
            class_2338 max = sel.max();
            if (x >= min.method_10263() && x <= max.method_10263()
                && y >= min.method_10264() && y <= max.method_10264()
                && z >= min.method_10260() && z <= max.method_10260()) {
                return true;
            }
        }
        return false;
    }

    private static boolean isBaritoneWalking() {
        if (!hasBaritone()) return false;
        IBaritone baritone = getBaritone();
        return baritone != null && baritone.getPathingBehavior().isPathing();
    }

    private static IBaritone getBaritone() {
        try {
            return BaritoneAPI.getProvider().getPrimaryBaritone();
        } catch (Throwable ignored) {
            return null;
        }
    }

    private void cancelOurBaritone() {
        if (!weStartedPathing) return;
        weStartedPathing = false;
        IBaritone baritone = getBaritone();
        if (baritone != null) {
            baritone.getPathingBehavior().cancelEverything();
        }
    }

    private void pruneUnreachable() {
        if (unreachable.isEmpty()) return;
        long now = System.currentTimeMillis();
        Iterator<Map.Entry<class_2338, Long>> it = unreachable.entrySet().iterator();
        while (it.hasNext()) {
            if (it.next().getValue() <= now) {
                it.remove();
            }
        }
    }

    @EventHandler
    private void onRender3D(Render3DEvent event) {
        if (!render.get() || targets.isEmpty()) return;
        for (Map.Entry<class_2338, class_3965> entry : targets.entrySet()) {
            if (entry.getValue() == null) continue;
            class_2338 pos = entry.getKey();
            ShapeMode mode = pos.equals(currentTargetPos) ? shapeMode.get() : ShapeMode.Lines;
            event.renderer.box(pos, sideColor.get(), lineColor.get(), mode, 0);
        }
    }
}
