package com.gtnewhorizons.aspectrecipeindex.nei;

import java.awt.Rectangle;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;

import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.FurnaceRecipes;
import net.minecraft.util.StatCollector;
import net.minecraftforge.oredict.OreDictionary;

import com.gtnewhorizons.aspectrecipeindex.AspectRecipeIndex;
import com.gtnewhorizons.aspectrecipeindex.ModItems;
import com.gtnewhorizons.aspectrecipeindex.common.items.ItemAspect;
import com.gtnewhorizons.aspectrecipeindex.mixins.late.thaumcraft.ThaumcraftAPIAccessor;

import codechicken.nei.PositionedStack;
import codechicken.nei.recipe.GuiRecipe;
import codechicken.nei.recipe.TemplateRecipeHandler;
import thaumcraft.api.aspects.Aspect;

public class InfernalFurnaceBonusHandler extends TemplateRecipeHandler {

    public static final String OVERLAY = "thaumcraft.infernal_furnace_bonus";

    @Override
    public String getRecipeName() {
        return StatCollector.translateToLocal("aspectrecipeindex.infernal_furnace_bonus.title");
    }

    @Override
    public String getOverlayIdentifier() {
        return OVERLAY;
    }

    @Override
    public String getGuiTexture() {
        return "textures/gui/container/furnace.png";
    }

    @Override
    public void drawExtras(int recipe) {
        drawProgressBar(51, 25, 176, 0, 14, 14, 100, 7);
        drawProgressBar(74, 23, 176, 14, 24, 16, 80, 0);
    }

    @Override
    public void loadCraftingRecipes(String outputId, Object... results) {
        if (outputId.equals(this.getOverlayIdentifier()) || outputId.equals("all")) {
            loadAllSmeltingBonuses();
        } else {
            super.loadCraftingRecipes(outputId, results);
        }
    }

    @Override
    public void loadUsageRecipes(String inputId, Object... ingredients) {
        if (inputId.equals(this.getOverlayIdentifier()) || inputId.equals("all")) {
            loadAllSmeltingBonuses();
        } else {
            super.loadUsageRecipes(inputId, ingredients);
        }
    }

    private void loadAllSmeltingBonuses() {
        for (Map.Entry<Object, ItemStack> entry : ThaumcraftAPIAccessor.getSmeltingBonus().entrySet()) {
            if (entry.getKey() == null || entry.getValue() == null) continue;
            List<ItemStack> ingredients = getIngredients(entry);
            if (!ingredients.isEmpty()) {
                arecipes.add(new CachedInfernalBonus(ingredients, entry.getValue()));
            }
        }
    }

    private List<ItemStack> getIngredients(Map.Entry<Object, ItemStack> entry) {
        if (entry.getKey() instanceof String oreDict) {
            return OreDictionary.getOres(oreDict);
        }
        if (entry.getKey() instanceof List<?>list && list.size() == 2
                && list.get(0) instanceof Item item
                && list.get(1) instanceof Integer meta) {
            ItemStack stack = new ItemStack(item, 1, meta);
            if (stack.getItem() == null) return new ArrayList<>();
            if (stack.getItemDamage() == OreDictionary.WILDCARD_VALUE) {
                List<ItemStack> items = new ArrayList<>();
                stack.getItem().getSubItems(stack.getItem(), CreativeTabs.tabAllSearch, items);
                items.removeIf((ItemStack s) -> FurnaceRecipes.smelting().getSmeltingResult(s) == null);
                return items;
            }
            if (FurnaceRecipes.smelting().getSmeltingResult(stack) != null) {
                return Collections.singletonList(stack);
            }
        }
        AspectRecipeIndex.LOGGER.warn(
                "Found incorrectly configured Infernal Furnace bonus item: Ingredient {}, Output {}",
                entry.getKey(),
                entry.getValue().getDisplayName());
        return new ArrayList<>();
    }

    @Override
    public void loadCraftingRecipes(ItemStack result) {
        for (Map.Entry<Object, ItemStack> entry : ThaumcraftAPIAccessor.getSmeltingBonus().entrySet()) {
            if (entry.getKey() == null || entry.getValue() == null) continue;
            if (result.isItemEqual(entry.getValue())) {
                arecipes.add(new CachedInfernalBonus(getIngredients(entry), entry.getValue()));
            }
        }
    }

    @Override
    public void loadUsageRecipes(ItemStack ingredient) {
        if (FurnaceRecipes.smelting().getSmeltingResult(ingredient) == null) return;
        for (Map.Entry<Object, ItemStack> entry : ThaumcraftAPIAccessor.getSmeltingBonus().entrySet()) {
            if (entry.getKey() == null || entry.getValue() == null) continue;
            for (ItemStack item : getIngredients(entry)) {
                if (OreDictionary.itemMatches(ingredient, item, false)) {
                    arecipes.add(new CachedInfernalBonus(item, entry.getValue()));
                    break;
                }
            }
        }
    }

    @Override
    public List<String> handleItemTooltip(GuiRecipe<?> gui, ItemStack stack, List<String> currenttip, int recipe) {
        PositionedStack result = this.arecipes.get(recipe).getResult();
        if (!gui.isMouseOver(result, recipe)) return currenttip;
        currenttip.add(StatCollector.translateToLocal("aspectrecipeindex.infernal_furnace_bonus.odds.1"));
        currenttip.add(StatCollector.translateToLocal("aspectrecipeindex.infernal_furnace_bonus.odds.2"));
        currenttip.add(StatCollector.translateToLocal("aspectrecipeindex.infernal_furnace_bonus.odds.3"));
        return currenttip;
    }

    @Override
    public void loadTransferRects() {
        transferRects.add(new RecipeTransferRect(new Rectangle(74, 23, 24, 17), OVERLAY));
    }

    private class CachedInfernalBonus extends CachedRecipe {

        private final PositionedStack ingredient;
        private final PositionedStack bonus;
        private static final PositionedStack ignis;
        static {
            ItemStack stack = new ItemStack(ModItems.itemAspect);
            ItemAspect.setAspect(stack, Aspect.FIRE);
            ignis = new PositionedStack(stack, 51, 42);
        }

        private CachedInfernalBonus(Object input, ItemStack output) {
            ingredient = new PositionedStack(input, 51, 6);
            bonus = new PositionedStack(output, 111, 24);
        }

        @Override
        public PositionedStack getIngredient() {
            return ingredient;
        }

        @Override
        public PositionedStack getResult() {
            return bonus;
        }

        @Override
        public PositionedStack getOtherStack() {
            return ignis;
        }
    }

}
