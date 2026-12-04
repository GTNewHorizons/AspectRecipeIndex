package com.gtnewhorizons.aspectrecipeindex.nei;

import java.awt.Rectangle;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import net.minecraft.block.Block;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.StatCollector;
import net.minecraft.util.WeightedRandom;

import org.lwjgl.opengl.GL11;

import com.gtnewhorizons.aspectrecipeindex.mixins.late.thaumcraft.UtilsAccessor;

import codechicken.lib.gui.GuiDraw;
import codechicken.nei.PositionedStack;
import codechicken.nei.drawable.DrawableBuilder;
import codechicken.nei.drawable.DrawableResource;
import codechicken.nei.recipe.GuiRecipe;
import codechicken.nei.recipe.IUsageHandler;
import codechicken.nei.recipe.TemplateRecipeHandler;
import thaumcraft.api.internal.WeightedRandomLoot;
import thaumcraft.common.config.ConfigBlocks;
import thaumcraft.common.config.ConfigItems;

public class TreasureHandler extends TemplateRecipeHandler {

    public static final String OVERLAY = "thaumcraft.treasure";
    private static final DrawableResource SLOT_BACKGROUND = new DrawableBuilder(
            new ResourceLocation("nei", "textures/gui/recipe/catalyst_slot.png"),
            0,
            0,
            18,
            18).setTextureSize(18, 18).build();
    private static final DrawableResource DOWN_ARROW = new DrawableBuilder(
            new ResourceLocation("aspectrecipeindex", "textures/gui/down_arrow.png"),
            0,
            0,
            14,
            11).setTextureSize(14, 11).build();

    @Override
    public String getRecipeName() {
        return StatCollector.translateToLocal("aspectrecipeindex.treasure.title");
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
        GL11.glColor4f(1, 1, 1, 1);
        GuiDraw.changeTexture(getGuiTexture());
        GuiDraw.drawTexturedModalRect(0, 0, 7, 11, 166, 10);
        for (int y = 10; y < 130; y += 30) {
            GuiDraw.drawTexturedModalRect(0, y, 7, 25, 166, 30);
        }
        GuiDraw.drawTexturedModalRect(0, 130, 7, 25, 166, 28);
        GuiDraw.drawTexturedModalRect(0, 158, 7, 66, 166, 10);
        SLOT_BACKGROUND.draw(56, 2);
        SLOT_BACKGROUND.draw(74, 2);
        SLOT_BACKGROUND.draw(92, 2);
        CachedTreasureRecipe cachedRecipe = (CachedTreasureRecipe) arecipes.get(recipeIndex);
        for (int row = 0; row < cachedRecipe.rows; row++) {
            for (int column = 0; column < 9; column++) {
                SLOT_BACKGROUND.draw(2 + column * 18, 33 + row * 18);
            }
        }
        DOWN_ARROW.draw(76, 21);
    }

    @Override
    public void loadCraftingRecipes(String outputId, Object... results) {
        if (outputId.equals(this.getOverlayIdentifier()) || outputId.equals("all")) {
            for (int tier = 0; tier < 3; tier++) {
                addTreasureRecipes(tier);
            }
        } else {
            super.loadCraftingRecipes(outputId, results);
        }
    }

    @Override
    public IUsageHandler getUsageAndCatalystHandler(String inputId, Object... ingredients) {
        return this.getUsageHandler(inputId, ingredients); // Ignore the catalysts
    }

    @Override
    public void loadUsageRecipes(String inputId, Object... ingredients) {
        if (inputId.equals(this.getOverlayIdentifier()) || inputId.equals("all")) {
            for (int tier = 0; tier < 3; tier++) {
                addTreasureRecipes(tier);
            }
        } else {
            super.loadUsageRecipes(inputId, ingredients);
        }
    }

    // Does not include the gear
    @Override
    public void loadCraftingRecipes(ItemStack result) {
        if (lootHasItem(WeightedRandomLoot.lootBagCommon, result)) {
            addTreasureRecipes(0);
        }
        if (lootHasItem(WeightedRandomLoot.lootBagUncommon, result)) {
            addTreasureRecipes(1);
        }
        if (lootHasItem(WeightedRandomLoot.lootBagRare, result)) {
            addTreasureRecipes(2);
        }
    }

    private boolean lootHasItem(ArrayList<WeightedRandomLoot> loots, ItemStack result) {
        for (WeightedRandomLoot loot : loots) {
            ItemStack item = loot.item;
            if (item == null) continue;
            if (item.getItem() == Items.book) item = new ItemStack(Items.enchanted_book);
            if (item.getItem() == result.getItem() && item.getItemDamage() == result.getItemDamage()) return true;
        }
        return false;
    }

    @Override
    public void loadUsageRecipes(ItemStack ingredient) {
        if (ingredient != null && isTreasure(ingredient.getItem())
                && ingredient.getItemDamage() >= 0
                && ingredient.getItemDamage() < 3) {
            addTreasureRecipes(ingredient.getItemDamage());
        }
    }

    private static boolean isTreasure(Item item) {
        return item == ConfigItems.itemLootbag || Block.getBlockFromItem(item) == ConfigBlocks.blockLootCrate
                || Block.getBlockFromItem(item) == ConfigBlocks.blockLootUrn;
    }

    private void addTreasureRecipes(int tier) {
        List<ItemStack> drops = new ArrayList<>();
        List<List<Tooltip>> tooltips = new ArrayList<>();
        List<WeightedRandomLoot> loot = switch (tier) {
            case 1 -> WeightedRandomLoot.lootBagUncommon;
            case 2 -> WeightedRandomLoot.lootBagRare;
            default -> WeightedRandomLoot.lootBagCommon;
        };
        // See Utils::generateLoot
        final int MIN_ENCHANT_LEVEL = 5;
        final int MAX_ENCHANT_LEVEL = (int) (5 + tier * 0.75F * 17);
        float gearChance = 0.025F * tier * 100;
        float itemChance = 100 - gearChance;
        gearChance /= 35; // There are 35 different gear items, see Utils::getGearItemForSlot
        itemChance /= WeightedRandom.getTotalWeight(loot);
        for (WeightedRandomLoot entry : loot) {
            if (entry.item == null) continue;
            List<Tooltip> tt = new ArrayList<>();
            if (entry.item.getItem() == Items.book) {
                drops.add(new ItemStack(Items.enchanted_book));
                if (tier == 0) {
                    tt.add(new Tooltip("aspectrecipeindex.treasure.enchant.single", MIN_ENCHANT_LEVEL));
                } else {
                    tt.add(
                            new Tooltip(
                                    "aspectrecipeindex.treasure.enchant.range",
                                    MIN_ENCHANT_LEVEL,
                                    MAX_ENCHANT_LEVEL));
                }
            } else {
                drops.add(entry.item.copy());
            }
            tt.add(new Tooltip("aspectrecipeindex.treasure.chance", entry.itemWeight * itemChance));
            tooltips.add(tt);
        }
        if (tier > 0) {
            // Calculated from Utils::genGear
            final float[] tierChances = { .2506217F, .4379680F, .2413264F, .061508F, .0080384F, .0005242F, .0000135F };
            // noinspection ConstantValue
            for (int slot = 0; slot < 5; slot++) {
                // noinspection ConstantValue
                for (int quality = 0; quality <= 6; quality++) {
                    Item item = UtilsAccessor.getGearItemForSlot(slot, quality);
                    if (item == null) continue;
                    drops.add(new ItemStack(item));
                    List<Tooltip> tt = new ArrayList<>();
                    tt.add(
                            new Tooltip(
                                    "aspectrecipeindex.treasure.enchant.chance",
                                    tier * 25, // tier / 4 * 100
                                    MIN_ENCHANT_LEVEL,
                                    MAX_ENCHANT_LEVEL));
                    tt.add(new Tooltip("aspectrecipeindex.treasure.durability"));
                    tt.add(new Tooltip("aspectrecipeindex.treasure.chance", gearChance * tierChances[quality]));
                    tooltips.add(tt);
                }
            }
        }
        arecipes.add(new CachedTreasureRecipe(tier, drops, tooltips));
    }

    @Override
    public List<String> handleItemTooltip(GuiRecipe<?> gui, ItemStack stack, List<String> currenttip, int recipe) {
        CachedTreasureRecipe r = (CachedTreasureRecipe) this.arecipes.get(recipe);
        for (int i = 0; i < r.sources.size(); i++) {
            handleTooltipStack(gui, currenttip, recipe, r.sources.get(i));
        }
        for (int i = 0; i < r.drops.size(); i++) {
            handleTooltipStack(gui, currenttip, recipe, r.drops.get(i));
        }
        return currenttip;
    }

    private static void handleTooltipStack(GuiRecipe<?> gui, List<String> currenttip, int recipe,
            PositionedStack pStack) {
        if (!gui.isMouseOver(pStack, recipe) || !(pStack instanceof TooltipStack tStack)) return;
        for (Tooltip tooltip : tStack.getTooltips()) {
            currenttip.add(StatCollector.translateToLocalFormatted(tooltip.tooltip, tooltip.args));
        }
    }

    @Override
    public int getRecipeHeight(int recipeIndex) {
        return 11 + 18 * (((CachedTreasureRecipe) this.arecipes.get(recipeIndex)).rows + 1) + 6;
    }

    @Override
    public void loadTransferRects() {
        transferRects.add(new RecipeTransferRect(new Rectangle(76, 21, 14, 11), OVERLAY));
    }

    private class CachedTreasureRecipe extends CachedRecipe {

        private final List<PositionedStack> sources = new ArrayList<>();
        private final List<PositionedStack> drops = new ArrayList<>();
        public final int rows;

        private CachedTreasureRecipe(int tier, List<ItemStack> allDrops, List<List<Tooltip>> tooltips) {
            sources.add(
                    new TooltipStack(
                            new ItemStack(ConfigItems.itemLootbag, 1, tier),
                            57,
                            3,
                            Collections.singletonList(new Tooltip("aspectrecipeindex.treasure.drops", 8, 12))));
            sources.add(
                    new TooltipStack(
                            new ItemStack(ConfigBlocks.blockLootCrate, 1, tier),
                            75,
                            3,
                            Collections.singletonList(
                                    new Tooltip("aspectrecipeindex.treasure.drops", tier + 1, tier + 3))));
            sources.add(
                    new TooltipStack(
                            new ItemStack(ConfigBlocks.blockLootUrn, 1, tier),
                            93,
                            3,
                            Collections.singletonList(
                                    new Tooltip("aspectrecipeindex.treasure.drops", tier + 1, tier + 3))));

            for (int i = 0; i < allDrops.size(); i++) {
                int xPos = 3 + 18 * (i % 9);
                int yPos = 34 + 18 * (i / 9);
                this.drops.add(new TooltipStack(allDrops.get(i), xPos, yPos, tooltips.get(i)));
            }
            rows = (drops.size() + 8) / 9;
        }

        @Override
        public List<PositionedStack> getIngredients() {
            return sources;
        }

        @Override
        public PositionedStack getResult() {
            return null;
        }

        @Override
        public List<PositionedStack> getOtherStacks() {
            return drops;
        }
    }

    private static class TooltipStack extends PositionedStack {

        private final List<Tooltip> tooltips;

        public TooltipStack(Object object, int x, int y, boolean genPerms, List<Tooltip> tooltips) {
            super(object, x, y, genPerms);
            this.tooltips = tooltips;
        }

        public TooltipStack(Object object, int x, int y, List<Tooltip> tooltips) {
            this(object, x, y, true, tooltips);
        }

        public List<Tooltip> getTooltips() {
            return tooltips;
        }
    }

    private record Tooltip(String tooltip, Object... args) {}
}
