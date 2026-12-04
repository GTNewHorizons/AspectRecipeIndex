package com.gtnewhorizons.aspectrecipeindex.nei;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.StatCollector;
import net.minecraft.util.WeightedRandom;

import org.lwjgl.opengl.GL11;

import com.gtnewhorizons.aspectrecipeindex.mixins.late.thaumcraft.UtilsAccessor;
import com.gtnewhorizons.aspectrecipeindex.util.Util;

import codechicken.lib.gui.GuiDraw;
import codechicken.nei.PositionedStack;
import codechicken.nei.drawable.DrawableBuilder;
import codechicken.nei.drawable.DrawableResource;
import codechicken.nei.recipe.GuiRecipe;
import codechicken.nei.recipe.IUsageHandler;
import codechicken.nei.recipe.TemplateRecipeHandler;
import thaumcraft.api.internal.WeightedRandomLoot;
import thaumcraft.common.config.ConfigItems;

public class TreasureBagHandler extends TemplateRecipeHandler {

    public static final String OVERLAY = "thaumcraft.treasure_bag";
    private static final int ITEMS_PER_PAGE = 45;
    private static final DrawableResource SLOT_BACKGROUND = new DrawableBuilder("nei:textures/slot.png", 0, 0, 18, 18)
            .setTextureSize(18, 18).build();

    @Override
    public String getRecipeName() {
        return StatCollector.translateToLocal("aspectrecipeindex.treasure_bag.title");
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
        SLOT_BACKGROUND.draw(2, 2);
        for (int row = 0; row < 5; row++) {
            for (int column = 0; column < 9; column++) {
                SLOT_BACKGROUND.draw(2 + column * 18, 33 + row * 18);
            }
        }
    }

    @Override
    public void loadCraftingRecipes(String outputId, Object... results) {
        if (outputId.equals(this.getOverlayIdentifier()) || outputId.equals("all")) {
            for (int tier = 0; tier < 3; tier++) {
                addBagRecipes(tier);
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
                addBagRecipes(tier);
            }
        } else {
            super.loadUsageRecipes(inputId, ingredients);
        }
    }

    // Does not include the gear
    @Override
    public void loadCraftingRecipes(ItemStack result) {
        if (lootHasItem(WeightedRandomLoot.lootBagCommon, result)) {
            addBagRecipes(0);
        }
        if (lootHasItem(WeightedRandomLoot.lootBagUncommon, result)) {
            addBagRecipes(1);
        }
        if (lootHasItem(WeightedRandomLoot.lootBagRare, result)) {
            addBagRecipes(2);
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
        if (ingredient != null && ingredient.getItem() == ConfigItems.itemLootbag
                && ingredient.getItemDamage() >= 0
                && ingredient.getItemDamage() < 3) {
            addBagRecipes(ingredient.getItemDamage());
        }
    }

    private void addBagRecipes(int tier) {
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
                    tt.add(new Tooltip("aspectrecipeindex.treasure_bag.enchant.single", MIN_ENCHANT_LEVEL));
                } else {
                    tt.add(
                            new Tooltip(
                                    "aspectrecipeindex.treasure_bag.enchant.range",
                                    MIN_ENCHANT_LEVEL,
                                    MAX_ENCHANT_LEVEL));
                }
            } else {
                drops.add(entry.item.copy());
            }
            tt.add(new Tooltip("aspectrecipeindex.treasure_bag.chance", entry.itemWeight * itemChance));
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
                                    "aspectrecipeindex.treasure_bag.enchant.chance",
                                    tier * 25, // tier / 4 * 100
                                    MIN_ENCHANT_LEVEL,
                                    MAX_ENCHANT_LEVEL));
                    tt.add(new Tooltip("aspectrecipeindex.treasure_bag.durability"));
                    tt.add(new Tooltip("aspectrecipeindex.treasure_bag.chance", gearChance * tierChances[quality]));
                    tooltips.add(tt);
                }
            }
        }
        for (int start = 0; start < drops.size(); start += ITEMS_PER_PAGE) {
            arecipes.add(new CachedLootBagRecipe(tier, drops, tooltips, start));
        }
    }

    @Override
    public void drawExtras(int recipeIndex) {
        GuiDraw.drawString(
                StatCollector.translateToLocal("aspectrecipeindex.treasure_bag.drops"),
                3,
                22,
                Util.ColorUtils.text.getColor(),
                false);
    }

    @Override
    public List<String> handleItemTooltip(GuiRecipe<?> gui, ItemStack stack, List<String> currenttip, int recipe) {
        CachedLootBagRecipe page = (CachedLootBagRecipe) this.arecipes.get(recipe);
        for (int i = 0; i < page.drops.size(); i++) {
            PositionedStack pStack = page.drops.get(i);
            if (!gui.isMouseOver(pStack, recipe)) continue;
            if (!(pStack instanceof TooltipStack tStack)) continue;
            for (Tooltip tooltip : tStack.getTooltips()) {
                currenttip.add(StatCollector.translateToLocalFormatted(tooltip.tooltip, tooltip.args));
            }
        }
        return currenttip;
    }

    private class CachedLootBagRecipe extends CachedRecipe {

        private final PositionedStack bag;
        private final List<PositionedStack> drops = new ArrayList<>();

        private CachedLootBagRecipe(int tier, List<ItemStack> allDrops, List<List<Tooltip>> tooltips, int start) {
            bag = new PositionedStack(new ItemStack(ConfigItems.itemLootbag, 1, tier), 3, 3);
            for (int i = start; i < Math.min(start + ITEMS_PER_PAGE, allDrops.size()); i++) {
                int position = i - start;
                drops.add(
                        new TooltipStack(
                                allDrops.get(i),
                                3 + 18 * (position % 9),
                                34 + 18 * (position / 9),
                                tooltips.get(i)));
            }
        }

        @Override
        public List<PositionedStack> getIngredients() {
            return Collections.singletonList(bag);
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
