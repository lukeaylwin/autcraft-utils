package com.lukeaylwin.autcraftutils.client.features;

import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/**
 * The break reminder screen.
 * Step 1: "Take a short break?" with Yes and No.
 * Step 2 (after Yes): Go AFK, Leave server, or Back to game.
 * The game keeps running behind it on a server, so it can not be paused.
 * Only buttons are used, so there is no custom drawing code to break on new versions.
 */
public class BreakScreen extends Screen {

    private static final int WIDTH = 200;
    private static final int HEIGHT = 20;
    private static final int GAP = 4;

    /** True once the player has said yes. */
    private boolean accepted = false;

    public BreakScreen() {
        super(Component.literal("Take a short break"));
    }

    @Override
    protected void init() {
        int x = this.width / 2 - WIDTH / 2;
        int y = this.height / 2 - 50;

        if (!accepted) {
            addLabel(x, y, "Take a short break?");
            y += HEIGHT + GAP;
            addLabel(x, y, "You have been playing a while");
            y += HEIGHT + GAP + 8;

            addRenderableWidget(Button.builder(Component.literal("Yes, I'll take a break"), button -> {
                accepted = true;
                BreakReminder.resetTimer();
                rebuildWidgets();
            }).bounds(x, y, WIDTH, HEIGHT).build());
            y += HEIGHT + GAP;

            addRenderableWidget(Button.builder(Component.literal("No, not now"), button -> onClose())
                    .bounds(x, y, WIDTH, HEIGHT).build());
        } else {
            addLabel(x, y, "Enjoy your break!");
            y += HEIGHT + GAP + 8;

            addRenderableWidget(Button.builder(Component.literal("Go AFK"), button -> {
                BreakReminder.goAfk();
                onClose();
            }).bounds(x, y, WIDTH, HEIGHT).build());
            y += HEIGHT + GAP;

            addRenderableWidget(Button.builder(Component.literal("Leave server"), button -> {
                onClose();
                BreakReminder.leaveServer();
            }).bounds(x, y, WIDTH, HEIGHT).build());
            y += HEIGHT + GAP;

            addRenderableWidget(Button.builder(Component.literal("Back to game"), button -> onClose())
                    .bounds(x, y, WIDTH, HEIGHT).build());
        }
    }

    /** A greyed-out button used as a line of text. */
    private void addLabel(int x, int y, String text) {
        Button label = Button.builder(Component.literal(text), button -> { })
                .bounds(x, y, WIDTH, HEIGHT).build();
        label.active = false;
        addRenderableWidget(label);
    }

    @Override
    public void onClose() {
        // Closing without saying yes (No button or Escape) snoozes the reminder
        if (!accepted) {
            BreakReminder.snooze();
        }
        super.onClose();
    }
}