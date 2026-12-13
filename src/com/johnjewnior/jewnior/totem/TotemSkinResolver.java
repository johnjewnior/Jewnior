package com.johnjewnior.jewnior.totem;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.johnjewnior.jewnior.modules.TotemPlayerModelModule;
import com.mojang.authlib.GameProfile;
import com.mojang.authlib.properties.Property;
import com.mojang.authlib.properties.PropertyMap;
import com.google.common.collect.LinkedHashMultimap;
import com.google.common.collect.Multimap;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.regex.Pattern;
import net.minecraft.class_1068;
import net.minecraft.class_124;
import net.minecraft.class_1799;
import net.minecraft.class_2561;
import net.minecraft.class_2960;
import net.minecraft.class_310;
import net.minecraft.class_4844;
import net.minecraft.class_634;
import net.minecraft.class_640;
import net.minecraft.class_742;
import net.minecraft.class_7920;
import net.minecraft.class_8685;
import net.minecraft.class_9334;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class TotemSkinResolver {
    private static final Logger LOGGER = LoggerFactory.getLogger("jewnior-totem");
    private static final Pattern VALID_USERNAME = Pattern.compile("^[a-zA-Z0-9_]{3,16}$");
    private static final long FAILURE_RETRY_MS = 5 * 60 * 1000L;

    private static final HttpClient HTTP_CLIENT = HttpClient.newBuilder()
        .connectTimeout(Duration.ofSeconds(5))
        .build();

    private static final ExecutorService FETCH_EXECUTOR = Executors.newFixedThreadPool(2, runnable -> {
        Thread t = new Thread(runnable, "JJT-TotemSkinFetcher");
        t.setDaemon(true);
        return t;
    });

    private static final Map<String, CacheEntry> SKIN_CACHE = new ConcurrentHashMap<>();

    public record ResolvedTotem(TotemPlayerModelModule.Style style, class_2960 skinTexture, boolean slim) {}

    private static final class CacheEntry {
        volatile class_8685 skin;
        volatile boolean loading;
        volatile long failedAtMs;
    }

    private TotemSkinResolver() {}

    public static ResolvedTotem resolve(class_1799 stack, TotemPlayerModelModule module) {
        TotemPlayerModelModule.Style style = module.style.get();
        String targetNickname = null;

        if (module.useCustomItemName.get() && stack != null && stack.method_57826(class_9334.field_49631)) {
            class_2561 customName = stack.method_58694(class_9334.field_49631);
            if (customName != null) {
                String raw = class_124.method_539(customName.getString());
                if (raw != null) {
                    ParsedName parsed = parseCustomName(raw.trim(), style);
                    style = parsed.style;
                    targetNickname = parsed.nickname;
                }
            }
        }

        if (style == TotemPlayerModelModule.Style.Vanilla) {
            return new ResolvedTotem(TotemPlayerModelModule.Style.Vanilla, class_1068.method_4649(), false);
        }

        if (targetNickname == null) {
            String override = module.nicknameOverride.get();
            if (override != null && !override.isBlank()) {
                targetNickname = override.trim();
            } else {
                targetNickname = getLocalPlayerName();
            }
        }

        class_8685 skin = resolveSkinForNickname(targetNickname);
        boolean slim = skin.comp_1629() == class_7920.field_41122;
        return new ResolvedTotem(style, skin.comp_1626().comp_3627(), slim);
    }

    private record ParsedName(TotemPlayerModelModule.Style style, String nickname) {}

    private static ParsedName parseCustomName(String raw, TotemPlayerModelModule.Style defaultStyle) {
        if (raw.isEmpty()) return new ParsedName(defaultStyle, null);

        TotemPlayerModelModule.Style resolvedStyle = defaultStyle;
        String candidate = raw;
        String lower = raw.toLowerCase(Locale.ROOT);

        if (lower.endsWith("_model")) {
            resolvedStyle = TotemPlayerModelModule.Style.PlayerModel;
            candidate = raw.substring(0, raw.length() - "_model".length()).trim();
        } else if (lower.endsWith("_plushie")) {
            resolvedStyle = TotemPlayerModelModule.Style.Plushie;
            candidate = raw.substring(0, raw.length() - "_plushie".length()).trim();
        } else if (lower.endsWith("_plush")) {
            resolvedStyle = TotemPlayerModelModule.Style.Plushie;
            candidate = raw.substring(0, raw.length() - "_plush".length()).trim();
        } else if (lower.endsWith("_vanilla")) {
            resolvedStyle = TotemPlayerModelModule.Style.Vanilla;
            candidate = raw.substring(0, raw.length() - "_vanilla".length()).trim();
        }

        if (VALID_USERNAME.matcher(candidate).matches()) {
            return new ParsedName(resolvedStyle, candidate);
        }
        if (VALID_USERNAME.matcher(candidate + "_").matches() && !candidate.isEmpty()) {
            return new ParsedName(resolvedStyle, candidate + "_");
        }
        return new ParsedName(resolvedStyle, null);
    }

    private static String getLocalPlayerName() {
        class_310 mc = class_310.method_1551();
        if (mc.field_1724 != null) {
            return mc.field_1724.method_7334().name();
        }
        if (mc.method_1548() != null) {
            return mc.method_1548().method_1676();
        }
        return "Steve";
    }

    private static class_8685 resolveSkinForNickname(String nickname) {
        class_310 mc = class_310.method_1551();
        if (nickname == null || nickname.isBlank()) {
            return getLocalFallbackSkin(mc, "Steve");
        }

        String key = nickname.toLowerCase(Locale.ROOT);

        class_742 localPlayer = mc.field_1724;
        if (localPlayer != null && localPlayer.method_7334().name().equalsIgnoreCase(nickname)) {
            class_8685 localSkin = localPlayer.method_52814();
            if (isCustomSkin(localSkin)) {
                return localSkin;
            }
        }

        class_634 connection = mc.method_1562();
        if (connection != null) {
            for (class_640 info : connection.method_2880()) {
                GameProfile profile = info.method_2966();
                if (profile != null && profile.name() != null && profile.name().equalsIgnoreCase(nickname)) {
                    class_8685 infoSkin = info.method_52810();
                    if (isCustomSkin(infoSkin)) {
                        return infoSkin;
                    }
                }
            }
        }

        CacheEntry entry = SKIN_CACHE.computeIfAbsent(key, k -> new CacheEntry());
        if (entry.skin != null) {
            return entry.skin;
        }

        if (VALID_USERNAME.matcher(nickname).matches()) {
            long now = System.currentTimeMillis();
            if (!entry.loading && (entry.failedAtMs == 0L || now - entry.failedAtMs > FAILURE_RETRY_MS)) {
                synchronized (entry) {
                    if (!entry.loading && entry.skin == null && (entry.failedAtMs == 0L || now - entry.failedAtMs > FAILURE_RETRY_MS)) {
                        entry.loading = true;
                        fetchMojangSkinAsync(nickname, entry);
                    }
                }
            }
        }

        return getLocalFallbackSkin(mc, nickname);
    }

    private static boolean isCustomSkin(class_8685 skin) {
        if (skin == null || skin.comp_1626() == null || skin.comp_1626().comp_3627() == null) {
            return false;
        }
        return !skin.comp_1626().comp_3627().method_12832().startsWith("textures/entity/player/");
    }

    private static class_8685 getLocalFallbackSkin(class_310 mc, String nickname) {
        if (mc.field_1724 != null && mc.field_1724.method_7334().name().equalsIgnoreCase(nickname)) {
            return mc.field_1724.method_52814();
        }
        return class_1068.method_4648(class_4844.method_43344(nickname));
    }

    private static void fetchMojangSkinAsync(String username, CacheEntry entry) {
        CompletableFuture.runAsync(() -> {
            try {
                String encoded = URLEncoder.encode(username, StandardCharsets.UTF_8);
                HttpRequest profileReq = HttpRequest.newBuilder()
                    .uri(URI.create("https://api.mojang.com/users/profiles/minecraft/" + encoded))
                    .timeout(Duration.ofSeconds(6))
                    .GET()
                    .build();

                HttpResponse<String> profileResp = HTTP_CLIENT.send(profileReq, HttpResponse.BodyHandlers.ofString());
                if (profileResp.statusCode() != 200 || profileResp.body() == null || profileResp.body().isBlank()) {
                    entry.failedAtMs = System.currentTimeMillis();
                    entry.loading = false;
                    return;
                }

                JsonObject profileJson = JsonParser.parseString(profileResp.body()).getAsJsonObject();
                String rawId = profileJson.get("id").getAsString();
                String canonicalName = profileJson.has("name") ? profileJson.get("name").getAsString() : username;
                UUID uuid = parseUndashedUuid(rawId);

                HttpRequest sessionReq = HttpRequest.newBuilder()
                    .uri(URI.create("https://sessionserver.mojang.com/session/minecraft/profile/" + rawId + "?unsigned=false"))
                    .timeout(Duration.ofSeconds(6))
                    .GET()
                    .build();

                HttpResponse<String> sessionResp = HTTP_CLIENT.send(sessionReq, HttpResponse.BodyHandlers.ofString());
                if (sessionResp.statusCode() != 200 || sessionResp.body() == null || sessionResp.body().isBlank()) {
                    entry.failedAtMs = System.currentTimeMillis();
                    entry.loading = false;
                    return;
                }

                JsonObject sessionJson = JsonParser.parseString(sessionResp.body()).getAsJsonObject();
                Multimap<String, Property> props = LinkedHashMultimap.create();
                if (sessionJson.has("properties") && sessionJson.get("properties").isJsonArray()) {
                    JsonArray properties = sessionJson.getAsJsonArray("properties");
                    for (JsonElement elem : properties) {
                        JsonObject propObj = elem.getAsJsonObject();
                        String propName = propObj.get("name").getAsString();
                        String propValue = propObj.get("value").getAsString();
                        String propSignature = propObj.has("signature") && !propObj.get("signature").isJsonNull()
                            ? propObj.get("signature").getAsString()
                            : null;
                        props.put(propName, new Property(propName, propValue, propSignature));
                    }
                }
                GameProfile gameProfile = new GameProfile(uuid, canonicalName, new PropertyMap(props));

                class_310 mc = class_310.method_1551();
                mc.execute(() -> {
                    mc.method_1582().method_52863(gameProfile).whenComplete((loadedOpt, throwable) -> {
                        if (throwable == null && loadedOpt != null && loadedOpt.isPresent()) {
                            entry.skin = loadedOpt.get();
                            entry.failedAtMs = 0L;
                        } else {
                            entry.failedAtMs = System.currentTimeMillis();
                        }
                        entry.loading = false;
                    });
                });
            } catch (Exception e) {
                LOGGER.debug("Failed to fetch Mojang skin for '{}': {}", username, e.getMessage());
                entry.failedAtMs = System.currentTimeMillis();
                entry.loading = false;
            }
        }, FETCH_EXECUTOR);
    }

    private static UUID parseUndashedUuid(String undashed) {
        String dashed = undashed.replaceFirst(
            "(\\p{XDigit}{8})(\\p{XDigit}{4})(\\p{XDigit}{4})(\\p{XDigit}{4})(\\p{XDigit}+)",
            "$1-$2-$3-$4-$5"
        );
        return UUID.fromString(dashed);
    }

    public static void clearCache() {
        SKIN_CACHE.clear();
    }
}
