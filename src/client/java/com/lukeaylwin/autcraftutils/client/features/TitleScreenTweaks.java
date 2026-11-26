package com.lukeaylwin.autcraftutils.client.features;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.ConnectScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.multiplayer.resolver.ServerAddress;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.TextColor;
import net.minecraft.network.chat.contents.TranslatableContents;

import java.util.ArrayList;
import java.util.List;

/**
 * Changes the vanilla title screen:
 * - A teal "Autcraft" button at the top of the stack. It shows how many players are online
 * and connects to mc.autcraft.com when clicked.
 * - Singleplayer and Multiplayer become small "SP" and "MP" buttons in the bottom left.
 * - The Realms button and the copyright text are hidden.
 * - Options and Quit move up to close the gap.
 * <p>
 * The panorama and the logo come from the resource pack built into the mod, not from this code.
 * If the layout does not look like vanilla (some other mod changed it), this does nothing.
 */
public final class TitleScreenTweaks {

    // ---- Settings (will move to the settings screen later) ----
    public static boolean enabled = true;
    public static final String SERVER_ADDRESS = "mc.autcraft.com";
    private static final int TEAL = 0x2BB5A8;   // teal from the Autcraft logo
    private static final int SMALL_BUTTON_WIDTH = 30;
    private static final int SMALL_BUTTON_BOTTOM_GAP = 24; // distance of SP and MP from the bottom edge (button height is 20)
    // -----------------------------------------------------------

    private static Button autcraftButton;

    private TitleScreenTweaks() {
    }

    public static void init() {
        ScreenEvents.AFTER_INIT.register((_, screen, _, _) -> {
            if (enabled && screen instanceof TitleScreen) {
                rearrange(screen);
            }
        });

        // Keep the player count fresh while the title screen is open
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (enabled && client.gui.screen() instanceof TitleScreen) {
                ServerPing.refreshIfStale();
                if (autcraftButton != null) {
                    autcraftButton.setMessage(label());
                }
            }
        });
    }

    private static void rearrange(Screen screen) {
        // Collect the vanilla buttons
        List<AbstractWidget> widgets = new ArrayList<>();
        for (GuiEventListener child : screen.children()) {
            if (child instanceof AbstractWidget widget) {
                widgets.add(widget);
            }
        }

        AbstractWidget singleplayer = null;
        AbstractWidget multiplayer = null;
        AbstractWidget realms = null;
        AbstractWidget options = null;
        AbstractWidget credits = null;
        for (AbstractWidget widget : widgets) {
            switch (translationKey(widget.getMessage())) {
                case "menu.singleplayer" -> singleplayer = widget;
                case "menu.multiplayer" -> multiplayer = widget;
                case "menu.online" -> realms = widget;
                case "menu.options" -> options = widget;
                case "title.credits" -> credits = widget;
                default -> {
                }
            }
        }

        // Hide the "Copyright Mojang AB. Do not distribute!" text
        if (credits != null) {
            credits.visible = false;
            credits.active = false;
        }

        // If the layout is not what we expect, leave the vanilla screen alone
        if (singleplayer == null || multiplayer == null || options == null) {
            return;
        }

        int topY = singleplayer.getY();
        int topX = singleplayer.getX();
        int topWidth = singleplayer.getWidth();
        int optionsY = options.getY();

        // Move Options, Quit and the icon buttons up to sit right under the Autcraft button
        int wantedOptionsY = topY + 24 + 12;
        int shift = optionsY - wantedOptionsY;
        if (shift > 0) {
            for (AbstractWidget widget : widgets) {
                boolean isMoved = widget == singleplayer || widget == multiplayer || widget == realms;
                if (!isMoved && widget.getY() >= optionsY - 2) {
                    widget.setY(widget.getY() - shift);
                }
            }
        }

        // Hide Realms
        if (realms != null) {
            realms.visible = false;
            realms.active = false;
        }

        // Singleplayer and Multiplayer become small buttons in the bottom left
        int smallY = screen.height - SMALL_BUTTON_BOTTOM_GAP;
        singleplayer.setX(4);
        singleplayer.setY(smallY);
        singleplayer.setWidth(SMALL_BUTTON_WIDTH);
        singleplayer.setMessage(Component.literal("SP"));

        multiplayer.setX(4 + SMALL_BUTTON_WIDTH + 4);
        multiplayer.setY(smallY);
        multiplayer.setWidth(SMALL_BUTTON_WIDTH);
        multiplayer.setMessage(Component.literal("MP"));

        // The new Autcraft button, where Singleplayer used to be.
        // If getWidgets is red, delete what comes after "Screens." and press Ctrl+Space to find
        // the method that returns the screen's list of widgets.
        autcraftButton = Button.builder(label(), _ -> connect())
                .bounds(topX, topY, topWidth, 20).build();
        Screens.getWidgets(screen).add(autcraftButton);
    }

    private static String translationKey(Component component) {
        if (component.getContents() instanceof TranslatableContents translatable) {
            return translatable.getKey();
        }
        return "";
    }

    /** "Autcraft - 12 online", or "Autcraft - Offline". */
    private static Component label() {
        String text;
        if (!ServerPing.hasResult()) {
            text = "Autcraft";
        } else if (ServerPing.isOnline()) {
            text = "Autcraft - " + ServerPing.onlinePlayers() + " online";
        } else {
            text = "Autcraft - Offline";
        }
        return Component.literal(text).withStyle(Style.EMPTY.withColor(TextColor.fromRgb(TEAL)));
    }

    private static void connect() {
        Minecraft mc = Minecraft.getInstance();
        ServerData data = new ServerData("Autcraft", SERVER_ADDRESS, ServerData.Type.OTHER);
        ConnectScreen.startConnecting(
                mc.gui.screen(), mc, ServerAddress.parseString(SERVER_ADDRESS), data, false, null);
    }
}