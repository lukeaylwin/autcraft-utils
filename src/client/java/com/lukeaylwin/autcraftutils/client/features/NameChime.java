package com.lukeaylwin.autcraftutils.client.features;

import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

/**
 * Plays a sound when your username (or one of your extra names) is mentioned in chat.
 * Whole word, case-insensitive, with a cooldown.
 * <p>
 * On Autcraft, chat lines look like:  (Role)<Pronouns> Name: message
 * The role and the pronouns are both optional, and the role may or may not have brackets.
 * There, only the message part is checked for your name, so your own messages never ping you.
 */
public final class NameChime {

    /** The sounds you can pick from in the settings screen. */
    public enum ChimeSound {
        PLING("Note block pling"),
        BELL("Note block bell"),
        CHIME("Note block chime"),
        XP_ORB("XP orb"),
        AMETHYST("Amethyst chime");

        private final String label;

        ChimeSound(String label) {
            this.label = label;
        }

        @Override
        public String toString() {
            return label;
        }
    }

    // ---- Settings (changed in the settings screen, saved by ModConfig) ----
    public static boolean enabled = true;
    public static ChimeSound sound = ChimeSound.PLING;
    public static float volume = 1.0F;
    public static float pitch = 1.0F;
    public static long cooldownMs = 1000L;
    /** On Autcraft, ignore the "Welcome..." lines you get when you join. */
    public static boolean skipWelcomeLines = true;
    /** Extra words that also play the chime, like a nickname. */
    public static List<String> nicknames = new ArrayList<>();
    // -----------------------------------------------------------------------

    private static long lastPlayed = 0L;

    private NameChime() {
    }

    public static void init() {
        // Plugin chat and system messages usually arrive as "game" messages
        ClientReceiveMessageEvents.GAME.register((message, overlay) -> {
            if (!overlay) {
                handle(message);
            }
        });
        // Normal signed player chat
        ClientReceiveMessageEvents.CHAT.register((message, _, _, _, _) -> handle(message));
    }

    private static void handle(Component message) {
        if (!enabled) {
            return;
        }

        Minecraft mc = Minecraft.getInstance();
        String name = mc.getUser().getName();
        if (name == null || name.isEmpty()) {
            return;
        }

        String text = message.getString();
        if (!isMention(text, name, isOnAutcraft(mc))) {
            return;
        }

        // Bring chat back for a moment if you have it hidden (HUD hider)
        HudHider.flashChat();

        long now = System.currentTimeMillis();
        if (now - lastPlayed < cooldownMs) {
            return;
        }
        lastPlayed = now;

        mc.execute(() -> mc.getSoundManager().play(
                SimpleSoundInstance.forUI(soundEvent(), pitch, volume)));
    }

    /**
     * The sound for the chosen option.
     * If a .value() shows a red error, delete the .value() on that line.
     */
    private static SoundEvent soundEvent() {
        return switch (sound) {
            case PLING -> SoundEvents.NOTE_BLOCK_PLING.value();
            case BELL -> SoundEvents.NOTE_BLOCK_BELL.value();
            case CHIME -> SoundEvents.NOTE_BLOCK_CHIME.value();
            case XP_ORB -> SoundEvents.EXPERIENCE_ORB_PICKUP;
            case AMETHYST -> SoundEvents.AMETHYST_BLOCK_CHIME;
        };
    }

    // ------------------------------------------------------------------
    // Deciding whether a line is someone mentioning you
    // ------------------------------------------------------------------

    private static boolean isMention(String text, String name, boolean onAutcraft) {
        String lower = text.toLowerCase(Locale.ROOT);
        String n = name.toLowerCase(Locale.ROOT);

        // Your own outgoing whisper: [me -> Someone] message
        if (lower.startsWith("[me ->")) {
            return false;
        }

        // Your own join and leave messages
        if (lower.equals(n + " joined the game") || lower.equals(n + " left the game")) {
            return false;
        }

        // Vanilla style chat from you: <Name> message
        if (lower.startsWith("<" + n + ">")) {
            return false;
        }

        // Autcraft welcome lines when you join, like "Welcome to Autcraft ElectricLMA!"
        if (onAutcraft && skipWelcomeLines && lower.startsWith("welcome")) {
            return false;
        }

        // Chat lines look like "<label>: <message>". The sender is the last word of the label.
        int colon = text.indexOf(": ");
        if (colon > 0) {
            String label = text.substring(0, colon);
            String body = text.substring(colon + 2);

            // Your own message
            if (senderOf(label).equalsIgnoreCase(name)) {
                return false;
            }

            // On Autcraft, only look in the message itself, not in the role, pronouns or name
            if (onAutcraft && isChatLabel(label)) {
                return mentionsAny(body, name);
            }
        }

        return mentionsAny(text, name);
    }

    /** The sender is the last word of the label, after any (role), <pronouns> or space. */
    private static String senderOf(String label) {
        int cut = Math.max(label.lastIndexOf(' '),
                Math.max(label.lastIndexOf('>'), label.lastIndexOf(')')));
        return label.substring(cut + 1);
    }

    /**
     * True if the label looks like "(Role)<Pronouns> Name", "Role Name" or just "Name".
     * Anything in (round brackets) or <angle brackets> is removed first, and what is left must be
     * at most two words. This keeps server messages like "To view more about Autcraft: /Einfo"
     * from being treated as player chat.
     */
    private static boolean isChatLabel(String label) {
        String stripped = label.replaceAll("\\([^)]*\\)", "").replaceAll("<[^>]*>", "").strip();
        return !stripped.isEmpty() && stripped.split("\\s+").length <= 2;
    }

    /** Your username, or any of your extra names. */
    private static boolean mentionsAny(String text, String name) {
        if (mentions(text, name)) {
            return true;
        }
        for (String nickname : nicknames) {
            if (nickname != null && !nickname.isBlank() && mentions(text, nickname.strip())) {
                return true;
            }
        }
        return false;
    }

    /** Whole word, ignoring case. */
    private static boolean mentions(String text, String name) {
        Pattern p = Pattern.compile(
                "(?<![A-Za-z0-9_])" + Pattern.quote(name) + "(?![A-Za-z0-9_])",
                Pattern.CASE_INSENSITIVE);
        return p.matcher(text).find();
    }

    private static boolean isOnAutcraft(Minecraft mc) {
        ServerData server = mc.getCurrentServer();
        if (server == null) {
            return false; // singleplayer
        }
        return server.ip.toLowerCase(Locale.ROOT).contains("autcraft.com");
    }
}