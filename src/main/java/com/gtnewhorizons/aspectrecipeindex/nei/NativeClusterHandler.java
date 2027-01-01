package com.gtnewhorizons.aspectrecipeindex.nei;

import java.awt.Rectangle;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import net.minecraft.block.Block;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.StatCollector;
import net.minecraftforge.oredict.OreDictionary;

import com.gtnewhorizons.aspectrecipeindex.AspectRecipeIndex;

import codechicken.nei.PositionedStack;
import codechicken.nei.drawable.DrawableBuilder;
import codechicken.nei.drawable.DrawableResource;
import codechicken.nei.recipe.TemplateRecipeHandler;
import thaumcraft.common.lib.utils.Utils;

public class NativeClusterHandler extends TemplateRecipeHandler {

    public static final String OVERLAY = "thaumcraft.native_clusters";
    private static final DrawableResource SLOT_BACKGROUND = new DrawableBuilder(
            new ResourceLocation("nei", "textures/gui/recipe/catalyst_slot.png"),
            0,
            0,
            18,
            18).setTextureSize(18, 18).build();
    private static final DrawableResource ARROW = new DrawableBuilder(
            new ResourceLocation("minecraft", "textures/gui/container/crafting_table.png"),
            90,
            35,
            22,
            15).build();
    private static final DrawableResource BIG_SLOT_BACKGROUND = new DrawableBuilder(
            new ResourceLocation("minecraft", "textures/gui/container/crafting_table.png"),
            119,
            30,
            26,
            26).build();

    @Override
    public String getRecipeName() {
        return StatCollector.translateToLocal("aspectrecipeindex.native_clusters.title");
    }

    @Override
    public String getOverlayIdentifier() {
        return OVERLAY;
    }

    @Override
    public String getGuiTexture() {
        return "nei:textures/gui/recipebg.png";
    }

    @Override
    public void drawBackground(int recipeIndex) {
        SLOT_BACKGROUND.draw(36, 4);
        ARROW.draw(68, 5);
        BIG_SLOT_BACKGROUND.draw(105, 0);
    }

    @Override
    public void loadCraftingRecipes(String outputId, Object... results) {
        if (outputId.equals(this.getOverlayIdentifier()) || outputId.equals("all")) {
            addAllClusterRecipes();
        } else {
            super.loadCraftingRecipes(outputId, results);
        }
    }

    @Override
    public void loadUsageRecipes(String inputId, Object... ingredients) {
        if (inputId.equals(this.getOverlayIdentifier()) || inputId.equals("all")) {
            addAllClusterRecipes();
        } else {
            super.loadUsageRecipes(inputId, ingredients);
        }
    }

    private void addAllClusterRecipes() {
        Map<String, List<ItemStack>> oresByOutput = new HashMap<>();
        for (Map.Entry<List<Object>, ItemStack> entry : Utils.specialMiningResult.entrySet()) {
            if (entry.getKey() == null || entry.getValue() == null) continue;
            ItemStack ore = getOre(entry);
            if (ore == null) continue;
            ItemStack output = entry.getValue();
            String key = Item.itemRegistry.getNameForObject(output.getItem()) + ":" + output.getItemDamage();
            oresByOutput.computeIfAbsent(key, k -> new ArrayList<>()).add(ore);
        }
        for (List<ItemStack> ores : oresByOutput.values()) {
            if (!ores.isEmpty()) {
                ItemStack stack = ores.getFirst();
                arecipes.add(
                        new CachedClusterRecipe(
                                ores,
                                Utils.specialMiningResult.get(Arrays.asList(stack.getItem(), stack.getItemDamage()))));
            }
        }
    }

    // Why doesn't this use oredict like the infernal furnace?
    private ItemStack getOre(Map.Entry<List<Object>, ItemStack> entry) {
        if (entry.getKey() instanceof List<?>list && list.size() == 2
                && list.get(0) instanceof Item item
                && list.get(1) instanceof Integer meta) {
            ItemStack stack = new ItemStack(item, 1, meta);
            if (Block.getBlockFromItem(stack.getItem()) != null) {
                return stack;
            }
        }
        AspectRecipeIndex.LOGGER.warn(
                "Found incorrectly configured native cluster drop: Ore {}, Cluster {}",
                entry.getKey(),
                entry.getValue().getDisplayName());
        return null;
    }

    @Override
    public void loadCraftingRecipes(ItemStack result) {
        List<ItemStack> ores = new ArrayList<>();
        for (Map.Entry<List<Object>, ItemStack> entry : Utils.specialMiningResult.entrySet()) {
            if (entry.getKey() == null || entry.getValue() == null) continue;
            ItemStack ore = getOre(entry);
            if (ore != null && OreDictionary.itemMatches(result, entry.getValue(), false)) {
                ores.add(ore);
            }
        }
        if (!ores.isEmpty()) {
            arecipes.add(new CachedClusterRecipe(ores, new ItemStack(result.getItem(), 1, result.getItemDamage())));
        }
    }

    @Override
    public void loadUsageRecipes(ItemStack ingredient) {
        for (Map.Entry<List<Object>, ItemStack> entry : Utils.specialMiningResult.entrySet()) {
            if (entry.getKey() == null || entry.getValue() == null) continue;
            ItemStack ore = getOre(entry);
            if (ore != null && OreDictionary.itemMatches(ingredient, ore, false)) {
                arecipes.add(new CachedClusterRecipe(Collections.singletonList(ore), entry.getValue()));
            }
        }
    }

    @Override
    public void loadTransferRects() {
        transferRects.add(new RecipeTransferRect(new Rectangle(67, 5, 24, 16), OVERLAY));
    }

    private class CachedClusterRecipe extends CachedRecipe {

        private final PositionedStack ores;
        private final PositionedStack cluster;

        CachedClusterRecipe(List<ItemStack> ores, ItemStack cluster) {
            this.ores = new PositionedStack(ores, 37, 5);
            this.cluster = new PositionedStack(cluster, 110, 5);
        }

        @Override
        public PositionedStack getIngredient() {
            return ores;
        }

        @Override
        public PositionedStack getResult() {
            return cluster;
        }

    }

}
