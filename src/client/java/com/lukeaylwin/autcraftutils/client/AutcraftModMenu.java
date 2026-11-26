package com.lukeaylwin.autcraftutils.client;

import com.terraformersmc.modmenu.api.ConfigScreenFactory;
import com.terraformersmc.modmenu.api.ModMenuApi;
import net.fabricmc.loader.api.FabricLoader;

/**
 * Tells Mod Menu how to open our settings screen.
 * Mod Menu only loads this class if it is installed, so the mod works fine without it.
 */
public class AutcraftModMenu implements ModMenuApi {

    @Override
    public ConfigScreenFactory<?> getModConfigScreenFactory() {
        // The settings screen needs Cloth Config. If it is missing, the button just stays on the Mods screen.
        if (!FabricLoader.getInstance().isModLoaded("cloth-config")) {
            return parent -> parent;
        }
        return SettingsScreen::create;
    }
}