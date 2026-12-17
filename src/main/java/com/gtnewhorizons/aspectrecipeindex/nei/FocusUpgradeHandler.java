package com.gtnewhorizons.aspectrecipeindex.nei;

import java.awt.Point;
import java.awt.Rectangle;
import java.util.ArrayList;
import java.util.List;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.StatCollector;

import org.lwjgl.opengl.GL11;

import com.gtnewhorizons.aspectrecipeindex.AspectRecipeIndex;
import com.gtnewhorizons.aspectrecipeindex.ModItems;
import com.gtnewhorizons.aspectrecipeindex.common.items.ItemAspect;
import com.gtnewhorizons.aspectrecipeindex.util.Util;

import codechicken.lib.gui.GuiDraw;
import codechicken.nei.ItemList;
import codechicken.nei.PositionedStack;
import codechicken.nei.drawable.DrawableBuilder;
import codechicken.nei.drawable.DrawableResource;
import codechicken.nei.recipe.GuiRecipe;
import thaumcraft.api.ThaumcraftApiHelper;
import thaumcraft.api.aspects.Aspect;
import thaumcraft.api.aspects.AspectList;
import thaumcraft.api.research.ResearchCategories;
import thaumcraft.api.wands.FocusUpgradeType;
import thaumcraft.api.wands.ItemFocusBasic;
import thaumcraft.common.lib.research.ResearchManager;

public class FocusUpgradeHandler extends TemplateThaumHandler {

    public static final String OVERLAY = "thaumcraft.focus.upgrades";
    public static final String RESEARCH = "FOCALMANIPULATION";
    private static final DrawableResource XP_ICON = new DrawableBuilder(
            new ResourceLocation("thaumcraft", "textures/gui/gui_wandtable.png"),
            200,
            16,
            16,
            16).build();
    private static final DrawableResource RIGHT_ARROW = new DrawableBuilder(
            new ResourceLocation("aspectrecipeindex", "textures/gui/right_arrow.png"),
            0,
            0,
            9,
            9).setTextureSize(9, 9).build();
    private static final List<ItemStack> ALL_FOCI = new ArrayList<>();

    @Override
    public String getRecipeName() {
        return StatCollector.translateToLocal("aspectrecipeindex.focus_upgrade.title");
    }

    @Override
    public String getOverlayIdentifier() {
        return OVERLAY;
    }

    /**
     * Modified from <a href=
     * "https://github.com/rndmorris/Salis-Arcana/blob/main/src/main/java/dev/rndmorris/salisarcana/mixins/late/thaumcraft/common/tiles/MixinTileFocalManipulator_FocusDisenchanting.java">Salis
     * Arcana's</a> focus disenchanting code.
     */
    @Override
    public void loadCraftingRecipes(ItemStack result) {
        if (!(result.getItem() instanceof ItemFocusBasic focus) || !Util.shouldShowRecipe(RESEARCH)) {
            return;
        }
        int rank = getFocusRank(focus, result);
        if (rank <= 0 || rank > 5) return;
        ItemStack copy = result.copy();
        short[] appliedUpgrades = focus.getAppliedUpgrades(copy);
        NBTTagCompound tag = copy.getTagCompound();
        if (rank == 1 && tag != null && tag.func_150296_c().size() <= 1) {
            // Remove the whole tag, since there are no more upgrades and no other properties.
            copy.setTagCompound(null);
        } else {
            appliedUpgrades[rank - 1] = -1; // Remove last upgrade
            NBTTagList upgradeListNBT = new NBTTagList();

            for (short upgrade : appliedUpgrades) {
                NBTTagCompound upgradeNBT = new NBTTagCompound();
                upgradeNBT.setShort("id", upgrade);
                upgradeListNBT.appendTag(upgradeNBT);
            }

            // noinspection DataFlowIssue
            tag.setTag("upgrade", upgradeListNBT);
        }
        new FocalUpgradeRecipe(copy, result);
    }

    @Override
    public void loadCraftingRecipes(String inputId, Object... results) {
        if (inputId.equals("item")) loadCraftingRecipes((ItemStack) results[0]);
        if (!inputId.equals(this.getOverlayIdentifier()) || !Util.shouldShowRecipe(RESEARCH)) return;
        for (ItemStack item : getAllFoci()) {
            showAllUpgrades(item, (ItemFocusBasic) item.getItem(), 0);
        }
    }

    private void showAllUpgrades(ItemStack item, ItemFocusBasic focus, int rank) {
        if (rank >= 5) return;
        rank++;
        FocusUpgradeType[] upgrades = focus.getPossibleUpgradesByRank(item, rank);
        if (upgrades == null || upgrades.length == 0) {
            AspectRecipeIndex.LOGGER
                    .info("Focus with no possible upgrades for rank {}: {}", rank, item.getDisplayName());
            return;
        }
        for (FocusUpgradeType upgrade : upgrades) {
            // A weakness of this approach is that the player may not meet the requirements of a focus upgrade, and it
            // will not be shown even with the config to show all recipes enabled.
            // An example is missing the VAMPBAT research for the Vampire Bats upgrade for the Nine Hells focus,
            if (focus.canApplyUpgrade(item, Minecraft.getMinecraft().thePlayer, upgrade, rank)) {
                ItemStack copy = item.copy();
                focus.applyUpgrade(copy, upgrade, rank);
                new FocalUpgradeRecipe(item, copy);
                showAllUpgrades(copy, focus, rank);
            }
        }
    }

    @Override
    public void loadUsageRecipes(ItemStack ingredient) {
        if (!(ingredient.getItem() instanceof ItemFocusBasic focus) || !Util.shouldShowRecipe(RESEARCH)) {
            return;
        }
        int rank = getFocusRank(focus, ingredient);
        if (rank >= 5) return;
        for (FocusUpgradeType upgrade : focus.getPossibleUpgradesByRank(ingredient, rank + 1)) {
            // A weakness of this approach is that the player may not meet the requirements of a focus upgrade, and it
            // will not be shown even with the config to show all recipes enabled.
            // An example is missing the VAMPBAT research for the Vampire Bats upgrade for the Nine Hells focus,
            if (focus.canApplyUpgrade(ingredient, Minecraft.getMinecraft().thePlayer, upgrade, rank)) {
                ItemStack copy = ingredient.copy();
                focus.applyUpgrade(copy, upgrade, rank + 1);
                new FocalUpgradeRecipe(ingredient, copy);
            }
        }
    }

    private int getFocusRank(ItemFocusBasic focus, ItemStack ingredient) {
        int rank = 0;
        for (short appliedUpgrade : focus.getAppliedUpgrades(ingredient)) {
            if (appliedUpgrade == -1) break;
            rank++;
        }
        return rank;
    }

    @Override
    public void loadUsageRecipes(String inputId, Object... ingredients) {
        if (inputId.equals("item")) loadUsageRecipes((ItemStack) ingredients[0]);
        else if (inputId.equals(this.getOverlayIdentifier())) loadCraftingRecipes(inputId, ingredients);
    }

    @Override
    public void drawBackground(int recipe) {
        RIGHT_ARROW.draw(58, 15);
        GL11.glTranslatef(0F, 6, 0F);
        super.drawBackground(recipe);
        GL11.glTranslatef(0F, -6, 0F);
        FocalUpgradeRecipe cachedRecipe = (FocalUpgradeRecipe) arecipes.get(recipe);
        GL11.glPushMatrix();
        GL11.glEnable(GL11.GL_BLEND);
        for (int i = 0; i < cachedRecipe.upgrades.size(); i++) {
            cachedRecipe.upgrades.get(i).onDraw(35 + i * 20, 35);
        }
        drawExperienceCost(cachedRecipe);
        GL11.glDisable(GL11.GL_BLEND);
        GL11.glPopMatrix();
    }

    private void drawExperienceCost(FocalUpgradeRecipe recipe) {
        GuiDraw.drawStringC(Integer.toString(recipe.rank * 8), 127, 16, Util.ColorUtils.experience.getColor(), false);
        GL11.glColor4f(1, 1, 1, 1);
        XP_ICON.draw(105, 11);
    }

    @Override
    public List<String> handleTooltip(GuiRecipe<?> gui, List<String> list, int recipeIndex) {
        Point mousePos = GuiDraw.getMousePosition();
        FocalUpgradeRecipe recipe = (FocalUpgradeRecipe) arecipes.get(recipeIndex);
        for (UpgradeWidget upgrade : recipe.upgrades) {
            if (upgrade.getRect(gui, recipeIndex).contains(mousePos)) {
                upgrade.onHover(list);
            }
        }

        Point recipePosition = gui.getRecipePosition(recipeIndex);
        if (new Rectangle(gui.guiLeft + recipePosition.x + 107, gui.guiTop + recipePosition.y + 14, 26, 11)
                .contains(mousePos)) {
            list.add(StatCollector.translateToLocal("wandtable.text2")); // Experience Cost
        }

        return super.handleTooltip(gui, list, recipeIndex);
    }

    @Override
    public void loadTransferRects() {
        super.loadTransferRects();
        this.transferRects.add(new RecipeTransferRect(new Rectangle(57, 14, 11, 11), getOverlayIdentifier()));
    }

    @SuppressWarnings("SameReturnValue")
    public static List<ItemStack> getAllFoci() {
        if (!ALL_FOCI.isEmpty()) return ALL_FOCI;
        for (ItemStack item : ItemList.items) {
            if (item != null && item.getItem() instanceof ItemFocusBasic) {
                ALL_FOCI.add(item);
            }
        }
        return ALL_FOCI;
    }

    protected class FocalUpgradeRecipe extends CachedThaumRecipe {

        final List<UpgradeWidget> upgrades = new ArrayList<>();
        int rank = 0;

        public FocalUpgradeRecipe(ItemStack original, ItemStack upgraded) {
            super(true);
            arecipes.add(this);
            prereqs.add(
                    new ResearchInfo(
                            ResearchCategories.getResearch(RESEARCH),
                            ThaumcraftApiHelper.isResearchComplete(Util.getUsername(), RESEARCH)));

            ingredients.add(new PositionedStack(original.copy(), 35, 11));
            result = new PositionedStack(upgraded, TemplateThaumHandler.OUTPUT_X, 11);
            if (upgraded.getItem() instanceof ItemFocusBasic focus) {
                rank = getFocusRank(focus, upgraded);
                for (short u : focus.getAppliedUpgrades(upgraded)) {
                    if (u == -1) continue;
                    upgrades.add(new UpgradeWidget(FocusUpgradeType.types[u]));
                }
            }
            calculateVisCost();
            addAspectsToIngredients();
        }

        private void calculateVisCost() {
            AspectList baseCost = upgrades.getLast().upgrade.aspects;
            AspectList finalCost = new AspectList();
            for (Aspect a : baseCost.getAspects()) {
                // The cost doubles for each rank, including the first
                finalCost.add(a, baseCost.getAmount(a) << rank);
            }
            aspects = ResearchManager.reduceToPrimals(finalCost);
        }

        protected void addAspectsToIngredients() {
            Aspect[] sortedAspects = aspects.getAspectsSortedAmount();
            final int baseX = 35;
            final int posY = 58;
            int count = 0;
            int xOffset = (100 - aspects.size() * 20) / 2;
            for (int column = 0; column < aspects.size(); column++) {
                Aspect aspect = sortedAspects[count++];
                int posX = baseX + column * 20 + xOffset;
                ItemStack stack = new ItemStack(ModItems.itemAspect, aspects.getAmount(aspect), 1);
                ItemAspect.setAspect(stack, aspect);
                PositionedStack positioned = new PositionedStack(stack, posX, posY, false);
                this.ingredients.add(positioned);
            }
        }
    }

    private static class UpgradeWidget {

        public int prevX, prevY;
        public final FocusUpgradeType upgrade;

        public UpgradeWidget(FocusUpgradeType upgrade) {
            this.upgrade = upgrade;
        }

        public void onDraw(int x, int y) {
            prevX = x;
            prevY = y;
            Tessellator tess = Tessellator.instance;
            FocusUpgradeType upgrade = this.upgrade;
            GuiDraw.changeTexture(upgrade.icon);
            tess.startDrawingQuads();
            tess.addVertexWithUV(x, y + 16, 1, 0.0D, 1.0D);
            tess.addVertexWithUV(x + 16, y + 16, 1, 1.0D, 1.0D);
            tess.addVertexWithUV(x + 16, y, 1, 1.0D, 0.0D);
            tess.addVertexWithUV(x, y, 1, 0.0D, 0.0D);
            tess.draw();
        }

        public Rectangle getRect(GuiRecipe<?> gui, int recipeIndex) {
            final Point offset = gui.getRecipePosition(recipeIndex);
            return new Rectangle(gui.guiLeft + offset.x + prevX, gui.guiTop + offset.y + prevY, 16, 16);
        }

        public void onHover(List<String> currenttip) {
            currenttip.add(
                    EnumChatFormatting.DARK_PURPLE + ""
                            + EnumChatFormatting.UNDERLINE
                            + this.upgrade.getLocalizedName());
            currenttip.addAll(
                    Minecraft.getMinecraft().fontRenderer
                            .listFormattedStringToWidth(this.upgrade.getLocalizedText(), 200));
        }
    }

}
