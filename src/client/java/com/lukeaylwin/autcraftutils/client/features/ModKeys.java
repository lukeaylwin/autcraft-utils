package com.lukeaylwin.autcraftutils.client.features;

import net.minecraft.client.KeyMapping;
import net.minecraft.resources.Identifier;

/**
 * One shared keybind category, so every Autcraft Utils key shows up
 * under the same "Autcraft Utils" heading in Options -> Controls.
 * A category can only be registered once, which is why it lives here.
 */
public final class ModKeys {

    public static final KeyMapping.Category CATEGORY = KeyMapping.Category.register(
            Identifier.fromNamespaceAndPath("autcraft_utils", "main"));

    private ModKeys() {
    }
}