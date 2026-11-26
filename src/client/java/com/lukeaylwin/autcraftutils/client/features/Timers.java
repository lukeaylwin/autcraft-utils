package com.lukeaylwin.autcraftutils.client.features;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.message.v1.ClientSendMessageEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.toasts.SystemToast;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;

/**
 * Private timers, set from chat. Nothing is sent to the server.
 * <p>
 * timer=1:30:00 means 1 hour 30 minutes.<br>
 * timer=5:00 pizza means 5 minutes, named "pizza".<br>
 * timer=30 means 30 seconds.<br>
 * timer=list shows running timers.<br>
 * timer=cancel cancels all timers.<br>
 * timer=cancel pizza cancels by name.<br>
 * timer=cancel 2 cancels by the number shown in the list.
 * <p>
 * When a timer finishes you get a chat message, a sound and a toast popup.
 * Timers are lost when the game closes, but kept when you switch servers.
 */
public final class Timers {

    // ---- Settings (will move to the settings screen later) ----
    public static boolean enabled = true;
    public static String prefix = "timer=";
    public static float volume = 1.0F;      // Minecraft caps this at 1.0
    public static float pitch = 1.0F;
    public static int SOUND_LAYERS = 3;     // copies of the bell played at once. More = louder
    // -----------------------------------------------------------

    private static final int MAX_TIMERS = 20;
    private static final long MAX_SECONDS = 24L * 60 * 60;
    private static final int MAX_NAME_LENGTH = 32;

    private record TimerEntry(int id, String name, long endMillis, long totalSeconds) {
    }

    private static final List<TimerEntry> timers = new ArrayList<>();
    private static int nextId = 1;

    private Timers() {
    }

    public static void init() {
        ClientSendMessageEvents.ALLOW_CHAT.register(Timers::allowMessage);
        ClientTickEvents.END_CLIENT_TICK.register(_ -> checkTimers());
    }

    // ------------------------------------------------------------------
    // Reading what you type
    // ------------------------------------------------------------------

    private static boolean allowMessage(String message) {
        if (!enabled) {
            return true;
        }

        String text = message.strip();
        if (!text.regionMatches(true, 0, prefix, 0, prefix.length())) {
            return true;
        }

        String rest = text.substring(prefix.length()).strip();
        String lower = rest.toLowerCase(Locale.ROOT);

        if (lower.equals("list")) {
            listTimers();
        } else if (lower.equals("cancel") || lower.startsWith("cancel ")) {
            cancelTimers(rest.substring("cancel".length()).strip());
        } else {
            startTimer(rest);
        }
        return false; // never sent to the server
    }

    private static void startTimer(String rest) {
        if (rest.isEmpty()) {
            error("Try timer=5:00 or timer=1:30:00 pizza");
            return;
        }

        String timeToken = rest;
        String name = "";
        int space = rest.indexOf(' ');
        if (space >= 0) {
            timeToken = rest.substring(0, space);
            name = rest.substring(space + 1).strip();
        }
        if (name.length() > MAX_NAME_LENGTH) {
            name = name.substring(0, MAX_NAME_LENGTH);
        }

        long seconds = parseSeconds(timeToken);
        if (seconds < 0) {
            error("Can't read that time. Try timer=5:00 or timer=1:30:00");
            return;
        }
        if (seconds == 0 || seconds > MAX_SECONDS) {
            error("A timer must be between 1 second and 24 hours");
            return;
        }
        if (timers.size() >= MAX_TIMERS) {
            error("You already have " + MAX_TIMERS + " timers running");
            return;
        }

        timers.add(new TimerEntry(nextId++, name, System.currentTimeMillis() + seconds * 1000L, seconds));

        String label = name.isEmpty() ? "" : " (" + name + ")";
        reply(Component.literal("Timer set for " + formatDuration(seconds) + label)
                .withStyle(ChatFormatting.GOLD));
    }

    /** "1:30:00" = 5400, "5:00" = 300, "30" = 30. Returns -1 if it can't be read. */
    private static long parseSeconds(String token) {
        String[] parts = token.split(":", -1);
        if (parts.length > 3) {
            return -1;
        }
        long total = 0;
        for (String part : parts) {
            if (part.isEmpty() || part.length() > 6) {
                return -1;
            }
            for (int i = 0; i < part.length(); i++) {
                if (part.charAt(i) < '0' || part.charAt(i) > '9') {
                    return -1;
                }
            }
            total = total * 60 + Long.parseLong(part);
        }
        return total;
    }

    private static void listTimers() {
        if (timers.isEmpty()) {
            reply(Component.literal("No timers running").withStyle(ChatFormatting.GRAY));
            return;
        }
        long now = System.currentTimeMillis();
        reply(Component.literal("Timers:").withStyle(ChatFormatting.GOLD));
        for (TimerEntry t : timers) {
            long left = Math.max(0, (t.endMillis() - now + 999) / 1000);
            String label = t.name().isEmpty() ? "" : " " + t.name();
            reply(Component.literal(" #" + t.id() + label + " - " + formatDuration(left) + " left")
                    .withStyle(ChatFormatting.GRAY));
        }
    }

    private static void cancelTimers(String which) {
        if (timers.isEmpty()) {
            reply(Component.literal("No timers running").withStyle(ChatFormatting.GRAY));
            return;
        }

        // "timer=cancel" on its own cancels everything
        if (which.isEmpty()) {
            int count = timers.size();
            timers.clear();
            reply(Component.literal("Cancelled " + count + (count == 1 ? " timer" : " timers"))
                    .withStyle(ChatFormatting.GOLD));
            return;
        }

        // By number, or by name
        Iterator<TimerEntry> it = timers.iterator();
        int removed = 0;
        while (it.hasNext()) {
            TimerEntry t = it.next();
            boolean matchesNumber = which.equals(String.valueOf(t.id()));
            boolean matchesName = !t.name().isEmpty() && t.name().equalsIgnoreCase(which);
            if (matchesNumber || matchesName) {
                it.remove();
                removed++;
            }
        }

        if (removed == 0) {
            error("No timer called \"" + which + "\". Use timer=list to see them");
        } else {
            reply(Component.literal("Cancelled " + removed + (removed == 1 ? " timer" : " timers"))
                    .withStyle(ChatFormatting.GOLD));
        }
    }

    // ------------------------------------------------------------------
    // Finishing timers
    // ------------------------------------------------------------------

    private static void checkTimers() {
        if (timers.isEmpty()) {
            return;
        }

        long now = System.currentTimeMillis();
        List<TimerEntry> finished = new ArrayList<>();
        Iterator<TimerEntry> it = timers.iterator();
        while (it.hasNext()) {
            TimerEntry t = it.next();
            if (t.endMillis() <= now) {
                finished.add(t);
                it.remove();
            }
        }

        for (TimerEntry t : finished) {
            finish(t);
        }
    }

    private static void finish(TimerEntry t) {
        String label = t.name().isEmpty() ? "Timer" : t.name();

        reply(Component.literal("Time's up: " + label + " (" + formatDuration(t.totalSeconds()) + ")")
                .withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));

        playAlarm();
        showToast(label + " (" + formatDuration(t.totalSeconds()) + ")");
    }

    /** Several bells at once (stacked sounds are louder), with a ping on top for a brighter ring. */
    private static void playAlarm() {
        Minecraft mc = Minecraft.getInstance();
        for (int i = 0; i < SOUND_LAYERS; i++) {
            mc.getSoundManager().play(
                    SimpleSoundInstance.forUI(SoundEvents.NOTE_BLOCK_BELL.value(), pitch, volume));
        }
        mc.getSoundManager().play(
                SimpleSoundInstance.forUI(SoundEvents.NOTE_BLOCK_PLING.value(), pitch, volume));
    }

    // If the toast shows a red error after a Minecraft update, delete the body of this method.
    // The timer still works without the popup.
    private static void showToast(String message) {
        Minecraft mc = Minecraft.getInstance();
        mc.gui.toastManager().addToast(new SystemToast(
                SystemToast.SystemToastId.PERIODIC_NOTIFICATION,
                Component.literal("Timer finished"),
                Component.literal(message)));
    }

    // ------------------------------------------------------------------
    // Helpers
    // ------------------------------------------------------------------

    /** 90 becomes "1:30" and 5400 becomes "1:30:00". */
    private static String formatDuration(long totalSeconds) {
        long h = totalSeconds / 3600;
        long m = (totalSeconds % 3600) / 60;
        long s = totalSeconds % 60;
        if (h > 0) {
            return String.format("%d:%02d:%02d", h, m, s);
        }
        return String.format("%d:%02d", m, s);
    }

    private static void error(String text) {
        reply(Component.literal(text).withStyle(ChatFormatting.RED));
    }

    /** Shows a line in your own chat. Only you see it. Skipped if you are not in a world. */
    private static void reply(Component line) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null) {
            mc.player.sendSystemMessage(line);
        }
    }
}