package com.johnjewnior.jewnior.navigation;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import meteordevelopment.meteorclient.commands.Command;
import meteordevelopment.meteorclient.commands.arguments.WaypointArgumentType;
import meteordevelopment.meteorclient.systems.waypoints.Waypoint;
import meteordevelopment.meteorclient.utils.world.Dimension;
import net.minecraft.class_1937;
import net.minecraft.class_2172;
import net.minecraft.class_2338;
import net.minecraft.class_5321;

public final class RouteCommand extends Command {
    private final RouteModule route;

    public RouteCommand(String name, RouteModule route) {
        super(name, "Start, queue, or control an Elytra flight route.");
        this.route = route;
    }

    @Override
    public void build(LiteralArgumentBuilder<class_2172> builder) {
        builder.then(this.destination("here", false));
        builder.then(this.destination("queue", true));
        builder.then(literal("start").executes(ctx -> {
            this.route.start();
            return SINGLE_SUCCESS;
        }));
        builder.then(literal("resume").executes(ctx -> {
            this.route.resume();
            return SINGLE_SUCCESS;
        }));
        builder.then(literal("skip").executes(ctx -> {
            this.route.skip();
            return SINGLE_SUCCESS;
        }));
        builder.then(literal("cancel").executes(ctx -> {
            this.route.cancel();
            return SINGLE_SUCCESS;
        }));
    }

    private LiteralArgumentBuilder<class_2172> destination(String name, boolean queueOnly) {
        return literal(name)
            .then(argument("x", IntegerArgumentType.integer(-30000000, 30000000))
                .then(argument("y", IntegerArgumentType.integer(-2048, 2048))
                    .then(argument("z", IntegerArgumentType.integer(-30000000, 30000000))
                        .executes(ctx -> this.route.go(
                            IntegerArgumentType.getInteger(ctx, "x"),
                            IntegerArgumentType.getInteger(ctx, "y"),
                            IntegerArgumentType.getInteger(ctx, "z"),
                            true,
                            queueOnly
                        ) ? SINGLE_SUCCESS : 0))))
            .then(literal("waypoint")
                .then(argument("waypoint", WaypointArgumentType.create())
                    .executes(ctx -> {
                        Waypoint wp = WaypointArgumentType.get(ctx);
                        if (mc.field_1687 == null || !inCurrentDimension(wp.dimension.get().name())) {
                            warning("Choose a waypoint from your current dimension.");
                            return 0;
                        }
                        class_2338 pos = wp.getPos();
                        return this.route.go(pos.method_10263(), pos.method_10264(), pos.method_10260(), true, queueOnly) ? SINGLE_SUCCESS : 0;
                    })));
    }

    private static boolean inCurrentDimension(String name) {
        class_5321<class_1937> dim = mc.field_1687.method_27983();
        return switch (name) {
            case "Overworld" -> dim.equals(class_1937.field_25179);
            case "Nether" -> dim.equals(class_1937.field_25180);
            case "End" -> dim.equals(class_1937.field_25181);
            default -> false;
        };
    }
}
