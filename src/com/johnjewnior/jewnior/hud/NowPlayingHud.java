package com.johnjewnior.jewnior.hud;

import com.johnjewnior.jewnior.JewniorAddon;
import meteordevelopment.meteorclient.settings.*;
import meteordevelopment.meteorclient.systems.hud.HudElement;
import meteordevelopment.meteorclient.systems.hud.HudElementInfo;
import meteordevelopment.meteorclient.systems.hud.HudRenderer;
import meteordevelopment.meteorclient.utils.render.color.Color;
import meteordevelopment.meteorclient.utils.render.color.SettingColor;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.Locale;

public final class NowPlayingHud extends HudElement {
    public static final HudElementInfo<NowPlayingHud> INFO = new HudElementInfo<>(
        JewniorAddon.HUD_GROUP,
        "now-playing",
        "NowPlaying",
        "Shows what music/media you are listening to via Windows playback controls.",
        NowPlayingHud::new
    );

    private static volatile MediaState currentState = MediaState.NONE;
    private static volatile boolean pollerStarted = false;

    private final SettingGroup sgGeneral = settings.getDefaultGroup();
    private final SettingGroup sgColors = settings.createGroup("Colors");

    private final Setting<Boolean> showArtist = sgGeneral.add(new BoolSetting.Builder()
        .name("show-artist")
        .description("Show the artist name alongside the track title.")
        .defaultValue(true)
        .build()
    );

    private final Setting<Boolean> showStatus = sgGeneral.add(new BoolSetting.Builder()
        .name("show-status")
        .description("Show play/pause indicator before the track.")
        .defaultValue(true)
        .build()
    );

    private final Setting<Boolean> hideWhenPaused = sgGeneral.add(new BoolSetting.Builder()
        .name("hide-when-paused")
        .description("Hide the HUD when playback is paused or stopped.")
        .defaultValue(false)
        .build()
    );

    private final Setting<Integer> maxLength = sgGeneral.add(new IntSetting.Builder()
        .name("max-length")
        .description("Maximum characters before truncating.")
        .defaultValue(48)
        .range(16, 120)
        .sliderRange(16, 80)
        .build()
    );

    private final Setting<Boolean> textShadow = sgGeneral.add(new BoolSetting.Builder()
        .name("text-shadow")
        .description("Render text with shadow.")
        .defaultValue(true)
        .build()
    );

    private final Setting<Boolean> background = sgGeneral.add(new BoolSetting.Builder()
        .name("background")
        .description("Draw a background box behind the HUD.")
        .defaultValue(true)
        .build()
    );

    private final Setting<SettingColor> backgroundColor = sgColors.add(new ColorSetting.Builder()
        .name("background-color")
        .description("Background color.")
        .defaultValue(new SettingColor(0, 0, 0, 110))
        .visible(background::get)
        .build()
    );

    private final Setting<SettingColor> titleColor = sgColors.add(new ColorSetting.Builder()
        .name("title-color")
        .description("Track title color.")
        .defaultValue(new SettingColor(255, 255, 255, 255))
        .build()
    );

    private final Setting<SettingColor> artistColor = sgColors.add(new ColorSetting.Builder()
        .name("artist-color")
        .description("Artist name color.")
        .defaultValue(new SettingColor(180, 180, 180, 255))
        .build()
    );

    private final Setting<SettingColor> playingColor = sgColors.add(new ColorSetting.Builder()
        .name("playing-color")
        .description("Status icon color while playing.")
        .defaultValue(new SettingColor(85, 255, 85, 255))
        .build()
    );

    private final Setting<SettingColor> pausedColor = sgColors.add(new ColorSetting.Builder()
        .name("paused-color")
        .description("Status icon color while paused.")
        .defaultValue(new SettingColor(255, 200, 85, 255))
        .build()
    );

    public NowPlayingHud() {
        super(INFO);
        ensurePollerStarted();
        setSize(160, 14);
    }

    public static MediaState getCurrentState() {
        ensurePollerStarted();
        return currentState;
    }

    private static synchronized void ensurePollerStarted() {
        if (pollerStarted) return;
        if (!System.getProperty("os.name", "").toLowerCase(Locale.ROOT).contains("win")) return;
        pollerStarted = true;

        Thread thread = new Thread(NowPlayingHud::pollLoop, "Jewnior-WindowsMediaPoller");
        thread.setDaemon(true);
        thread.start();
    }

    private static void pollLoop() {
        String psScript =
            "[Console]::OutputEncoding = [System.Text.Encoding]::UTF8\n" +
            "Add-Type -AssemblyName System.Runtime.WindowsRuntime\n" +
            "$asTaskGeneric = ([System.WindowsRuntimeSystemExtensions].GetMethods() | Where-Object { $_.Name -eq 'AsTask' -and $_.GetParameters().Count -eq 1 -and $_.GetParameters()[0].ParameterType.Name -eq 'IAsyncOperation`1' })[0]\n" +
            "function Await($WinRtTask, $ResultType) {\n" +
            "    $asTask = $asTaskGeneric.MakeGenericMethod($ResultType)\n" +
            "    $netTask = $asTask.Invoke($null, @($WinRtTask))\n" +
            "    $netTask.Wait(-1) | Out-Null\n" +
            "    $netTask.Result\n" +
            "}\n" +
            "[Windows.Media.Control.GlobalSystemMediaTransportControlsSessionManager,Windows.Media.Control,ContentType=WindowsRuntime] | Out-Null\n" +
            "$mgr = Await ([Windows.Media.Control.GlobalSystemMediaTransportControlsSessionManager]::RequestAsync()) ([Windows.Media.Control.GlobalSystemMediaTransportControlsSessionManager])\n" +
            "while ($true) {\n" +
            "    try {\n" +
            "        $s = $mgr.GetCurrentSession()\n" +
            "        if ($null -eq $s) {\n" +
            "            [Console]::Out.WriteLine('NONE')\n" +
            "        } else {\n" +
            "            $info = $s.GetPlaybackInfo()\n" +
            "            $props = Await ($s.TryGetMediaPropertiesAsync()) ([Windows.Media.Control.GlobalSystemMediaTransportControlsSessionMediaProperties])\n" +
            "            $st = if ($null -ne $info) { $info.PlaybackStatus.ToString() } else { 'Unknown' }\n" +
            "            $t = if ($null -ne $props -and $null -ne $props.Title) { $props.Title -replace \"[\\r\\n\\t]+\", ' ' } else { '' }\n" +
            "            $a = if ($null -ne $props -and $null -ne $props.Artist) { $props.Artist -replace \"[\\r\\n\\t]+\", ' ' } else { '' }\n" +
            "            [Console]::Out.WriteLine(\"$st`t$t`t$a\")\n" +
            "        }\n" +
            "        [Console]::Out.Flush()\n" +
            "    } catch {\n" +
            "        [Console]::Out.WriteLine('NONE')\n" +
            "        [Console]::Out.Flush()\n" +
            "    }\n" +
            "    Start-Sleep -Milliseconds 1500\n" +
            "}\n";

        String encoded = Base64.getEncoder().encodeToString(psScript.getBytes(StandardCharsets.UTF_16LE));

        while (true) {
            Process process = null;
            Thread shutdownHook = null;
            try {
                ProcessBuilder pb = new ProcessBuilder(
                    "powershell.exe",
                    "-NoProfile",
                    "-NonInteractive",
                    "-WindowStyle", "Hidden",
                    "-EncodedCommand", encoded
                );
                pb.redirectErrorStream(true);
                process = pb.start();
                final Process procRef = process;
                shutdownHook = new Thread(procRef::destroyForcibly, "Jewnior-MediaPollerShutdown");
                try {
                    Runtime.getRuntime().addShutdownHook(shutdownHook);
                } catch (IllegalStateException ignored) {
                    procRef.destroyForcibly();
                    return;
                }

                try (BufferedReader reader = new BufferedReader(new InputStreamReader(process.getInputStream(), StandardCharsets.UTF_8))) {
                    String line;
                    while ((line = reader.readLine()) != null) {
                        currentState = parseLine(line);
                    }
                }
            } catch (Throwable ignored) {
                currentState = MediaState.NONE;
            } finally {
                if (shutdownHook != null) {
                    try {
                        Runtime.getRuntime().removeShutdownHook(shutdownHook);
                    } catch (IllegalStateException ignored) {}
                }
                if (process != null) {
                    process.destroyForcibly();
                }
            }

            try {
                Thread.sleep(3000);
            } catch (InterruptedException e) {
                return;
            }
        }
    }

    private static MediaState parseLine(String line) {
        if (line == null || line.isEmpty() || line.equals("NONE")) return MediaState.NONE;
        String[] parts = line.split("\t", -1);
        if (parts.length < 2) return MediaState.NONE;
        String status = parts[0].trim();
        String title = parts[1].trim();
        String artist = parts.length >= 3 ? parts[2].trim() : "";
        if (title.isEmpty() && artist.isEmpty()) return MediaState.NONE;
        boolean playing = status.equalsIgnoreCase("Playing");
        return new MediaState(true, playing, title, artist);
    }

    @Override
    public void render(HudRenderer renderer) {
        MediaState state = currentState;
        boolean editor = isInEditor();

        if (!state.active) {
            if (!editor) {
                setSize(0, 0);
                return;
            }
            state = new MediaState(true, true, "Track Title", "Artist");
        } else if (!state.playing && hideWhenPaused.get() && !editor) {
            setSize(0, 0);
            return;
        }

        String prefix = showStatus.get() ? (state.playing ? "\u25B6 " : "\u23F8 ") : "";
        String title = state.title;
        String artistPart = "";
        if (showArtist.get() && !state.artist.isEmpty()
            && !title.toLowerCase(Locale.ROOT).contains(state.artist.toLowerCase(Locale.ROOT))) {
            artistPart = " - " + state.artist;
        }

        int limit = maxLength.get();
        if (title.length() + artistPart.length() > limit) {
            String combined = title + artistPart;
            if (combined.length() > limit) {
                combined = combined.substring(0, Math.max(1, limit - 3)) + "...";
            }
            int sep = combined.indexOf(" - ");
            if (sep >= 0 && !artistPart.isEmpty()) {
                title = combined.substring(0, sep);
                artistPart = combined.substring(sep);
            } else {
                title = combined;
                artistPart = "";
            }
        }

        boolean shadow = textShadow.get();
        double padX = background.get() ? 4 : 0;
        double padY = background.get() ? 2 : 0;

        double prefixW = prefix.isEmpty() ? 0 : renderer.textWidth(prefix, shadow);
        double titleW = renderer.textWidth(title, shadow);
        double artistW = artistPart.isEmpty() ? 0 : renderer.textWidth(artistPart, shadow);
        double textH = renderer.textHeight(shadow);

        double totalW = prefixW + titleW + artistW + padX * 2;
        double totalH = textH + padY * 2;
        setSize(totalW, totalH);

        if (background.get()) {
            renderer.quad(x, y, totalW, totalH, backgroundColor.get());
        }

        double drawX = x + padX;
        double drawY = y + padY;

        if (!prefix.isEmpty()) {
            Color statusCol = state.playing ? playingColor.get() : pausedColor.get();
            renderer.text(prefix, drawX, drawY, statusCol, shadow);
            drawX += prefixW;
        }

        renderer.text(title, drawX, drawY, titleColor.get(), shadow);
        drawX += titleW;

        if (!artistPart.isEmpty()) {
            renderer.text(artistPart, drawX, drawY, artistColor.get(), shadow);
        }
    }

    public record MediaState(boolean active, boolean playing, String title, String artist) {
        public static final MediaState NONE = new MediaState(false, false, "", "");
    }
}
