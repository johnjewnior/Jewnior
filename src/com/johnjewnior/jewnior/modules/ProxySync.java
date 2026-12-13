package com.johnjewnior.jewnior.modules;

import com.johnjewnior.jewnior.JewniorAddon;
import java.util.List;
import java.util.Locale;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.settings.SettingGroup;
import meteordevelopment.meteorclient.settings.StringListSetting;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.systems.modules.Modules;
import net.minecraft.class_310;
import net.minecraft.class_642;

/**
 * Keeps Xaero's World Map, Xaero's Minimap, and Chest Tracker using the real server's data folder
 * when connecting through a proxy address (e.g. "*.lurda.cc=2b2t.org").
 */
public final class ProxySync extends Module {
    private final SettingGroup sgGeneral = settings.getDefaultGroup();

    public final Setting<List<String>> aliases = sgGeneral.add(new StringListSetting.Builder()
        .name("aliases")
        .description("Proxy aliases in the form pattern=real-server (e.g. *.lurda.cc=2b2t.org).")
        .defaultValue(List.of("*.lurda.cc=2b2t.org", "connect.2b2t.org=2b2t.org"))
        .build());

    public ProxySync() {
        super(JewniorAddon.CATEGORY, "proxy-sync", "Maps proxy addresses to the real server folder for Xaero's Maps and Chest Tracker.");
    }

    @Override
    public void onActivate() {
        info("Rejoin the server to switch the Xaero / Chest Tracker data folder.");
    }

    @Override
    public String getInfoString() {
        class_642 server = mc.method_1558();
        String target = server == null ? null : resolve(server.field_3761);
        return target != null ? target : Integer.toString(aliases.get().size());
    }

    public static String resolve(String address) {
        Modules modules = Modules.get();
        if (modules == null) return null;
        ProxySync sync = modules.get(ProxySync.class);
        return sync != null && sync.isActive() ? sync.matchAlias(address) : null;
    }

    public String matchAlias(String address) {
        if (address == null || address.isBlank()) {
            return null;
        }
        String full = address.strip().toLowerCase(Locale.ROOT);
        String host = stripPort(full);
        String wildcard = null;
        for (String entry : aliases.get()) {
            int eq = entry.indexOf('=');
            if (eq <= 0) continue;
            String pattern = entry.substring(0, eq).strip().toLowerCase(Locale.ROOT);
            String target = entry.substring(eq + 1).strip();
            if (target.isEmpty()) continue;
            if (pattern.equals(full) || pattern.equals(host)) {
                return target;
            }
            if (wildcard == null && pattern.startsWith("*.")
                && (host.endsWith(pattern.substring(1)) || host.equals(pattern.substring(2)))) {
                wildcard = target;
            }
        }
        return wildcard;
    }

    private static boolean multiplayer() {
        class_310 client = class_310.method_1551();
        return client != null && client.method_1576() == null;
    }

    public static String xaeroId(class_642 server) {
        if (server == null || server.method_2994() || !multiplayer()) {
            return null;
        }
        String target = resolve(server.field_3761);
        return target == null ? null : "Multiplayer_" + target.replace(':', '\u00a7').strip();
    }

    public static String chestTrackerId(String id) {
        if (id == null || !id.startsWith("multiplayer/")) {
            return id;
        }
        class_310 client = class_310.method_1551();
        class_642 server = client != null ? client.method_1558() : null;
        String target = server == null ? null : resolve(server.field_3761);
        if (target == null) {
            target = resolve(id.substring("multiplayer/".length()).replace('_', '.'));
        }
        return target == null ? id : "multiplayer/" + sanitize(target);
    }

    private static String stripPort(String address) {
        int colon = address.lastIndexOf(':');
        return colon > 0 && address.indexOf(']') < colon ? address.substring(0, colon) : address;
    }

    private static String sanitize(String text) {
        StringBuilder out = new StringBuilder(text.length());
        for (char c : text.toCharArray()) {
            out.append(c >= 'a' && c <= 'z' || c >= 'A' && c <= 'Z' || c >= '0' && c <= '9' || c == '_' || c == '-'
                ? c : '_');
        }
        return out.toString();
    }
}
