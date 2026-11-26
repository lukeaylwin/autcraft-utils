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

/**
 * Press R to open chat with "/msg <last person> " filled in.
 * Press Shift+R (or R with nobody messaged yet) to open chat with just "/msg ".
 * <p>
 * The "last person" is whoever you most recently sent a whisper to or received one from.
 * It is read from the whisper lines in chat, so it covers /msg, /w, /tell and /r.
 */
public final class ReplyKey {

    // Autcraft format:  [Name -> me] text   and   [me -> Name] text
    private static final Pattern INCOMING = Pattern.compile("^\\[(\\S+) -> me]");
    private static final Pattern OUTGOING = Pattern.compile("^\\[me -> (\\S+)]");
    // Vanilla format for other servers
    private static final Pattern VANILLA_IN = Pattern.compile("^(\\S+) whispers to you:");
    private static final Pattern VANILLA_OUT = Pattern.compile("^You whisper to (\\S+):");

    private static KeyMapping replyKey;
    private static String lastTarget = null;

    private ReplyKey() {
    }

    public static void init() {
        replyKey = KeyMappingHelper.registerKeyMapping(new KeyMapping(
                "key.autcraft_utils.reply",
                InputConstants.Type.KEYBOARD,
                InputConstants.KEY_R,
                ModKeys.CATEGORY));

        // Learn who you are chatting with from whisper lines
        ClientReceiveMessageEvents.GAME.register((message, overlay) -> {
            if (!overlay) {
                track(message);
            }
        });
        ClientReceiveMessageEvents.CHAT.register((message, _, _, _, _) -> track(message));

        // Forget the last person when you leave a server
        ClientPlayConnectionEvents.DISCONNECT.register((_, _) -> lastTarget = null);

        // React to the key
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (replyKey.consumeClick()) {
                // Only when no screen is open and you are in a world
                if (client.gui.screen() != null || client.player == null) {
                    continue;
                }
                openChat(client, isShiftHeld(client));
            }
        });
    }

    private static void track(Component message) {
        String text = message.getString();
        for (Pattern p : new Pattern[]{INCOMING, OUTGOING, VANILLA_IN, VANILLA_OUT}) {
            Matcher m = p.matcher(text);
            if (m.find()) {
                lastTarget = m.group(1);
                return;
            }
        }
    }

    private static void openChat(Minecraft mc, boolean shift) {
        String prefix = (shift || lastTarget == null) ? "/msg " : "/msg " + lastTarget + " ";
        // If the constructor shows a red error, try: new ChatScreen(prefix)
        mc.gui.setScreen(new ChatScreen(prefix, false));
    }

    // Uses the sneak key, which is Shift by default. Kept in its own method so it is easy to swap.
    // Alternative to try: return mc.hasShiftDown();
    private static boolean isShiftHeld(Minecraft mc) {
        return mc.options.keyShift.isDown();
    }
}