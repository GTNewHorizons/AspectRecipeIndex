package com.gtnewhorizons.aspectrecipeindex.mixins.late.thaumcraft;

import java.util.HashMap;

import net.minecraft.item.ItemStack;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

import thaumcraft.api.ThaumcraftApi;

@Mixin(value = ThaumcraftApi.class, remap = false)
public interface ThaumcraftAPIAccessor {

    @Accessor("smeltingBonus")
    static HashMap<Object, ItemStack> getSmeltingBonus() {
        throw new AssertionError();
    }
}
