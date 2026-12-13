package com.johnjewnior.jewnior.navigation;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.class_2338;
import xaero.common.minimap.waypoints.Waypoint;
import xaero.hud.minimap.BuiltInHudModules;
import xaero.hud.minimap.module.MinimapSession;
import xaero.hud.minimap.waypoint.WaypointColor;
import xaero.hud.minimap.waypoint.WaypointPurpose;
import xaero.hud.minimap.waypoint.set.WaypointSet;
import xaero.hud.minimap.world.MinimapWorld;
import xaero.hud.minimap.world.MinimapWorldManager;
import xaero.hud.minimap.world.container.MinimapWorldRootContainer;

/**
 * Xaero's Minimap bridge for BedWaypoint. Only loaded when Xaero's Minimap is installed.
 */
public final class RespawnWaypoints {
    private RespawnWaypoints() {
    }

    /** Returns null on success, or an error message if it failed. */
    public static String set(class_2338 pos, String name, String initials, String color, boolean removeOld) {
        MinimapSession session = BuiltInHudModules.MINIMAP.getCurrentSession();
        if (session == null) {
            return "no Xaero's Minimap session";
        }
        session.getWorldStateUpdater().update();
        MinimapWorldManager manager = session.getWorldManager();
        MinimapWorld target = manager.getAutoWorld();
        if (target == null) {
            target = manager.getCurrentWorld();
        }
        if (target == null) {
            return "no Xaero's Minimap world";
        }
        if (removeOld) {
            MinimapWorldRootContainer root = target.getContainer().getRoot();
            for (MinimapWorld world : root.getAllWorldsIterable()) {
                boolean removed = false;
                for (WaypointSet set : world.getIterableWaypointSets()) {
                    List<Waypoint> old = new ArrayList<>();
                    for (Waypoint wp : set.getWaypoints()) {
                        if (name.equals(wp.getName()) && initials.equals(wp.getInitials())) {
                            old.add(wp);
                        }
                    }
                    if (!old.isEmpty()) {
                        set.removeAll(old);
                        removed = true;
                    }
                }
                if (removed && world != target) {
                    save(session, world);
                }
            }
        }
        WaypointSet set = target.getCurrentWaypointSet();
        if (set == null) {
            return "no waypoint set";
        }
        double div = session.getDimensionHelper().getDimensionDivision(target);
        WaypointColor waypointColor;
        try {
            waypointColor = WaypointColor.valueOf(color.toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            waypointColor = WaypointColor.AQUA;
        }
        set.add(new Waypoint((int) Math.floor(pos.method_10263() * div), pos.method_10264(),
                (int) Math.floor(pos.method_10260() * div),
                name, initials, waypointColor, WaypointPurpose.NORMAL), true);
        save(session, target);
        return null;
    }

    private static void save(MinimapSession session, MinimapWorld world) {
        try {
            session.getWorldManagerIO().saveWorld(world);
        } catch (IOException ignored) {
        }
    }
}
