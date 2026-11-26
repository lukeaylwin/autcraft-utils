package com.lukeaylwin.autcraftutils.client.features;

import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.List;

/**
 * The warp menu opened with U.
 * /spawn is pinned at the top, then a grid of warps. If they do not all fit on screen,
 * the < and > buttons at the bottom switch pages.
 * Only buttons are used, so there is no custom drawing code to break on new versions.
 */
public class WarpMenuScreen extends Screen {

    private static final int COLUMNS = 3;
    private static final int BUTTON_HEIGHT = 20;
    private static final int GAP = 4;
    private static final int TOP = 20;
    private static final int BOTTOM_AREA = 36; // space kept free for the bottom row

    private int page = 0;

    public WarpMenuScreen() {
        super(Component.literal("Warps"));
    }

    @Override
    protected void init() {
        List<WarpMenu.Warp> warps = WarpMenu.WARPS;

        int buttonWidth = Math.min(96, (this.width - 40 - GAP * (COLUMNS - 1)) / COLUMNS);
        int gridWidth = buttonWidth * COLUMNS + GAP * (COLUMNS - 1);
        int left = this.width / 2 - gridWidth / 2;

        int y = TOP;

        // Greyed-out button used as a title
        Button title = Button.builder(Component.literal("Warps"), button -> { })
                .bounds(left, y, gridWidth, BUTTON_HEIGHT).build();
        title.active = false;
        addRenderableWidget(title);
        y += BUTTON_HEIGHT + GAP;

        // /spawn, always visible
        addRenderableWidget(Button.builder(Component.literal("Spawn"), button -> {
            WarpMenu.runCommand("spawn");
            onClose();
        }).bounds(left, y, gridWidth, BUTTON_HEIGHT).build());
        y += BUTTON_HEIGHT + GAP + 4;

        // How many rows fit between here and the bottom row
        int rowHeight = BUTTON_HEIGHT + GAP;
        int rowsPerPage = Math.max(1, (this.height - y - BOTTOM_AREA) / rowHeight);
        int perPage = rowsPerPage * COLUMNS;
        int pageCount = Math.max(1, (warps.size() + perPage - 1) / perPage);
        page = Math.min(page, pageCount - 1);

        // The grid for the current page
        int start = page * perPage;
        int end = Math.min(warps.size(), start + perPage);
        for (int i = start; i < end; i++) {
            WarpMenu.Warp warp = warps.get(i);
            int index = i - start;
            int x = left + (index % COLUMNS) * (buttonWidth + GAP);
            int rowY = y + (index / COLUMNS) * rowHeight;

            addRenderableWidget(Button.builder(Component.literal(warp.label()), button -> {
                WarpMenu.warpTo(warp.warpName());
                onClose();
            }).bounds(x, rowY, buttonWidth, BUTTON_HEIGHT).build());
        }

        // Bottom row: previous page, done, next page
        int bottomY = this.height - 28;
        int arrowWidth = 30;

        Button previous = Button.builder(Component.literal("<"), button -> {
            page--;
            rebuildWidgets();
        }).bounds(left, bottomY, arrowWidth, BUTTON_HEIGHT).build();
        previous.active = page > 0;
        addRenderableWidget(previous);

        addRenderableWidget(Button.builder(Component.literal("Done"), button -> onClose())
                .bounds(left + arrowWidth + GAP, bottomY, gridWidth - 2 * (arrowWidth + GAP), BUTTON_HEIGHT)
                .build());

        Button next = Button.builder(Component.literal(">"), button -> {
            page++;
            rebuildWidgets();
        }).bounds(left + gridWidth - arrowWidth, bottomY, arrowWidth, BUTTON_HEIGHT).build();
        next.active = page < pageCount - 1;
        addRenderableWidget(next);
    }
}