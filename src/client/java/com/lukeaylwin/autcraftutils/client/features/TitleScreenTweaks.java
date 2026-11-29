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

import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

public final class TitleScreenTweaks {

    public static boolean enabled = true;
    public static final String SERVER_ADDRESS = "mc.autcraft.com";
    private static final int TEAL = 0x2BB5A8;
    private static final int SMALL_BUTTON_WIDTH = 30;
    private static final int SMALL_BUTTON_BOTTOM_GAP = 24;

    // Vanilla title screen buttons we want to keep (translation keys).
    // Anything not in this set (and not ours) gets removed from the screen.
    private static final Set<String> KEEP_KEYS = Set.of(
            "menu.singleplayer",
            "menu.multiplayer",
            "menu.options",
            "menu.quit",
            "narrator.button.language",
            "narrator.button.accessibility",
            "accessibility.onboarding.accessibility.button"
    );

    private static Button autcraftButton;
    private static Button modsButton;
    private static AbstractWidget singleplayerWidget;
    private static AbstractWidget multiplayerWidget;

    private TitleScreenTweaks() {
    }

    public static void init() {
        ScreenEvents.AFTER_INIT.register((_, screen, _, _) -> {
            if (enabled && screen instanceof TitleScreen) {
                clearRealmsNotifications(screen);
                rearrange(screen);
            }
        });

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (enabled && client.gui.screen() instanceof TitleScreen screen) {
                ServerPing.refreshIfStale();
                if (autcraftButton != null) {
                    autcraftButton.setMessage(label());
                }

                int smallY = screen.height - SMALL_BUTTON_BOTTOM_GAP;
                if (singleplayerWidget != null) {
                    singleplayerWidget.setX(4);
                    singleplayerWidget.setY(smallY);
                    singleplayerWidget.setWidth(SMALL_BUTTON_WIDTH);
                    singleplayerWidget.setHeight(20);
                }
                if (multiplayerWidget != null) {
                    multiplayerWidget.setX(4 + SMALL_BUTTON_WIDTH + 4);
                    multiplayerWidget.setY(smallY);
                    multiplayerWidget.setWidth(SMALL_BUTTON_WIDTH);
                    multiplayerWidget.setHeight(20);
                }
                if (modsButton != null) {
                    modsButton.setX(4 + (SMALL_BUTTON_WIDTH + 4) * 2);
                    modsButton.setY(smallY);
                    modsButton.setWidth(SMALL_BUTTON_WIDTH);
                    modsButton.setHeight(20);
                }

                hideUnwantedWidgets(screen);
            }
        });
    }

    private static void clearRealmsNotifications(Screen screen) {
        for (Field field : TitleScreen.class.getDeclaredFields()) {
            if (field.getType().getName().toLowerCase().contains("realms")) {
                try {
                    field.setAccessible(true);
                    field.set(screen, null);
                } catch (Exception ignored) {
                }
            }
        }
    }

    private static void rearrange(Screen screen) {
        List<AbstractWidget> widgets = getWidgets(screen);

        AbstractWidget singleplayer = null;
        AbstractWidget multiplayer = null;
        AbstractWidget realms = null;
        AbstractWidget options = null;
        AbstractWidget credits = null;

        for (AbstractWidget widget : widgets) {
            String key = translationKey(widget.getMessage());
            switch (key) {
                case "menu.singleplayer" -> singleplayer = widget;
                case "menu.multiplayer" -> multiplayer = widget;
                case "menu.online" -> realms = widget;
                case "menu.options" -> options = widget;
                case "title.credits" -> credits = widget;
                default -> {
                }
            }
        }

        if (credits != null) {
            credits.visible = false;
            credits.active = false;
        }

        if (singleplayer == null || multiplayer == null || options == null) {
            return;
        }

        singleplayerWidget = singleplayer;
        multiplayerWidget = multiplayer;

        int topY = singleplayer.getY();
        int topX = singleplayer.getX();
        int topWidth = singleplayer.getWidth();
        int optionsY = options.getY();

        // Move Options, Quit, and other elements up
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

        if (realms != null) {
            realms.visible = false;
            realms.active = false;
        }

        // Position SP and MP in the bottom left
        int smallY = screen.height - SMALL_BUTTON_BOTTOM_GAP;
        singleplayer.setX(4);
        singleplayer.setY(smallY);
        singleplayer.setWidth(SMALL_BUTTON_WIDTH);
        singleplayer.setMessage(Component.literal("SP"));

        multiplayer.setX(4 + SMALL_BUTTON_WIDTH + 4);
        multiplayer.setY(smallY);
        multiplayer.setWidth(SMALL_BUTTON_WIDTH);
        multiplayer.setMessage(Component.literal("MP"));

        // Add our custom "M" button right after MP
        int modsX = 4 + (SMALL_BUTTON_WIDTH + 4) * 2;
        modsButton = Button.builder(Component.literal("M"), _ -> openModMenu(screen))
                .bounds(modsX, smallY, SMALL_BUTTON_WIDTH, 20).build();
        Screens.getWidgets(screen).add(modsButton);

        // Add the Autcraft button at the top
        autcraftButton = Button.builder(label(), _ -> connect())
                .bounds(topX, topY, topWidth, 20).build();
        Screens.getWidgets(screen).add(autcraftButton);

        hideUnwantedWidgets(screen);
    }

    private static void hideUnwantedWidgets(Screen screen) {
        for (AbstractWidget widget : getWidgets(screen)) {
            if (widget == autcraftButton || widget == modsButton || widget == singleplayerWidget || widget == multiplayerWidget) {
                continue;
            }

            String key = translationKey(widget.getMessage());
            if (!KEEP_KEYS.contains(key)) {
                widget.visible = false;
                widget.active = false;
                Screens.getWidgets(screen).remove(widget);
            }
        }
    }

    private static void openModMenu(Screen currentScreen) {
        Minecraft mc = Minecraft.getInstance();
        try {
            Class<?> modsScreenClass = Class.forName("com.terraformersmc.modmenu.gui.ModsScreen");
            Constructor<?> constructor = modsScreenClass.getDeclaredConstructor(Screen.class);
            constructor.setAccessible(true);
            Object modsScreen = constructor.newInstance(currentScreen);

            Method setScreenMethod = null;
            for (Method m : mc.getClass().getMethods()) {
                if (m.getParameterCount() == 1 && m.getParameterTypes()[0].isAssignableFrom(Screen.class)) {
                    setScreenMethod = m;
                    break;
                }
            }
            if (setScreenMethod != null) {
                setScreenMethod.invoke(mc, modsScreen);
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private static List<AbstractWidget> getWidgets(Screen screen) {
        List<AbstractWidget> widgets = new ArrayList<>();
        for (GuiEventListener child : screen.children()) {
            if (child instanceof AbstractWidget widget) {
                widgets.add(widget);
            }
        }
        return widgets;
    }

    private static String translationKey(Component component) {
        if (component.getContents() instanceof TranslatableContents translatable) {
            return translatable.getKey();
        }
        return "";
    }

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
