package com.johnjewnior.jewnior.gui;

import java.util.concurrent.ThreadLocalRandom;
import net.minecraft.class_1109;
import net.minecraft.class_1144;
import net.minecraft.class_310;
import net.minecraft.class_3414;
import net.minecraft.class_3417;

final class CrazyHacksGuiSounds {
    private static long lastScroll;
    private static long lastHover;
    private static long lastType;

    private CrazyHacksGuiSounds() {
    }

    static void open() {
        play(class_3417.field_15015.comp_349(), 1.25f, 0.25f);
    }

    static void toggle(boolean on) {
        play(class_3417.field_15015.comp_349(), on ? 1.45f : 0.9f, 0.4f);
    }

    static void expand(boolean open) {
        play(class_3417.field_15015.comp_349(), open ? 1.8f : 1.6f, 0.2f);
    }

    static void click() {
        play(class_3417.field_15015.comp_349(), 1.65f + jitter(0.1f), 0.22f);
    }

    static void scroll() {
        long now = System.currentTimeMillis();
        if (now - lastScroll < 45L) {
            return;
        }
        lastScroll = now;
        play(class_3417.field_15204.comp_349(), 1.9f + jitter(0.2f), 0.12f);
    }

    static void hover() {
        long now = System.currentTimeMillis();
        if (now - lastHover < 55L) {
            return;
        }
        lastHover = now;
        play(class_3417.field_15204.comp_349(), 2.0f + jitter(0.1f), 0.06f);
    }

    static void type() {
        long now = System.currentTimeMillis();
        if (now - lastType < 35L) {
            return;
        }
        lastType = now;
        play(class_3417.field_15015.comp_349(), 2.0f + jitter(0.15f), 0.09f);
    }

    private static float jitter(float range) {
        return (ThreadLocalRandom.current().nextFloat() - 0.5f) * range;
    }

    private static void play(class_3414 event, float pitch, float volume) {
        class_310 client = class_310.method_1551();
        if (client != null) {
            class_1144 soundManager = client.method_1483();
            if (soundManager != null) {
                soundManager.method_4873(class_1109.method_4757(event, pitch, volume));
            }
        }
    }
}
