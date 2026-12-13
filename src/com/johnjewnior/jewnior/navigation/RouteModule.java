package com.johnjewnior.jewnior.navigation;

import com.johnjewnior.jewnior.JewniorAddon;
import java.util.ArrayDeque;
import java.util.Deque;
import meteordevelopment.meteorclient.events.world.TickEvent;
import meteordevelopment.meteorclient.settings.BoolSetting;
import meteordevelopment.meteorclient.settings.DoubleSetting;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.class_2338;
import net.minecraft.class_638;
import net.minecraft.class_746;

public abstract class RouteModule extends Module {
    private static final int CAPACITY = 128;
    protected final Setting<Boolean> currentY;
    private final Setting<Double> tolerance;
    private final Deque<Stop> queue;
    private class_638 world;
    private class_746 player;
    private boolean preserveQueue;
    protected Stop stop;
    protected boolean paused;

    protected RouteModule(String name, String description, double defaultTol, double maxTol) {
        super(JewniorAddon.CATEGORY, name, description);
        this.currentY = this.settings.getDefaultGroup().add(new BoolSetting.Builder()
            .name("current-y")
            .description("Use your current altitude for new destinations.")
            .defaultValue(true)
            .build());
        this.queue = new ArrayDeque<>();
        this.runInMainMenu = true;
        this.tolerance = this.settings.getDefaultGroup().add(new DoubleSetting.Builder()
            .name("arrival-tolerance")
            .description("Distance from the destination that counts as arrival, in blocks.")
            .defaultValue(defaultTol)
            .range(0.5, maxTol)
            .sliderRange(0.5, maxTol)
            .build());
    }

    public final boolean go(int x, int y, int z, boolean hasY, boolean queueOnly) {
        if (this.mc.field_1724 == null || this.mc.field_1687 == null) {
            this.warning("Join a world before adding a destination.");
            return false;
        }
        if (!queueOnly || !this.sameWorld()) {
            this.cancel();
        }
        if (this.size() >= CAPACITY) {
            this.warning("Queue full (%d destinations).", CAPACITY);
            return false;
        }
        this.world = this.mc.field_1687;
        this.player = this.mc.field_1724;
        this.queue.addLast(this.createStop(x, y, z, hasY));
        if (!queueOnly || this.startWhenQueued()) {
            this.enable();
        } else {
            this.info("Destination queued (%d remaining).", this.size());
        }
        return true;
    }

    private boolean sameWorld() {
        return this.world != null && this.world == this.mc.field_1687 && this.player == this.mc.field_1724;
    }

    public final int size() {
        return this.sameWorld() ? this.queue.size() + (this.stop == null ? 0 : 1) : 0;
    }

    public final void start() {
        if (this.isActive()) return;
        this.enable();
    }

    public final void skip() {
        if (this.isActive() && this.stop != null && this.sameWorld()) {
            this.advance();
        }
    }

    public final void cancel() {
        if (this.isActive()) {
            this.disable();
        } else {
            this.clear();
        }
    }

    public final void resume() {
        if (this.paused && this.sameWorld()) {
            this.beginCurrentStop();
        }
    }

    @Override
    public final void onActivate() {
        if (!this.sameWorld() || this.queue.isEmpty()) {
            if (this.mc.field_1724 != null) {
                this.warning("Choose a destination on Xaero's map or use .elytrapath.");
            }
            this.disable();
            return;
        }
        try {
            this.prepareRoute();
        } catch (LinkageError | RuntimeException t) {
            this.warning("%s", RouteModule.reason(t));
            this.preserveQueue = true;
            this.disable();
            return;
        }
        this.advance();
    }

    @Override
    public final void onDeactivate() {
        try {
            this.stopLeg();
            this.releaseRoute();
        } finally {
            this.stop = null;
            this.paused = false;
            if (!this.preserveQueue) {
                this.clear();
            }
            this.preserveQueue = false;
        }
    }

    private void clear() {
        this.queue.clear();
        this.world = null;
        this.player = null;
    }

    private void advance() {
        this.stopLeg();
        this.stop = this.queue.pollFirst();
        if (this.stop == null) {
            this.info("Route complete.");
            this.disable();
            this.onRouteComplete();
        } else if (!this.arrived()) {
            this.beginCurrentStop();
        }
    }

    protected void onRouteComplete() {
    }

    private void beginCurrentStop() {
        try {
            this.paused = false;
            this.startLeg();
        } catch (LinkageError | RuntimeException t) {
            this.pause(RouteModule.reason(t));
        }
    }

    protected final void pause(String reason) {
        this.stopLeg();
        this.paused = true;
        this.warning("%s The route is paused. Use Resume or Skip to continue.", reason);
    }

    private static String reason(Throwable t) {
        return t.getMessage() == null ? t.getClass().getSimpleName() : t.getMessage();
    }

    @EventHandler(priority = 100)
    private void onRouteTick(TickEvent.Pre event) {
        if (!this.sameWorld()) {
            this.cancel();
        } else if (this.stop != null && this.arrived()) {
            this.advance();
        } else if (this.stop != null && !this.paused) {
            this.tickLeg();
        }
    }

    private boolean arrived() {
        class_2338 pos = this.stop.position();
        double dx = this.targetX() - this.player.method_23317();
        double dz = this.targetZ() - this.player.method_23321();
        double tol = this.tolerance.get();
        return dx * dx + dz * dz <= tol * tol
            && (!this.stop.checkY() || Math.abs(this.player.method_23318() - (double) pos.method_10264()) <= tol);
    }

    protected final double targetX() {
        return (double) this.stop.position().method_10263() + 0.5;
    }

    protected final double targetZ() {
        return (double) this.stop.position().method_10260() + 0.5;
    }

    @Override
    public final String getInfoString() {
        return this.size() == 0 ? null : (this.paused ? "Paused " : "") + this.size() + " stops";
    }

    protected abstract Stop createStop(int x, int y, int z, boolean hasY);

    protected abstract boolean startWhenQueued();

    protected abstract void prepareRoute();

    protected abstract void startLeg();

    protected abstract void tickLeg();

    protected abstract void stopLeg();

    protected abstract void releaseRoute();

    protected record Stop(class_2338 position, boolean checkY) {
    }
}
