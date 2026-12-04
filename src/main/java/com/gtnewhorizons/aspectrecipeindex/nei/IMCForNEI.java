package com.gtnewhorizons.aspectrecipeindex.nei;

import net.minecraft.nbt.NBTTagCompound;

import com.gtnewhorizons.aspectrecipeindex.nei.arcaneworkbench.ShapedArcaneRecipeHandler;
import com.gtnewhorizons.aspectrecipeindex.nei.arcaneworkbench.ShapelessArcaneRecipeHandler;
import com.gtnewhorizons.aspectrecipeindex.nei.arcaneworkbench.WandRecipeHandler;

import cpw.mods.fml.common.event.FMLInterModComms;

public class IMCForNEI {

    public static void IMCSender() {
        // Arcane Crafting Table
        registerHandlerInfo(ShapedArcaneRecipeHandler.class.getName(), "Thaumcraft:blockTable:15", 144);
        registerHandlerInfo(WandRecipeHandler.class.getName(), "Thaumcraft:WandCasting", 144);
        registerHandlerInfo(ShapelessArcaneRecipeHandler.class.getName(), "Thaumcraft:blockTable:15", 144);
        // Crucible
        registerHandlerInfo(AlchemyRecipeHandler.class.getName(), "Thaumcraft:blockMetalDevice", 136);
        // Runic Matrix
        registerHandlerInfo(InfusionRecipeHandler.class.getName(), "Thaumcraft:blockStoneDevice:2", 152);
        registerHandlerInfo(ItemsContainingAspectHandler.class.getName(), "Thaumcraft:ItemResearchNotes", 147);
        registerTreasureHandlerInfo(TreasureHandler.class.getName(), "Thaumcraft:ItemLootBag:0", 0);
        // Research Table
        registerHandlerInfo(AspectCombinationHandler.class.getName(), "Thaumcraft:blockTable:2", 43);

        // Arcane Crafting Table
        registerCatalystInfo(ShapedArcaneRecipeHandler.OVERLAY, "Thaumcraft:blockTable:15");
        registerCatalystInfo(WandRecipeHandler.OVERLAY, "Thaumcraft:blockTable:15");
        registerCatalystInfo(ShapelessArcaneRecipeHandler.OVERLAY, "Thaumcraft:blockTable:15");
        // Crucible
        registerCatalystInfo(AlchemyRecipeHandler.OVERLAY, "Thaumcraft:blockMetalDevice");
        // TODO Fix item render for Thaumatorium
        // Thaumatorium
        // registerCatalystInfo(AlchemyRecipeHandler.OVERLAY, "Thaumcraft:blockMetalDevice:10");
        registerCatalystInfo(InfusionRecipeHandler.OVERLAY, "Thaumcraft:blockStoneDevice:2");
        registerCatalystInfo(ItemsContainingAspectHandler.OVERLAY, "Thaumcraft:ItemThaumometer");
        // Alchemical Furnace
        registerCatalystInfo(ItemsContainingAspectHandler.OVERLAY, "Thaumcraft:blockStoneDevice");
        // TODO Advanced Alchemical Furnace render item
        // registerCatalystInfo(ItemsContainingAspectHandler.OVERLAY,
        // "Thaumcraft:blockStoneDevice");
        for (int i = 0; i < 3; i++) {
            registerCatalystInfo(TreasureHandler.OVERLAY, "Thaumcraft:ItemLootBag:" + i);
            registerCatalystInfo(TreasureHandler.OVERLAY, "Thaumcraft:blockLootCrate:" + i);
            registerCatalystInfo(TreasureHandler.OVERLAY, "Thaumcraft:blockLootUrn:" + i);
        }
        // Research Table TODO add this block to NEI
        registerCatalystInfo(AspectCombinationHandler.OVERLAY, "Thaumcraft:blockTable:2");
    }

    private static void registerHandlerInfo(String name, String stack, int height) {
        NBTTagCompound NBT = new NBTTagCompound();
        NBT.setString("handler", name);
        NBT.setString("modName", "Thaumcraft");
        NBT.setString("modId", "Thaumcraft");
        NBT.setBoolean("modRequired", true);
        NBT.setString("itemName", stack);
        NBT.setInteger("handlerHeight", height);
        NBT.setBoolean("multipleWidgetsAllowed", true);
        FMLInterModComms.sendMessage("NotEnoughItems", "registerHandlerInfo", NBT);
    }

    private static void registerTreasureHandlerInfo(String name, String stack, int height) {
        NBTTagCompound NBT = new NBTTagCompound();
        NBT.setString("handler", name);
        NBT.setString("modName", "Thaumcraft");
        NBT.setString("modId", "Thaumcraft");
        NBT.setBoolean("modRequired", true);
        NBT.setString("itemName", stack);
        NBT.setInteger("handlerHeight", height);
        NBT.setBoolean("multipleWidgetsAllowed", false);
        NBT.setBoolean("showFavoritesButton", false);
        NBT.setBoolean("showOverlayButton", false);
        FMLInterModComms.sendMessage("NotEnoughItems", "registerHandlerInfo", NBT);
    }

    private static void registerCatalystInfo(String handlerName, String stack) {
        NBTTagCompound NBT = new NBTTagCompound();
        NBT.setString("handlerID", handlerName);
        NBT.setString("itemName", stack);
        NBT.setInteger("priority", 0);
        FMLInterModComms.sendMessage("NotEnoughItems", "registerCatalystInfo", NBT);
    }

}
