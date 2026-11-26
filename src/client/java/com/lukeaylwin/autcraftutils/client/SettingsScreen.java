package com.lukeaylwin.autcraftutils.client;

import com.lukeaylwin.autcraftutils.client.features.BreakReminder;
import com.lukeaylwin.autcraftutils.client.features.ChatCalculator;
import com.lukeaylwin.autcraftutils.client.features.HudHider;
import com.lukeaylwin.autcraftutils.client.features.NameChime;
import com.lukeaylwin.autcraftutils.client.features.Timers;
import com.lukeaylwin.autcraftutils.client.features.TitleScreenTweaks;
import com.lukeaylwin.autcraftutils.client.features.WarpMenu;
import me.shedaniel.clothconfig2.api.ConfigBuilder;
import me.shedaniel.clothconfig2.api.ConfigCategory;
import me.shedaniel.clothconfig2.api.ConfigEntryBuilder;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.Optional;
import java.util.function.Consumer;

/**
 * The settings screen, drawn by Cloth Config. Opened from the Mods screen (Mod Menu).
 * Every setting is read from, and written back to, the fields in the feature classes.
 * Pressing Save also writes them to config/autcraft_utils.properties.
 */
public final class SettingsScreen {

    private SettingsScreen() {
    }

    public static Screen create(Screen parent) {
        ConfigBuilder builder = ConfigBuilder.create()
                .setParentScreen(parent)
                .setTitle(Component.literal("Autcraft Utils"))
                .setSavingRunnable(ModConfig::applyAndSave);

        ConfigEntryBuilder eb = builder.entryBuilder();

        // ---------------- Chat ----------------
        ConfigCategory chat = builder.getOrCreateCategory(Component.literal("Chat"));

        toggle(chat, eb, "Name chime", "Play a sound when your name is mentioned in chat",
                NameChime.enabled, true, v -> NameChime.enabled = v);

        chat.addEntry(eb.startEnumSelector(Component.literal("Chime sound"), NameChime.ChimeSound.class, NameChime.sound)
                .setDefaultValue(NameChime.ChimeSound.PLING)
                .setEnumNameProvider(v -> Component.literal(v.toString()))
                .setTooltip(Component.literal("Which sound plays when your name is mentioned"))
                .setSaveConsumer(v -> NameChime.sound = v)
                .build());

        slider(chat, eb, "Chime volume", "How loud the chime is",
                Math.round(NameChime.volume * 100), 100, 0, 100, "%", v -> NameChime.volume = v / 100.0F);

        slider(chat, eb, "Chime cooldown", "Minimum time between chimes, so spam does not play lots of them",
                (int) (NameChime.cooldownMs / 1000L), 1, 0, 10, " s", v -> NameChime.cooldownMs = v * 1000L);

        toggle(chat, eb, "Skip welcome lines", "On Autcraft, do not chime on the welcome messages you get when you join",
                NameChime.skipWelcomeLines, true, v -> NameChime.skipWelcomeLines = v);

        chat.addEntry(eb.startStrList(Component.literal("Extra names to chime on"), new ArrayList<>(NameChime.nicknames))
                .setDefaultValue(new ArrayList<>())
                .setTooltip(Component.literal("Nicknames or other words that should also play the chime. Whole words only"))
                .setSaveConsumer(list -> NameChime.nicknames = new ArrayList<>(list))
                .build());

        toggle(chat, eb, "Chat calculator", "Type = and a sum, like = 117-64, to get the answer privately",
                ChatCalculator.enabled, true, v -> ChatCalculator.enabled = v);

        prefix(chat, eb, "Calculator prefix", "What you type before a sum",
                ChatCalculator.prefix, "=", v -> ChatCalculator.prefix = v);

        toggle(chat, eb, "Timers", "Set private timers by typing timer=5:00 in chat",
                Timers.enabled, true, v -> Timers.enabled = v);

        prefix(chat, eb, "Timer prefix", "What you type before a timer, like timer=5:00",
                Timers.prefix, "timer=", v -> Timers.prefix = v);

        slider(chat, eb, "Timer alarm volume", "How loud the timer alarm is",
                Math.round(Timers.volume * 100), 100, 0, 100, "%", v -> Timers.volume = v / 100.0F);

        slider(chat, eb, "Timer alarm loudness", "How many bells play at once. More is louder",
                Timers.SOUND_LAYERS, 3, 1, 6, "", v -> Timers.SOUND_LAYERS = v);

        // ---------------- Interface ----------------
        ConfigCategory ui = builder.getOrCreateCategory(Component.literal("Interface"));

        toggle(ui, eb, "HUD hider", "Press N to hide chat, the sidebar or boss bars",
                HudHider.enabled, true, v -> HudHider.enabled = v);

        slider(ui, eb, "Chat flash time", "How long chat shows when your name is mentioned while chat is hidden",
                (int) (HudHider.flashMillis / 1000L), 2, 1, 10, " s", v -> HudHider.flashMillis = v * 1000L);

        toggle(ui, eb, "Warp menu", "Press U to open the warp menu",
                WarpMenu.enabled, true, v -> WarpMenu.enabled = v);

        toggle(ui, eb, "Warp menu only on Autcraft", "Turn off to let the warp menu open on any server",
                WarpMenu.onlyOnAutcraft, true, v -> WarpMenu.onlyOnAutcraft = v);

        toggle(ui, eb, "Title screen changes", "Autcraft button, SP and MP buttons. Applies next time the title screen opens",
                TitleScreenTweaks.enabled, true, v -> TitleScreenTweaks.enabled = v);

        // ---------------- Wellbeing ----------------
        ConfigCategory wellbeing = builder.getOrCreateCategory(Component.literal("Wellbeing"));

        toggle(wellbeing, eb, "Break reminder", "Every so often, ask if you want to take a short break",
                BreakReminder.enabled, true, v -> BreakReminder.enabled = v);

        slider(wellbeing, eb, "Time between reminders", "How long you play before the first reminder",
                BreakReminder.intervalMinutes, 45, 5, 180, " min", v -> BreakReminder.intervalMinutes = v);

        slider(wellbeing, eb, "Snooze time", "How long to wait before asking again if you press No",
                BreakReminder.snoozeMinutes, 15, 1, 60, " min", v -> BreakReminder.snoozeMinutes = v);

        slider(wellbeing, eb, "Wait after damage", "The reminder waits until you have not been hurt for this long",
                BreakReminder.safeSecondsAfterDamage, 5, 0, 30, " s", v -> BreakReminder.safeSecondsAfterDamage = v);

        slider(wellbeing, eb, "Away counts as a break", "If you are away from the game this long, the timer starts again",
                BreakReminder.awayResetMinutes, 5, 1, 60, " min", v -> BreakReminder.awayResetMinutes = v);

        return builder.build();
    }

    // ------------------------------------------------------------------
    // Small helpers so each setting is one line above
    // ------------------------------------------------------------------

    private static void toggle(ConfigCategory category, ConfigEntryBuilder eb, String name, String tooltip,
                               boolean current, boolean defaultValue, Consumer<Boolean> save) {
        category.addEntry(eb.startBooleanToggle(Component.literal(name), current)
                .setDefaultValue(defaultValue)
                .setTooltip(Component.literal(tooltip))
                .setSaveConsumer(save)
                .build());
    }

    private static void slider(ConfigCategory category, ConfigEntryBuilder eb, String name, String tooltip,
                               int current, int defaultValue, int min, int max, String unit, Consumer<Integer> save) {
        category.addEntry(eb.startIntSlider(Component.literal(name), current, min, max)
                .setDefaultValue(defaultValue)
                .setTooltip(Component.literal(tooltip))
                .setTextGetter(v -> Component.literal(v + unit))
                .setSaveConsumer(save)
                .build());
    }

    private static void prefix(ConfigCategory category, ConfigEntryBuilder eb, String name, String tooltip,
                               String current, String defaultValue, Consumer<String> save) {
        category.addEntry(eb.startStrField(Component.literal(name), current)
                .setDefaultValue(defaultValue)
                .setTooltip(Component.literal(tooltip))
                .setErrorSupplier(v -> v.isBlank()
                        ? Optional.of(Component.literal("This can't be empty"))
                        : Optional.empty())
                .setSaveConsumer(v -> save.accept(v.strip()))
                .build());
    }
}