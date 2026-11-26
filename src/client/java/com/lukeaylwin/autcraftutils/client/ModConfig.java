package com.lukeaylwin.autcraftutils.client;

import com.lukeaylwin.autcraftutils.client.features.BreakReminder;
import com.lukeaylwin.autcraftutils.client.features.ChatCalculator;
import com.lukeaylwin.autcraftutils.client.features.HudHider;
import com.lukeaylwin.autcraftutils.client.features.NameChime;
import com.lukeaylwin.autcraftutils.client.features.Timers;
import com.lukeaylwin.autcraftutils.client.features.TitleScreenTweaks;
import com.lukeaylwin.autcraftutils.client.features.WarpMenu;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Properties;

/**
 * Loads and saves every setting to config/autcraft_utils.properties.
 * <p>
 * The features keep their settings in simple fields (like NameChime.enabled). This class copies
 * the saved values into those fields when the game starts, and writes them back out when you
 * save from the settings screen. Anything missing from the file keeps its default.
 */
public final class ModConfig {

    private static int appliedBreakInterval = BreakReminder.intervalMinutes;

    private ModConfig() {
    }

    private static Path file() {
        return FabricLoader.getInstance().getConfigDir().resolve("autcraft_utils.properties");
    }

    // ------------------------------------------------------------------
    // Loading
    // ------------------------------------------------------------------

    public static void load() {
        Properties p = new Properties();
        Path path = file();
        if (Files.exists(path)) {
            try (InputStream in = Files.newInputStream(path)) {
                p.load(in);
            } catch (IOException e) {
                System.err.println("[AutcraftUtils] Could not read settings: " + e.getMessage());
            }
        }

        // Name chime
        NameChime.enabled = bool(p, "nameChime.enabled", NameChime.enabled);
        NameChime.sound = choice(p, "nameChime.sound", NameChime.sound);
        NameChime.volume = clamp(decimal(p, "nameChime.volume", NameChime.volume), 0.0F, 1.0F);
        NameChime.cooldownMs = clamp(integer(p, "nameChime.cooldownSeconds", (int) (NameChime.cooldownMs / 1000L)), 0, 10) * 1000L;
        NameChime.skipWelcomeLines = bool(p, "nameChime.skipWelcomeLines", NameChime.skipWelcomeLines);
        NameChime.nicknames = list(p, "nameChime.nicknames", NameChime.nicknames);

        // Chat calculator
        ChatCalculator.enabled = bool(p, "calculator.enabled", ChatCalculator.enabled);
        ChatCalculator.prefix = text(p, "calculator.prefix", ChatCalculator.prefix);

        // Timers
        Timers.enabled = bool(p, "timers.enabled", Timers.enabled);
        Timers.prefix = text(p, "timers.prefix", Timers.prefix);
        Timers.volume = clamp(decimal(p, "timers.volume", Timers.volume), 0.0F, 1.0F);
        Timers.SOUND_LAYERS = clamp(integer(p, "timers.soundLayers", Timers.SOUND_LAYERS), 1, 6);

        // HUD hider
        HudHider.enabled = bool(p, "hudHider.enabled", HudHider.enabled);
        HudHider.flashMillis = clamp(integer(p, "hudHider.flashSeconds", (int) (HudHider.flashMillis / 1000L)), 1, 10) * 1000L;

        // Warp menu
        WarpMenu.enabled = bool(p, "warpMenu.enabled", WarpMenu.enabled);
        WarpMenu.onlyOnAutcraft = bool(p, "warpMenu.onlyOnAutcraft", WarpMenu.onlyOnAutcraft);

        // Break reminder
        BreakReminder.enabled = bool(p, "breakReminder.enabled", BreakReminder.enabled);
        BreakReminder.intervalMinutes = clamp(integer(p, "breakReminder.intervalMinutes", BreakReminder.intervalMinutes), 1, 240);
        BreakReminder.snoozeMinutes = clamp(integer(p, "breakReminder.snoozeMinutes", BreakReminder.snoozeMinutes), 1, 120);
        BreakReminder.safeSecondsAfterDamage = clamp(integer(p, "breakReminder.safeSecondsAfterDamage", BreakReminder.safeSecondsAfterDamage), 0, 60);
        BreakReminder.awayResetMinutes = clamp(integer(p, "breakReminder.awayResetMinutes", BreakReminder.awayResetMinutes), 1, 120);
        appliedBreakInterval = BreakReminder.intervalMinutes;

        // Title screen
        TitleScreenTweaks.enabled = bool(p, "titleScreen.enabled", TitleScreenTweaks.enabled);
    }

    // ------------------------------------------------------------------
    // Saving
    // ------------------------------------------------------------------

    /** Called when you press Save in the settings screen. */
    public static void applyAndSave() {
        // A new break interval restarts the break timer, so it takes effect straight away
        if (BreakReminder.intervalMinutes != appliedBreakInterval) {
            BreakReminder.resetTimer();
            appliedBreakInterval = BreakReminder.intervalMinutes;
        }
        save();
    }

    public static void save() {
        Properties p = new Properties();

        p.setProperty("nameChime.enabled", String.valueOf(NameChime.enabled));
        p.setProperty("nameChime.sound", NameChime.sound.name());
        p.setProperty("nameChime.volume", String.valueOf(NameChime.volume));
        p.setProperty("nameChime.cooldownSeconds", String.valueOf(NameChime.cooldownMs / 1000L));
        p.setProperty("nameChime.skipWelcomeLines", String.valueOf(NameChime.skipWelcomeLines));
        p.setProperty("nameChime.nicknames", String.join(",", cleanNames(NameChime.nicknames)));

        p.setProperty("calculator.enabled", String.valueOf(ChatCalculator.enabled));
        p.setProperty("calculator.prefix", ChatCalculator.prefix);

        p.setProperty("timers.enabled", String.valueOf(Timers.enabled));
        p.setProperty("timers.prefix", Timers.prefix);
        p.setProperty("timers.volume", String.valueOf(Timers.volume));
        p.setProperty("timers.soundLayers", String.valueOf(Timers.SOUND_LAYERS));

        p.setProperty("hudHider.enabled", String.valueOf(HudHider.enabled));
        p.setProperty("hudHider.flashSeconds", String.valueOf(HudHider.flashMillis / 1000L));

        p.setProperty("warpMenu.enabled", String.valueOf(WarpMenu.enabled));
        p.setProperty("warpMenu.onlyOnAutcraft", String.valueOf(WarpMenu.onlyOnAutcraft));

        p.setProperty("breakReminder.enabled", String.valueOf(BreakReminder.enabled));
        p.setProperty("breakReminder.intervalMinutes", String.valueOf(BreakReminder.intervalMinutes));
        p.setProperty("breakReminder.snoozeMinutes", String.valueOf(BreakReminder.snoozeMinutes));
        p.setProperty("breakReminder.safeSecondsAfterDamage", String.valueOf(BreakReminder.safeSecondsAfterDamage));
        p.setProperty("breakReminder.awayResetMinutes", String.valueOf(BreakReminder.awayResetMinutes));

        p.setProperty("titleScreen.enabled", String.valueOf(TitleScreenTweaks.enabled));

        try (OutputStream out = Files.newOutputStream(file())) {
            p.store(out, "Autcraft Utils settings");
        } catch (IOException e) {
            System.err.println("[AutcraftUtils] Could not save settings: " + e.getMessage());
        }
    }

    // ------------------------------------------------------------------
    // Helpers for reading values safely (bad values fall back to the default)
    // ------------------------------------------------------------------

    private static boolean bool(Properties p, String key, boolean fallback) {
        String value = p.getProperty(key);
        return value == null ? fallback : Boolean.parseBoolean(value.trim());
    }

    private static int integer(Properties p, String key, int fallback) {
        String value = p.getProperty(key);
        if (value == null) {
            return fallback;
        }
        try {
            return Integer.parseInt(value.trim());
        } catch (NumberFormatException e) {
            return fallback;
        }
    }

    private static float decimal(Properties p, String key, float fallback) {
        String value = p.getProperty(key);
        if (value == null) {
            return fallback;
        }
        try {
            return Float.parseFloat(value.trim());
        } catch (NumberFormatException e) {
            return fallback;
        }
    }

    /** Text that must not be empty, like a chat prefix. */
    private static String text(Properties p, String key, String fallback) {
        String value = p.getProperty(key);
        return (value == null || value.isBlank()) ? fallback : value.strip();
    }

    private static <E extends Enum<E>> E choice(Properties p, String key, E fallback) {
        String value = p.getProperty(key);
        if (value == null) {
            return fallback;
        }
        try {
            return Enum.valueOf(fallback.getDeclaringClass(), value.trim());
        } catch (IllegalArgumentException e) {
            return fallback;
        }
    }

    private static List<String> list(Properties p, String key, List<String> fallback) {
        String value = p.getProperty(key);
        if (value == null) {
            return fallback;
        }
        List<String> result = new ArrayList<>();
        for (String part : value.split(",")) {
            if (!part.isBlank()) {
                result.add(part.strip());
            }
        }
        return result;
    }

    /** Names are saved separated by commas, so commas and blanks are removed. */
    private static List<String> cleanNames(List<String> names) {
        List<String> result = new ArrayList<>();
        for (String name : names) {
            String cleaned = name.replace(",", "").strip();
            if (!cleaned.isEmpty()) {
                result.add(cleaned);
            }
        }
        return result;
    }

    private static int clamp(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }

    private static float clamp(float value, float min, float max) {
        return Math.max(min, Math.min(max, value));
    }
}