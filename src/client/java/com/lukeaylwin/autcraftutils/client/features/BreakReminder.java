package com.lukeaylwin.autcraftutils.client.features;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

/**
 * Every 45 minutes of play time, a screen asks if you want to take a short break.
 * <p>
 * "No" snoozes it for 15 minutes. "Yes" restarts the timer and offers two buttons:
 * go AFK (runs /afk) or leave the server.
 * <p>
 * The time only counts while you are in a world. The reminder waits until no menu is open
 * and you have not taken damage for a few seconds. If you are away from the game for a while,
 * the timer starts again from zero when you come back.
 */
public final class BreakReminder {

    // ---- Settings (will move to the settings screen later) ----
    public static boolean enabled = true;
    public static int intervalMinutes = 45;     // set this to 1 to test quickly
    public static int snoozeMinutes = 15;
    public static int safeSecondsAfterDamage = 5;
    public static int awayResetMinutes = 5;     // time away that counts as a break
    // -----------------------------------------------------------

    private static long ticksPlayed = 0;
    private static long nextReminderAtTick = intervalMinutes * 60L * 20L;

    private static float lastHealth = 20.0F;
    private static long ticksSinceDamage = 1000;
    private static long disconnectedAt = 0;

    private BreakReminder() {
    }

    public static void init() {
        resetTimer();

        // Remember when you left, so a long absence counts as a break
        ClientPlayConnectionEvents.DISCONNECT.register((_, _) -> disconnectedAt = System.currentTimeMillis());
        ClientPlayConnectionEvents.JOIN.register((_, _, _) -> {
            if (disconnectedAt > 0
                    && System.currentTimeMillis() - disconnectedAt >= awayResetMinutes * 60_000L) {
                resetTimer();
            }
            disconnectedAt = 0;
            ticksSinceDamage = 1000;
        });

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (client.player == null) {
                return; // only count time spent in a world
            }

            ticksPlayed++;

            // Track damage so the screen does not pop up in the middle of a fight
            float health = client.player.getHealth();
            if (health < lastHealth) {
                ticksSinceDamage = 0;
            } else {
                ticksSinceDamage++;
            }
            lastHealth = health;

            if (!enabled || ticksPlayed < nextReminderAtTick) {
                return;
            }
            if (client.gui.screen() != null) {
                return; // a menu or chat is open, try again next tick
            }
            if (ticksSinceDamage < safeSecondsAfterDamage * 20L) {
                return; // recently hurt, wait for a calmer moment
            }

            client.gui.setScreen(new BreakScreen());
        });
    }

    /** Starts counting from zero again. */
    public static void resetTimer() {
        ticksPlayed = 0;
        nextReminderAtTick = intervalMinutes * 60L * 20L;
    }

    /** Ask again after the snooze time. */
    public static void snooze() {
        nextReminderAtTick = ticksPlayed + snoozeMinutes * 60L * 20L;
    }

    /** Runs /afk for you. */
    public static void goAfk() {
        WarpMenu.runCommand("afk");
    }

    // Kept in its own method: if this shows a red error after a Minecraft update,
    // this is the only place to fix. It closes the connection to the server.
    public static void leaveServer() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null) {
            mc.player.connection.getConnection().disconnect(Component.literal("Leaving for a break"));
        }
    }
}