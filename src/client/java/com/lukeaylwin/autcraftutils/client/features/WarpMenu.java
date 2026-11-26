package com.lukeaylwin.autcraftutils.client.features;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ServerData;

import java.util.List;
import java.util.Locale;

/**
 * Press U to open a menu of warp buttons. Each button runs /warp <name>.
 * The menu only opens when you are connected to Autcraft.
 */
public final class WarpMenu {

    // =====================================================================
    //  EDIT THIS LIST TO ADD, REMOVE OR RENAME WARPS
    //
    //  new Warp("Button text", "exact warp name")
    //
    //  To add a warp, add one line in the same style before the closing bracket.
    //  The second part must match the real /warp name exactly (Shops has a capital S).
    // =====================================================================
    public static final List<Warp> WARPS = List.of(
            new Warp("Calm Rooms", "calmrooms"),
            new Warp("Enderman Farm", "endermanfarm"),
            new Warp("Farm", "farm"),
            new Warp("Jobs", "jobs"),
            new Warp("Minigames", "minigames"),
            new Warp("Mob Farm", "mobfarm"),
            new Warp("Shops", "Shops"),
            new Warp("Spam Rooms", "spamrooms"),
            new Warp("Spawn 1", "spawn1"),
            new Warp("Spawn 2", "spawn2"),
            new Warp("Spawn 3", "spawn3"),
            new Warp("Spawn 4", "spawn4"),
            new Warp("Tardis", "tardis"),
            new Warp("Tardis 1", "tardis1"),
            new Warp("Wither", "wither"),
            new Warp("Worlds", "worlds")
    );
    // =====================================================================

    /** A button label and the warp name it runs. */
    public record Warp(String label, String warpName) {
    }

    // ---- Settings ----
    public static boolean enabled = true;
    /** Set to false while testing in singleplayer, so the menu opens anywhere. */
    public static boolean onlyOnAutcraft = true;
    // ------------------

    private static KeyMapping menuKey;

    private WarpMenu() {
    }

    public static void init() {
        menuKey = KeyMappingHelper.registerKeyMapping(new KeyMapping(
                "key.autcraft_utils.warp_menu",
                InputConstants.Type.KEYBOARD,
                InputConstants.KEY_U,
                ModKeys.CATEGORY));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (menuKey.consumeClick()) {
                if (!enabled || client.gui.screen() != null || client.player == null) {
                    continue;
                }
                if (onlyOnAutcraft && !isOnAutcraft(client)) {
                    continue;
                }
                client.gui.setScreen(new WarpMenuScreen());
            }
        });
    }

    private static boolean isOnAutcraft(Minecraft mc) {
        ServerData server = mc.getCurrentServer();
        if (server == null) {
            return false; // singleplayer
        }
        return server.ip.toLowerCase(Locale.ROOT).contains("autcraft.com");
    }

    /** Runs /warp <name> for you. The leading slash is not needed here. */
    public static void warpTo(String warpName) {
        runCommand("warp " + warpName);
    }

    public static void runCommand(String command) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null) {
            mc.player.connection.sendCommand(command);
        }
    }
}