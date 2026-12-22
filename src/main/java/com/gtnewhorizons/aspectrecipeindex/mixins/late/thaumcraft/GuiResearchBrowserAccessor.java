package com.gtnewhorizons.aspectrecipeindex.mixins.late.thaumcraft;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

import thaumcraft.client.gui.GuiResearchBrowser;

@Mixin(value = GuiResearchBrowser.class, remap = false)
public interface GuiResearchBrowserAccessor {

    @Accessor("selectedCategory")
    static void setSelectedCategory(String category) {
        throw new AssertionError();
    }
}
