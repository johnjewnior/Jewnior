package com.johnjewnior.jewnior.mixin;

import net.minecraft.class_2338;
import net.minecraft.class_2877;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Mixin(value = class_2877.class, remap = false)
public abstract class SignDatePlaceholderMixin {
    @Unique
    private static final Pattern JEWNIOR_CUSTOM_DATE = Pattern.compile("%date:([^%]+)%|\\{date:([^}]+)\\}", Pattern.CASE_INSENSITIVE);
    @Unique
    private static final Pattern JEWNIOR_TOKEN = Pattern.compile("%(date|time|day|month|year|yy)%|\\{(date|time|day|month|year|yy)\\}", Pattern.CASE_INSENSITIVE);
    @Unique
    private static final DateTimeFormatter DEFAULT_DATE = DateTimeFormatter.ofPattern("MM/dd/yy");
    @Unique
    private static final DateTimeFormatter DEFAULT_TIME = DateTimeFormatter.ofPattern("HH:mm");

    @Shadow
    @Final
    private String[] field_13100;

    @Inject(method = "<init>(Lnet/minecraft/class_2338;ZLjava/lang/String;Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;)V", at = @At("TAIL"))
    private void jewnior$applyDatePlaceholders(class_2338 pos, boolean front, String line1, String line2, String line3, String line4, CallbackInfo ci) {
        if (field_13100 == null) return;
        LocalDateTime now = null;
        for (int i = 0; i < field_13100.length; i++) {
            String line = field_13100[i];
            if (line == null || (line.indexOf('%') < 0 && line.indexOf('{') < 0)) continue;
            if (now == null) now = LocalDateTime.now();
            field_13100[i] = jewnior$replacePlaceholders(line, now);
        }
    }

    @Unique
    private static String jewnior$replacePlaceholders(String input, LocalDateTime now) {
        String out = input;

        Matcher customMatcher = JEWNIOR_CUSTOM_DATE.matcher(out);
        if (customMatcher.find()) {
            StringBuilder sb = new StringBuilder();
            do {
                String fmt = customMatcher.group(1) != null ? customMatcher.group(1) : customMatcher.group(2);
                String replacement;
                try {
                    replacement = now.format(DateTimeFormatter.ofPattern(fmt));
                } catch (IllegalArgumentException ignored) {
                    replacement = customMatcher.group(0);
                }
                customMatcher.appendReplacement(sb, Matcher.quoteReplacement(replacement));
            } while (customMatcher.find());
            customMatcher.appendTail(sb);
            out = sb.toString();
        }

        Matcher tokenMatcher = JEWNIOR_TOKEN.matcher(out);
        if (tokenMatcher.find()) {
            StringBuilder sb = new StringBuilder();
            do {
                String key = (tokenMatcher.group(1) != null ? tokenMatcher.group(1) : tokenMatcher.group(2)).toLowerCase(Locale.ROOT);
                String replacement = switch (key) {
                    case "date" -> now.format(DEFAULT_DATE);
                    case "time" -> now.format(DEFAULT_TIME);
                    case "day" -> String.format("%02d", now.getDayOfMonth());
                    case "month" -> String.format("%02d", now.getMonthValue());
                    case "year" -> String.valueOf(now.getYear());
                    case "yy" -> String.format("%02d", now.getYear() % 100);
                    default -> tokenMatcher.group(0);
                };
                tokenMatcher.appendReplacement(sb, Matcher.quoteReplacement(replacement));
            } while (tokenMatcher.find());
            tokenMatcher.appendTail(sb);
            out = sb.toString();
        }

        return out;
    }
}
