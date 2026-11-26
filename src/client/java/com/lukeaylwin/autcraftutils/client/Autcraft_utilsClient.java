package com.lukeaylwin.autcraftutils.client;

import com.lukeaylwin.autcraftutils.client.features.BreakReminder;
import com.lukeaylwin.autcraftutils.client.features.ChatCalculator;
import com.lukeaylwin.autcraftutils.client.features.HudHider;
import com.lukeaylwin.autcraftutils.client.features.NameChime;
import com.lukeaylwin.autcraftutils.client.features.ReplyKey;
import com.lukeaylwin.autcraftutils.client.features.Timers;
import com.lukeaylwin.autcraftutils.client.features.TitleScreenTweaks;
import com.lukeaylwin.autcraftutils.client.features.WarpMenu;
import net.fabricmc.api.ClientModInitializer;

public class Autcraft_utilsClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        // Load saved settings first, so the features start with them
        ModConfig.load();

        NameChime.init();
        ReplyKey.init();
        ChatCalculator.init();
        Timers.init();
        HudHider.init();
        WarpMenu.init();
        BreakReminder.init();
        TitleScreenTweaks.init();
    }
}