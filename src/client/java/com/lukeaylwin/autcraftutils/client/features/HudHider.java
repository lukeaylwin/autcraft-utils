package com.lukeaylwin.autcraftutils.client.features;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.resources.Identifier;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

/**
 * Press N to open a small menu where you can hide chat, the sidebar (scoreboard) and boss bars.
 * Your choices are saved between sessions.
 * While chat is hidden, a message that mentions your name briefly shows chat again (about 2 seconds).
 * Chat also shows while you have the chat box open, so you can still type.
 */
public final class HudHider {

    // ---- Settings (will move to the settings screen later) ----
    public static boolean enabled = true;
    public static long flashMillis = 2000L;
    // -----------------------------------------------------------

    // What is currently hidden. Saved to disk.
    public static boolean hideChat = false;
    public static boolean hideSidebar = false;
    public static boolean hideBossBars = false;

    private static long flashUntil = 0L;
    private static KeyMapping menuKey;

    private HudHider() {
    }

    public static void init() {
        load();

        menuKey = KeyMappingHelper.registerKeyMapping(new KeyMapping(
                "key.autcraft_utils.hud_menu",
                InputConstants.Type.KEYBOARD,
                InputConstants.KEY_N,
                ModKeys.CATEGORY));

        // Open the menu
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (menuKey.consumeClick()) {
                if (client.gui.screen() == null && client.player != null) {
                    client.gui.setScreen(new HudMenuScreen());
                }
            }
        });

        // Wrap the vanilla elements so they can be switched off.
        // "previous" is the normal vanilla drawing. We only run it when the element should show.
        HudElementRegistry.replaceElement(VanillaHudElements.CHAT, previous -> (graphics, delta) -> {
            if (!enabled || !hideChat || chatShouldShow()) {
                previous.extractRenderState(graphics, delta);
            }
        });
        HudElementRegistry.replaceElement(VanillaHudElements.SCOREBOARD, previous -> (graphics, delta) -> {
            if (!enabled || !hideSidebar) {
                previous.extractRenderState(graphics, delta);
            }
        });
        HudElementRegistry.replaceElement(VanillaHudElements.BOSS_BAR, previous -> (graphics, delta) -> {
            if (!enabled || !hideBossBars) {
                previous.extractRenderState(graphics, delta);
            }
        });

        // Small indicator in the top left corner while anything is hidden
        HudElementRegistry.attachElementBefore(
                VanillaHudElements.CHAT,
                Identifier.fromNamespaceAndPath("autcraft_utils", "hud_hidden_icon"),
                (graphics, delta) -> {
                    if (enabled && anythingHidden()) {
                        graphics.fill(2, 2, 10, 10, 0xCC2BB5A8);   // teal square
                        graphics.fill(4, 5, 8, 7, 0xFF1E1E1E);     // dark bar through it
                    }
                });
    }

    /** Called when someone mentions your name. Briefly shows chat if it is hidden. */
    public static void flashChat() {
        if (enabled && hideChat) {
            flashUntil = System.currentTimeMillis() + flashMillis;
        }
    }

    private static boolean chatShouldShow() {
        // Always show chat while the chat box is open, and during a mention flash
        return Minecraft.getInstance().gui.screen() instanceof ChatScreen
                || System.currentTimeMillis() < flashUntil;
    }

    private static boolean anythingHidden() {
        return hideChat || hideSidebar || hideBossBars;
    }

    // ------------------------------------------------------------------
    // Saving and loading
    // ------------------------------------------------------------------

    private static Path file() {
        return FabricLoader.getInstance().getConfigDir().resolve("autcraft_utils_hud.properties");
    }

    private static void load() {
        Path path = file();
        if (!Files.exists(path)) {
            return;
        }
        Properties props = new Properties();
        try (InputStream in = Files.newInputStream(path)) {
            props.load(in);
            hideChat = Boolean.parseBoolean(props.getProperty("hideChat", "false"));
            hideSidebar = Boolean.parseBoolean(props.getProperty("hideSidebar", "false"));
            hideBossBars = Boolean.parseBoolean(props.getProperty("hideBossBars", "false"));
        } catch (IOException e) {
            System.err.println("[AutcraftUtils] Could not read HUD settings: " + e.getMessage());
        }
    }

    public static void save() {
        Properties props = new Properties();
        props.setProperty("hideChat", String.valueOf(hideChat));
        props.setProperty("hideSidebar", String.valueOf(hideSidebar));
        props.setProperty("hideBossBars", String.valueOf(hideBossBars));
        try (OutputStream out = Files.newOutputStream(file())) {
            props.store(out, "Autcraft Utils HUD hider");
        } catch (IOException e) {
            System.err.println("[AutcraftUtils] Could not save HUD settings: " + e.getMessage());
        }
    }
}