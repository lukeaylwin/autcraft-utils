package com.lukeaylwin.autcraftutils.client.mixin;

import net.minecraft.client.gui.screens.TitleScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/**
 * Removes the "Minecraft 26.3 (N Mods)" text in the bottom left of the title screen.
 * <p>
 * It works by replacing the text that the title screen draws with an empty string, so nothing is drawn.
 * There are two methods because the draw call comes in two versions (with and without a shadow option).
 * Only the one the title screen really uses does anything.
 * <p>
 * priority = 2000 makes this run after other mods that change the same text (such as Mod Menu,
 * which adds the "(N Mods)" part), so ours has the final say.
 * <p>
 * require = 0 means: if a target is not found, skip it quietly instead of crashing the game.
 * <p>
 * IF THE GAME CRASHES ON LAUNCH with a message mentioning TitleScreenMixin: open
 * autcraft_utils.client.mixins.json and delete the "TitleScreenMixin" line.
 */
@Mixin(value = TitleScreen.class, priority = 2000)
public class TitleScreenMixin {

    // Draw call without the shadow option
    @ModifyArg(
            method = "extractRenderState",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;text(Lnet/minecraft/client/gui/Font;Ljava/lang/String;III)V"
            ),
            index = 1,
            require = 0
    )
    private String autcraftutils$hideVersionText(String original) {
        return "";
    }

    // Draw call with the shadow option
    @ModifyArg(
            method = "extractRenderState",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;text(Lnet/minecraft/client/gui/Font;Ljava/lang/String;IIIZ)V"
            ),
            index = 1,
            require = 0
    )
    private String autcraftutils$hideVersionTextWithShadow(String original) {
        return "";
    }
}