package com.lukeaylwin.autcraftutils.client.features;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.network.chat.Component;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class ReplyKey {

    // Whisper patterns
    private static final Pattern INCOMING = Pattern.compile("^\\[(\\S+) -> me]");
    private static final Pattern OUTGOING = Pattern.compile("^\\[me -> (\\S+)]");
    private static final Pattern VANILLA_IN = Pattern.compile("^(\\S+) whispers to you:");
    private static final Pattern VANILLA_OUT = Pattern.compile("^You whisper to (\\S+):");

    // Join patterns
    private static final Pattern REGULAR_JOIN = Pattern.compile("^(\\S+) joined the game");
    private static final Pattern FIRST_JOIN = Pattern.compile("^Welcome (\\S+) to the server!");

    private static KeyMapping replyKey;

    // Whisper tracking
    private static String lastTarget = null;

    // Join tracking
    private enum JoinType {
        REGULAR,
        FIRST
    }
    private static String lastJoinUsername = null;
    private static JoinType lastJoinType = null;

    private ReplyKey() {
    }

    public static void init() {
        replyKey = KeyMappingHelper.registerKeyMapping(new KeyMapping(
                "key.autcraft_utils.reply",
                InputConstants.Type.KEYBOARD,
                InputConstants.KEY_R,
                ModKeys.CATEGORY));

        // Learn from chat messages
        ClientReceiveMessageEvents.GAME.register((message, overlay) -> {
            if (!overlay) {
                track(message);
            }
        });
        ClientReceiveMessageEvents.CHAT.register((message, _, _, _, _) -> track(message));

        // Reset data when leaving a server
        ClientPlayConnectionEvents.DISCONNECT.register((_, _) -> {
            lastTarget = null;
            lastJoinUsername = null;
            lastJoinType = null;
        });

        // React to the key
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (replyKey.consumeClick()) {
                if (client.gui.screen() != null || client.player == null) {
                    continue;
                }

                // Check if CTRL is held down with R
                if (isControlHeld()) {
                    handleControlR(client);
                } else {
                    openChat(client, isShiftHeld(client));
                }
            }
        });
    }

    private static void track(Component message) {
        String text = message.getString();

        // Check for first join / welcome message
        Matcher firstJoinMatcher = FIRST_JOIN.matcher(text);
        if (firstJoinMatcher.find()) {
            lastJoinUsername = firstJoinMatcher.group(1);
            lastJoinType = JoinType.FIRST;
            return;
        }

        // Check for regular join message
        Matcher regularJoinMatcher = REGULAR_JOIN.matcher(text);
        if (regularJoinMatcher.find()) {
            lastJoinUsername = regularJoinMatcher.group(1);
            lastJoinType = JoinType.REGULAR;
            return;
        }

        // Check for whispers
        for (Pattern p : new Pattern[]{INCOMING, OUTGOING, VANILLA_IN, VANILLA_OUT}) {
            Matcher m = p.matcher(text);
            if (m.find()) {
                lastTarget = m.group(1);
                return;
            }
        }
    }

    private static void handleControlR(Minecraft mc) {
        if (lastJoinUsername == null || lastJoinType == null) {
            return; // No recent join tracked yet
        }

        String messageToSay;
        if (lastJoinType == JoinType.FIRST) {
            messageToSay = "Welcome to Autcraft " + lastJoinUsername;
        } else {
            messageToSay = "wb " + lastJoinUsername;
        }

        mc.gui.setScreen(new ChatScreen(messageToSay, false));
    }

    private static void openChat(Minecraft mc, boolean shift) {
        String prefix = (shift || lastTarget == null) ? "/msg " : "/msg " + lastTarget + " ";
        mc.gui.setScreen(new ChatScreen(prefix, false));
    }

    private static boolean isShiftHeld(Minecraft mc) {
        return mc.options.keyShift.isDown();
    }

    private static boolean isControlHeld() {
        return InputConstants.isKeyDown(InputConstants.KEY_LCONTROL)
                || InputConstants.isKeyDown(InputConstants.KEY_RCONTROL);
    }
}
