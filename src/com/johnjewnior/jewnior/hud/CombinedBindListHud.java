package com.johnjewnior.jewnior.hud;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import com.johnjewnior.jewnior.JewniorAddon;
import com.johnjewnior.jewnior.integration.LambdaModuleBridge;
import com.johnjewnior.jewnior.integration.LambdaSupport;
import com.johnjewnior.jewnior.integration.RusherModuleBridge;
import com.johnjewnior.jewnior.integration.RusherSupport;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;
import meteordevelopment.meteorclient.MeteorClient;
import meteordevelopment.meteorclient.settings.*;
import meteordevelopment.meteorclient.systems.hud.HudElement;
import meteordevelopment.meteorclient.systems.hud.HudElementInfo;
import meteordevelopment.meteorclient.systems.hud.HudRenderer;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.systems.modules.Modules;
import meteordevelopment.meteorclient.utils.render.color.Color;
import meteordevelopment.meteorclient.utils.render.color.SettingColor;

public final class CombinedBindListHud extends HudElement {
    public static final HudElementInfo<CombinedBindListHud> INFO = new HudElementInfo<>(JewniorAddon.HUD_GROUP,
        "combined-bind-list", "CombinedBindList", "Shows RusherHack, Meteor, and Lambda modules together.", CombinedBindListHud::new);

    public enum CaseType { Default, Lowercase, Uppercase }
    public enum KeyBracketsStyle { Square, Round, Curly, Angle, Pipe, None }
    public enum MetaBracketsStyle { Round, Square, Curly, Angle, Pipe, None }

    private final SettingGroup sgDisplay = settings.getDefaultGroup();
    private final SettingGroup sgKeys = settings.createGroup("Keys");
    private final SettingGroup sgMetadata = settings.createGroup("Metadata");
    private final SettingGroup sgColors = settings.createGroup("Colors");

    private final Setting<CaseType> caseSetting = enumSetting(sgDisplay, "Case", CaseType.Default);
    private final Setting<CaseType> keyCase = enumSetting(sgKeys, "KeyCase", CaseType.Default);
    private final Setting<CaseType> metaCase = enumSetting(sgMetadata, "MetaCase", CaseType.Default);
    private final Setting<Boolean> showKeys = bool(sgKeys, "ShowKeys", true);
    private final Setting<Boolean> rawKeys = bool(sgKeys, "RawKeys", false);
    private final Setting<Boolean> activeUnbound = bool(sgDisplay, "ActiveUnbound", false);
    private final Setting<Boolean> boundAsUnbound = bool(sgDisplay, "BoundAsUnbound", false);
    private final Setting<Boolean> hideBounded = bool(sgDisplay, "HideBounded", false);
    private final Setting<Boolean> hideActive = bool(sgDisplay, "HideActive", false);
    private final Setting<Boolean> hideInactive = bool(sgDisplay, "HideInactive", false);
    private final Setting<Boolean> boundedMeta = bool(sgMetadata, "BoundedMeta", false);
    private final Setting<Boolean> unboundMeta = bool(sgMetadata, "UnboundMeta", false);
    private final Setting<Boolean> stateKeys = bool(sgKeys, "StateKeys", false);
    private final Setting<Boolean> stateBMeta = bool(sgMetadata, "StateBMeta", true);
    private final Setting<Boolean> useStateBrackets = bool(sgKeys, "StateBrackets", true);
    private final Setting<Boolean> stateMBrackets = bool(sgMetadata, "StateMBrackets", true);
    private final Setting<KeyBracketsStyle> keyBStyle = enumSetting(sgKeys, "KeyBStyle", KeyBracketsStyle.Square);
    private final Setting<MetaBracketsStyle> metaBStyle = enumSetting(sgMetadata, "MetaBStyle", MetaBracketsStyle.Round);

    private final Setting<SettingColor> enabledColor = color("Enabled", new SettingColor(0, 255, 0));
    private final Setting<SettingColor> disabledColor = color("Disabled", new SettingColor(255, 0, 0));
    private final Setting<SettingColor> unboundColor = color("Unbound", new SettingColor(0, 255, 255));
    private final Setting<SettingColor> keybindsColor = color("Keybinds", new SettingColor(255, 255, 255));
    private final Setting<SettingColor> bracketsColor = color("Brackets", new SettingColor(0, 0, 255));
    private final Setting<SettingColor> mBoundColor = color("MBound", new SettingColor(255, 255, 0));
    private final Setting<SettingColor> mUnboundColor = color("MUnbound", new SettingColor(255, 255, 0));
    private final Setting<SettingColor> mBrackets = color("MBrackets", new SettingColor(0, 0, 255));
    private final Setting<SettingColor> mUBrackets = color("MUBrackets", new SettingColor(0, 0, 255));

    private final List<Holder> holders = new ArrayList<>();
    private final List<Row> rows = new ArrayList<>();
    private final Map<String, Row> activeRows = new LinkedHashMap<>();
    private final Map<String, Double> animProgress = new HashMap<>();
    private Set<String> hidden = Set.of();
    private Set<String> hiddenMetadata = Set.of();
    private long lastRenderNanos;

    public CombinedBindListHud() {
        super(INFO);
        setSize(150, 20);
        hidden = loadList("combinedbindlist.json");
        hiddenMetadata = loadList("combinedbindlist_metadata.json");
    }

    @Override public void tick(HudRenderer renderer) {
        holders.clear();
        for (Module module : Modules.get().getAll()) {
            holders.add(new Holder(module.title, module.name, module.keybind.isSet() ? module.keybind.toString() : "",
                module.getInfoString(), module.isActive(), false, "meteor"));
        }
        for (RusherModuleBridge.Entry entry : RusherSupport.entries()) {
            holders.add(new Holder(entry.name(), entry.name(), entry.key(), entry.metadata(), entry.enabled(), entry.hidden(), "rusher"));
        }
        for (LambdaModuleBridge.Entry entry : LambdaSupport.entries()) {
            holders.add(new Holder(entry.name(), entry.name(), entry.key(), entry.metadata(), entry.enabled(), entry.hidden(), "lambda"));
        }

        Set<String> presentKeys = new HashSet<>();
        for (Holder holder : holders) {
            boolean bound = hasKey(holder.key);
            if (holder.hidden || hidden.contains(holder.id) || hidden.contains(holder.id + "_" + holder.source)) continue;
            if (bound && (hideBounded.get() || (hideActive.get() && holder.enabled) || (hideInactive.get() && !holder.enabled))) continue;
            if (!bound && !(activeUnbound.get() && holder.enabled)) continue;

            String rowKey = holder.id + "_" + holder.source;
            presentKeys.add(rowKey);
            Row row = new Row(rowKey);
            Color nameColor = boundAsUnbound.get() ? unboundColor.get() : holder.enabled ? enabledColor.get() : disabledColor.get();
            row.add(format(holder.name, caseSetting.get()), nameColor);
            if (bound && showKeys.get()) {
                String key = rawKeys.get() ? holder.key : formatKey(holder.key);
                key = stripColors(format(key, keyCase.get()));
                Color keyColor = stateKeys.get() ? nameColor : keybindsColor.get();
                Color bracketColor = useStateBrackets.get() ? nameColor : bracketsColor.get();
                addBracketed(row, key, keyBStyle.get().name(), keyColor, bracketColor);
            }
            String metadata = holder.metadata;
            if (metadata != null && !metadata.isBlank() && hiddenMetadata.contains(holder.id)) metadata = null;
            if (metadata != null && !metadata.isBlank() && hiddenMetadata.contains(holder.id + "_" + holder.source)) metadata = null;
            if (metadata != null && !metadata.isBlank() && ((bound && boundedMeta.get() && holder.enabled) || (!bound && unboundMeta.get()))) {
                Color metaColor = bound && stateBMeta.get() ? nameColor : bound ? mBoundColor.get() : mUnboundColor.get();
                Color bracketColor = bound && stateMBrackets.get() ? nameColor : bound ? mBrackets.get() : mUBrackets.get();
                addBracketed(row, stripColors(format(metadata, metaCase.get())), metaBStyle.get().name(), metaColor, bracketColor);
            }
            row.width = row.segments.stream().mapToDouble(s -> renderer.textWidth(s.text, true)).sum();
            activeRows.put(rowKey, row);
            animProgress.putIfAbsent(rowKey, 0.0);
        }

        long now = System.nanoTime();
        double delta = lastRenderNanos == 0L ? 0.016 : Math.min(0.05, (now - lastRenderNanos) / 1_000_000_000.0);
        lastRenderNanos = now;
        double step = Math.min(1.0, delta * 12.0);

        List<String> toRemove = new ArrayList<>();
        for (Map.Entry<String, Row> entry : activeRows.entrySet()) {
            String key = entry.getKey();
            double target = presentKeys.contains(key) ? 1.0 : 0.0;
            double cur = animProgress.getOrDefault(key, target);
            cur += (target - cur) * step;
            if (target == 0.0 && cur < 0.02) {
                toRemove.add(key);
            } else {
                if (target == 1.0 && cur > 0.995) cur = 1.0;
                animProgress.put(key, cur);
            }
        }
        for (String key : toRemove) {
            activeRows.remove(key);
            animProgress.remove(key);
        }

        rows.clear();
        rows.addAll(activeRows.values());
        rows.sort(Comparator.comparing((Row row) -> row.segments.getFirst().text, String.CASE_INSENSITIVE_ORDER));
        double lineHeight = renderer.textHeight(true) + 3.0;
        double totalHeight = rows.stream().mapToDouble(row -> lineHeight * animProgress.getOrDefault(row.key, 1.0)).sum();
        setSize(rows.stream().mapToDouble(row -> row.width).max().orElse(renderer.textWidth("CombinedBindList", true)),
            Math.max(lineHeight, totalHeight));
    }

    @Override public void render(HudRenderer renderer) {
        if (rows.isEmpty()) {
            if (isInEditor()) renderer.text("CombinedBindList", x, y, keybindsColor.get(), true);
            return;
        }
        double lineHeight = renderer.textHeight(true) + 3.0;
        boolean alignRight = x + getWidth() / 2.0 > MeteorClient.mc.method_22683().method_4489() / 2.0;
        double drawY = y;
        for (Row row : rows) {
            double progress = animProgress.getOrDefault(row.key, 1.0);
            double eased = 1.0 - Math.pow(1.0 - progress, 3.0);
            double slide = (1.0 - eased) * (row.width + 10.0);
            double drawX = alignRight ? x + getWidth() - row.width + slide : x - slide;
            for (Segment segment : row.segments) {
                Color c = new Color(segment.color);
                c.a = (int) Math.round(c.a * eased);
                renderer.text(segment.text, drawX, drawY, c, true);
                drawX += renderer.textWidth(segment.text, true);
            }
            drawY += lineHeight * progress;
        }
    }

    private void addBracketed(Row row, String text, String style, Color textColor, Color bracketColor) {
        String[] brackets = switch (style) {
            case "Square" -> new String[]{"[", "]"};
            case "Round" -> new String[]{"(", ")"};
            case "Curly" -> new String[]{"{", "}"};
            case "Angle" -> new String[]{"<", ">"};
            case "Pipe" -> new String[]{"|", "|"};
            default -> new String[]{"", ""};
        };
        row.add(" " + brackets[0], bracketColor);
        row.add(text, textColor);
        row.add(brackets[1], bracketColor);
    }

    private static boolean hasKey(String key) {
        return key != null && !key.isBlank() && !key.equalsIgnoreCase("NONE") && !key.equalsIgnoreCase("unbound") && !key.equalsIgnoreCase("unknown");
    }

    private static String format(String text, CaseType caseType) {
        if (text == null) return "";
        return switch (caseType) {
            case Lowercase -> text.toLowerCase(Locale.ROOT);
            case Uppercase -> text.toUpperCase(Locale.ROOT);
            default -> text;
        };
    }

    private static String formatKey(String key) {
        if (key == null) return "unbound";
        return switch (key.toUpperCase(Locale.ROOT).replace(' ', '_')) {
            case "LEFT_SUPER", "LEFTSUPER" -> "Win";
            case "`", "GRAVE_ACCENT" -> "Grave";
            default -> key.startsWith("KEY_") ? key.substring(4) : key;
        };
    }

    private static String stripColors(String text) {
        return text == null ? "" : text.replaceAll("[\u00a7&][0-9a-fk-orA-FK-OR]", "");
    }

    private Set<String> loadList(String file) {
        try {
            Path path = MeteorClient.mc.field_1697.toPath().resolve("rusherhack/config").resolve(file);
            if (!Files.isRegularFile(path)) return Set.of();
            List<String> list = new Gson().fromJson(Files.readString(path), new TypeToken<ArrayList<String>>() {}.getType());
            return list == null ? Set.of() : new HashSet<>(list);
        } catch (Throwable ignored) {
            return Set.of();
        }
    }

    private Setting<Boolean> bool(SettingGroup group, String name, boolean value) {
        return group.add(new BoolSetting.Builder().name(name).description("").defaultValue(value).build());
    }

    private <T extends Enum<T>> Setting<T> enumSetting(SettingGroup group, String name, T value) {
        return group.add(new EnumSetting.Builder<T>().name(name).description("").defaultValue(value).build());
    }

    private Setting<SettingColor> color(String name, SettingColor value) {
        return sgColors.add(new ColorSetting.Builder().name(name).description("").defaultValue(value).build());
    }

    private static final class Holder {
        final String name, id, key, metadata, source;
        final boolean enabled, hidden;
        Holder(String name, String id, String key, String metadata, boolean enabled, boolean hidden, String source) {
            this.name = name;
            this.id = id.toLowerCase(Locale.ROOT).replaceAll("[-\\s]", "");
            this.key = key;
            this.metadata = metadata;
            this.enabled = enabled;
            this.hidden = hidden;
            this.source = source;
        }
    }

    private static final class Row {
        final String key;
        final List<Segment> segments = new ArrayList<>();
        double width;
        Row(String key) { this.key = key; }
        void add(String text, Color color) { segments.add(new Segment(text, color)); }
    }

    private record Segment(String text, Color color) {}
}
