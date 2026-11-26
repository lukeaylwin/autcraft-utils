package com.lukeaylwin.autcraftutils.client.features;

import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.function.BooleanSupplier;

/**
 * The small menu opened with N. One button per HUD element.
 * Only buttons are used here, so there is no custom drawing code to break on new versions.
 */
public class HudMenuScreen extends Screen {

    private static final int WIDTH = 200;
    private static final int HEIGHT = 20;
    private static final int GAP = 4;

    public HudMenuScreen() {
        super(Component.literal("HUD Hider"));
    }

    @Override
    protected void init() {
        int x = this.width / 2 - WIDTH / 2;
        int y = this.height / 2 - 60;

        // A greyed-out button works as a simple title
        Button title = Button.builder(Component.literal("HUD Hider"), button -> { })
                .bounds(x, y, WIDTH, HEIGHT).build();
        title.active = false;
        addRenderableWidget(title);
        y += HEIGHT + GAP;

        addToggle(x, y, "Chat", () -> HudHider.hideChat, () -> HudHider.hideChat = !HudHider.hideChat);
        y += HEIGHT + GAP;

        addToggle(x, y, "Sidebar", () -> HudHider.hideSidebar, () -> HudHider.hideSidebar = !HudHider.hideSidebar);
        y += HEIGHT + GAP;

        addToggle(x, y, "Boss bars", () -> HudHider.hideBossBars, () -> HudHider.hideBossBars = !HudHider.hideBossBars);
        y += HEIGHT + GAP + 6;

        addRenderableWidget(Button.builder(Component.literal("Done"), button -> onClose())
                .bounds(x, y, WIDTH, HEIGHT).build());
    }

    private void addToggle(int x, int y, String name, BooleanSupplier isHidden, Runnable toggle) {
        addRenderableWidget(Button.builder(label(name, isHidden.getAsBoolean()), button -> {
            toggle.run();
            HudHider.save();
            button.setMessage(label(name, isHidden.getAsBoolean()));
        }).bounds(x, y, WIDTH, HEIGHT).build());
    }

    private static Component label(String name, boolean hidden) {
        return Component.literal(name + ": " + (hidden ? "Hidden" : "Shown"));
    }
}