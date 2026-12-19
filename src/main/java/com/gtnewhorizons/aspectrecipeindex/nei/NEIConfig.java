package com.gtnewhorizons.aspectrecipeindex.nei;

import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.util.ResourceLocation;

import com.gtnewhorizons.aspectrecipeindex.AspectRecipeIndex;
import com.gtnewhorizons.aspectrecipeindex.nei.arcaneworkbench.ArcaneOverlayHandler;
import com.gtnewhorizons.aspectrecipeindex.nei.arcaneworkbench.ArcaneSlotPositioner;
import com.gtnewhorizons.aspectrecipeindex.nei.arcaneworkbench.ShapedArcaneRecipeHandler;
import com.gtnewhorizons.aspectrecipeindex.nei.arcaneworkbench.ShapelessArcaneRecipeHandler;
import com.gtnewhorizons.aspectrecipeindex.nei.arcaneworkbench.WandRecipeHandler;

import codechicken.nei.api.API;
import codechicken.nei.api.IConfigureNEI;
import codechicken.nei.drawable.DrawableBuilder;
import codechicken.nei.recipe.GuiRecipeTab;
import codechicken.nei.recipe.HandlerInfo;
import codechicken.nei.recipe.TemplateRecipeHandler;
import thaumcraft.client.gui.GuiArcaneWorkbench;
import thaumcraft.common.config.ConfigBlocks;
import thaumcraft.common.config.ConfigItems;
import thaumcraft.common.items.wands.foci.ItemFocusExcavation;

public class NEIConfig implements IConfigureNEI {

    @Override
    public void loadConfig() {
        // TODO show the research table block in the NEI item panel
        ItemStack researchTable = new ItemStack(ConfigBlocks.blockTable, 1, 2);
        ItemStack arcaneCraftingTable = new ItemStack(ConfigBlocks.blockTable, 1, 15);
        ItemStack crucible = new ItemStack(ConfigBlocks.blockMetalDevice);
        ItemStack runicMatrix = new ItemStack(ConfigBlocks.blockStoneDevice, 1, 2);
        ItemStack focalManipulator = new ItemStack(ConfigBlocks.blockStoneDevice, 1, 13);
        ItemStack thaumometer = new ItemStack(ConfigItems.itemThaumometer);
        ItemStack alchemicalFurnace = new ItemStack(ConfigBlocks.blockStoneDevice);
        ItemStack researchNotes = new ItemStack(ConfigItems.itemResearchNotes);
        ItemStack lootBag = new ItemStack(ConfigItems.itemLootbag);
        ItemStack bellows = new ItemStack(ConfigBlocks.blockWoodenDevice);
        ItemStack nativeCluster = new ItemStack(ConfigItems.itemNugget, 1, 16);
        ItemStack corePickaxe = new ItemStack(ConfigItems.itemPickElemental);
        ItemStack primalCrusher = new ItemStack(ConfigItems.itemPrimalCrusher);
        ItemStack dowsingExcavationFocus = new ItemStack(ConfigItems.itemFocusExcavation);
        setDowsingFocusNBT(dowsingExcavationFocus);

        registerNEIHandler(
                new ItemsContainingAspectHandler(),
                defaultBuilder(ItemsContainingAspectHandler.OVERLAY, researchNotes, 116).setShowFavoritesButton(false)
                        .setShowOverlayButton(false).build());
        API.addRecipeCatalyst(thaumometer, ItemsContainingAspectHandler.OVERLAY);
        API.addRecipeCatalyst(alchemicalFurnace, ItemsContainingAspectHandler.OVERLAY);
        // TODO Fix item render for Adv. Alchemical Furnace
        // API.addRecipeCatalyst(new ItemStack(ConfigBlocks.blockAlchemyFurnace), ItemsContainingAspectHandler.OVERLAY);

        registerNEIHandler(
                new AspectCombinationHandler(),
                defaultBuilder(AspectCombinationHandler.OVERLAY, researchTable, 43).setShowFavoritesButton(false)
                        .setShowOverlayButton(false).build());
        API.addRecipeCatalyst(researchTable, AspectCombinationHandler.OVERLAY);

        registerNEIHandler(
                new ShapedArcaneRecipeHandler(),
                defaultBuilder(ShapedArcaneRecipeHandler.OVERLAY, arcaneCraftingTable, 144).build());
        API.addRecipeCatalyst(arcaneCraftingTable, ShapedArcaneRecipeHandler.OVERLAY);

        registerNEIHandler(
                new ShapelessArcaneRecipeHandler(),
                defaultBuilder(ShapelessArcaneRecipeHandler.OVERLAY, arcaneCraftingTable, 144).build());
        API.addRecipeCatalyst(arcaneCraftingTable, ShapelessArcaneRecipeHandler.OVERLAY);

        registerNEIHandler(
                new WandRecipeHandler(),
                defaultBuilder(WandRecipeHandler.OVERLAY, arcaneCraftingTable, 144).build());
        API.addRecipeCatalyst(arcaneCraftingTable, WandRecipeHandler.OVERLAY);

        registerNEIHandler(
                new AlchemyRecipeHandler(),
                defaultBuilder(AlchemyRecipeHandler.OVERLAY, crucible, 130).build());
        API.addRecipeCatalyst(crucible, AlchemyRecipeHandler.OVERLAY);
        // TODO Fix item render for Thaumatorium
        // API.addRecipeCatalyst(new ItemStack(ConfigBlocks.blockMetalDevice, 1, 10), AlchemyRecipeHandler.OVERLAY);

        registerNEIHandler(
                new InfusionRecipeHandler(),
                defaultBuilder(InfusionRecipeHandler.OVERLAY, runicMatrix, 0).build());
        API.addRecipeCatalyst(runicMatrix, InfusionRecipeHandler.OVERLAY);

        registerNEIHandler(
                new TreasureHandler(),
                defaultBuilder(TreasureHandler.OVERLAY, lootBag, 0).setShowFavoritesButton(false)
                        .setShowOverlayButton(false).build());

        registerNEIHandler(
                new FocusUpgradeHandler(),
                defaultBuilder(FocusUpgradeHandler.OVERLAY, focalManipulator, 77).setShowFavoritesButton(false)
                        .setShowOverlayButton(false).build());
        API.addRecipeCatalyst(focalManipulator, FocusUpgradeHandler.OVERLAY);

        // TODO Replace drawn icon with fixed infernal furnace item
        registerNEIHandler(
                new InfernalFurnaceBonusHandler(),
                defaultBuilder(InfernalFurnaceBonusHandler.OVERLAY, null, 65).setDisplayImage(
                        new DrawableBuilder(
                                new ResourceLocation("thaumcraft", "textures/misc/r_infernalfurnace.png"),
                                0,
                                0,
                                16,
                                16).setTextureSize(16, 16).addPadding(-1, -1, -1, -1).build())
                        .build());
        API.addRecipeCatalyst(bellows, InfernalFurnaceBonusHandler.OVERLAY);

        registerNEIHandler(
                new NativeClusterHandler(),
                defaultBuilder(NativeClusterHandler.OVERLAY, nativeCluster, 32).build());
        API.addRecipeCatalyst(corePickaxe, NativeClusterHandler.OVERLAY);
        API.addRecipeCatalyst(primalCrusher, NativeClusterHandler.OVERLAY);
        API.addRecipeCatalyst(dowsingExcavationFocus, NativeClusterHandler.OVERLAY);

        ArcaneSlotPositioner positioner = new ArcaneSlotPositioner();
        API.registerGuiOverlay(GuiArcaneWorkbench.class, ShapedArcaneRecipeHandler.OVERLAY, positioner);
        API.registerGuiOverlay(GuiArcaneWorkbench.class, ShapelessArcaneRecipeHandler.OVERLAY, positioner);
        API.registerGuiOverlay(GuiArcaneWorkbench.class, WandRecipeHandler.OVERLAY, positioner);
        API.registerGuiOverlay(GuiArcaneWorkbench.class, "crafting", positioner);

        ArcaneOverlayHandler handler = new ArcaneOverlayHandler();
        API.registerGuiOverlayHandler(GuiArcaneWorkbench.class, handler, ShapedArcaneRecipeHandler.OVERLAY);
        API.registerGuiOverlayHandler(GuiArcaneWorkbench.class, handler, ShapelessArcaneRecipeHandler.OVERLAY);
        API.registerGuiOverlayHandler(GuiArcaneWorkbench.class, handler, WandRecipeHandler.OVERLAY);
        API.registerGuiOverlayHandler(GuiArcaneWorkbench.class, handler, "crafting");
        try {
            API.registerStackStringifyHandler(new TCAspectStringifyHandler());
        } catch (NoSuchMethodError ignored) {}

        InfusionRecipeHandler.init();
    }

    private static HandlerInfo.Builder defaultBuilder(String id, ItemStack icon, int height) {
        return new HandlerInfo.Builder(id, "Thaumcraft", "Thaumcraft").setDisplayStack(icon).setHeight(height)
                .setMultipleWidgetsAllowed(true);
    }

    private static void registerNEIHandler(TemplateRecipeHandler handler, HandlerInfo info) {
        GuiRecipeTab.handlerMap.put(handler.getOverlayIdentifier(), info);
        API.registerRecipeHandler(handler);
        API.registerUsageHandler(handler);
    }

    @Override
    public String getName() {
        return AspectRecipeIndex.NAME;
    }

    @Override
    public String getVersion() {
        return AspectRecipeIndex.VERSION;
    }

    private static void setDowsingFocusNBT(ItemStack focus) {
        NBTTagCompound nbt = new NBTTagCompound();
        NBTTagList upgradeList = new NBTTagList();
        nbt.setTag("upgrade", upgradeList);
        for (short id : new short[] { -1, -1, ItemFocusExcavation.dowsing.id, -1, -1 }) {
            NBTTagCompound f = new NBTTagCompound();
            f.setShort("id", id);
            upgradeList.appendTag(f);
        }
        focus.setTagCompound(nbt);
    }
}
