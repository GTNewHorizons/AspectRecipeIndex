package com.gtnewhorizons.aspectrecipeindex.nei;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

import net.minecraft.client.resources.I18n;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.StatCollector;
import net.minecraftforge.oredict.OreDictionary;

import org.lwjgl.opengl.GL11;

import com.gtnewhorizons.aspectrecipeindex.ModItems;
import com.gtnewhorizons.aspectrecipeindex.client.ThaumcraftHooks;
import com.gtnewhorizons.aspectrecipeindex.common.items.ItemAspect;
import com.gtnewhorizons.aspectrecipeindex.util.ARIConfig;
import com.gtnewhorizons.aspectrecipeindex.util.Util;

import codechicken.lib.gui.GuiDraw;
import codechicken.lib.gui.GuiDraw.ITooltipLineHandler;
import codechicken.lib.vec.Rectangle4i;
import codechicken.nei.ItemsTooltipLineHandler;
import codechicken.nei.PositionedStack;
import codechicken.nei.drawable.DrawableBuilder;
import codechicken.nei.drawable.DrawableResource;
import codechicken.nei.recipe.GuiRecipe;
import codechicken.nei.scroll.GuiHelper;
import thaumcraft.api.ThaumcraftApi;
import thaumcraft.api.aspects.Aspect;
import thaumcraft.api.aspects.AspectList;
import thaumcraft.api.research.ResearchCategories;
import thaumcraft.client.gui.GuiResearchRecipe;
import thaumcraft.common.Thaumcraft;
import thaumcraft.common.lib.crafting.ThaumcraftCraftingManager;
import thaumcraft.common.lib.research.ScanManager;

public class ItemsContainingAspectHandler extends TemplateThaumHandler {

    private static final DrawableResource SLOT_ROW = new DrawableBuilder(
            new ResourceLocation("minecraft", "textures/gui/container/inventory.png"),
            7,
            83,
            162,
            18).build();
    private static final int STACKS_OVERLAY_START_X = 2;
    private static final int STACKS_OVERLAY_START_Y = 30;
    public static final String OVERLAY = "thaumcraft.items_containing_aspect";
    private int ticks;

    private ITooltipLineHandler aspectsTooltipLineHandler = null;
    private ItemStack aspectsTooltipStack = null;

    @Override
    public String getRecipeName() {
        return StatCollector.translateToLocal("aspectrecipeindex.items_containing_aspect.title");
    }

    @Override
    public String getOverlayIdentifier() {
        return OVERLAY;
    }

    protected AspectList getAspectsForItemStack(ItemStack stack) {
        final int hash = ScanManager.generateItemHash(stack.getItem(), stack.getItemDamage());
        final List<String> list = Thaumcraft.proxy.getScannedObjects().get(Util.getUsername());

        if (ARIConfig.showUnscannedItems
                || (list != null && (list.contains("@" + hash) || list.contains("#" + hash)))) {
            final AspectList tags = ThaumcraftCraftingManager.getObjectTags(stack);
            return ThaumcraftCraftingManager.getBonusTags(stack, tags);
        }

        return null;
    }

    @Override
    public List<String> handleItemTooltip(GuiRecipe<?> gui, ItemStack stack, List<String> currenttip, int recipe) {
        if (stack == null) {
            this.aspectsTooltipStack = null;
            this.aspectsTooltipLineHandler = null;
        } else if (aspectsTooltipStack == null || !ItemStack.areItemStacksEqual(aspectsTooltipStack, stack)) {
            final AspectList tags = getAspectsForItemStack(stack);
            this.aspectsTooltipStack = stack;
            this.aspectsTooltipLineHandler = null;

            if (tags != null && tags.size() > 0) {
                final List<ItemStack> inputs = new ArrayList<>();

                for (Aspect aspect : tags.getAspectsSortedAmount()) {
                    final ItemStack aspectStack = new ItemStack(ModItems.itemAspect);
                    ItemAspect.setAspect(aspectStack, aspect);
                    aspectStack.stackSize = tags.getAmount(aspect);
                    inputs.add(aspectStack);
                }

                this.aspectsTooltipLineHandler = new ItemsTooltipLineHandler(
                        StatCollector.translateToLocal("aspectrecipeindex.items_containing_aspect.aspect_list"),
                        inputs,
                        true,
                        Integer.MAX_VALUE);
            }
        }

        if (this.aspectsTooltipLineHandler != null) {
            currenttip.add(GuiDraw.TOOLTIP_HANDLER + GuiDraw.getTipLineId(this.aspectsTooltipLineHandler));
        }

        return currenttip;
    }

    @Override
    public void loadCraftingRecipes(ItemStack ingredient) {
        if (ingredient.getItem() instanceof ItemAspect && Util.shouldShowAspect(ItemAspect.getAspect(ingredient))) {
            final List<ItemStack> containingItemStacks = findContainingItemStacks(ItemAspect.getAspect(ingredient));
            if (!containingItemStacks.isEmpty()) {
                new AspectCachedRecipe(ItemAspect.getAspect(ingredient), containingItemStacks);
            }
        }
    }

    @Override
    public void loadCraftingRecipes(String outputId, Object... results) {
        if (outputId.equals(this.getOverlayIdentifier())) {
            for (Aspect aspect : Aspect.aspects.values()) {
                if (!Util.shouldShowAspect(aspect)) continue;
                final List<ItemStack> containingItemStacks = findContainingItemStacks(aspect);
                if (!containingItemStacks.isEmpty()) {
                    new AspectCachedRecipe(aspect, containingItemStacks);
                }
            }
        } else if (outputId.equals("item")) {
            this.loadCraftingRecipes((ItemStack) results[0]);
        }
    }

    @Override
    public void drawBackground(int recipe) {
        super.drawBackground(recipe);

        if (!ARIConfig.showUnscannedItems && !ThaumcraftHooks.isDataLoaded()) {
            GuiDraw.drawString(
                    I18n.format(
                            "aspectrecipeindex.items_containing_aspect.still_load",
                            ThaumcraftHooks.getItemsLoaded(),
                            ThaumcraftHooks.getTotalToLoad()),
                    2,
                    32,
                    Util.ColorUtils.text.getColor(),
                    true);
            GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
            return;
        }

        final Rectangle4i clip = GuiHelper.getScissorBounds();
        AspectCachedRecipe r = (AspectCachedRecipe) arecipes.get(recipe);
        if (clip == null) {
            for (int i = 0; i < r.rows; i++) {
                SLOT_ROW.draw(STACKS_OVERLAY_START_X, STACKS_OVERLAY_START_Y + i * 18);
            }
        } else {
            int startY = STACKS_OVERLAY_START_Y;
            int rowHeight = 18;

            int firstRow = Math.max(0, (clip.y - startY) / rowHeight);
            int lastRow = Math.min(r.rows - 1, (clip.y + clip.h - 1 - startY) / rowHeight);

            for (int i = firstRow; i <= lastRow; i++) {
                SLOT_ROW.draw(STACKS_OVERLAY_START_X, startY + i * rowHeight);
            }
        }
    }

    @Override
    public void onUpdate() {
        if (ARIConfig.showUnscannedItems || ThaumcraftHooks.isDataLoaded()) {
            return;
        }
        if (ticks < -1) {
            ticks = -1;
        }

        if (ticks % 200 == 0 && !arecipes.isEmpty() && arecipes.getFirst() instanceof AspectCachedRecipe first) {
            final List<ItemStack> fullList = findContainingItemStacks(first.aspect);
            first.setIngredients(fullList);
        }

        ticks++;
    }

    private List<ItemStack> findContainingItemStacks(Aspect aspect) {
        if (ARIConfig.showUnscannedItems) {
            return findAllRegisteredItemStacks(aspect);
        }

        ArrayList<ItemStack> stacks = new ArrayList<>();
        List<String> list = Thaumcraft.proxy.getScannedObjects().get(Util.getUsername());

        if (list != null) {
            for (String itemStackCache : list) { // every string represents cache of itemstack, like @12921929129
                try {
                    itemStackCache = itemStackCache.substring(1); // here we get rid of @

                    ItemStack is = GuiResearchRecipe.getFromCache(Integer.parseInt(itemStackCache));
                    if (is == null) continue;

                    AspectList tags = ThaumcraftCraftingManager.getObjectTags(is);
                    tags = ThaumcraftCraftingManager.getBonusTags(is, tags);

                    if (tags.size() <= 0) continue;

                    ItemStack is2 = is.copy();
                    is2.stackSize = Math.min(tags.getAmount(aspect), 64); // Aspects are hard coded at 64 max per item
                    if (is2.stackSize <= 0) continue;

                    stacks.add(is2);
                } catch (NumberFormatException ignored) {}
            }
        }

        stacks.sort(Comparator.<ItemStack>comparingInt(itemStack -> itemStack.stackSize).reversed());

        return stacks;
    }

    private List<ItemStack> findAllRegisteredItemStacks(Aspect aspect) {
        ArrayList<ItemStack> stacks = new ArrayList<>();

        // noinspection rawtypes
        for (Map.Entry<List, AspectList> entry : ThaumcraftApi.objectTags.entrySet()) {
            int amount = Math.min(entry.getValue().getAmount(aspect), 64);
            if (amount <= 0) continue;

            List<?> key = entry.getKey();
            if (key.size() < 2 || !(key.get(0) instanceof Item item)
                    || !(key.get(1) instanceof Integer meta)
                    || Item.getIdFromItem(item) < 1) { // Some mods disable items by setting negative ids
                continue;
            }

            if (meta == OreDictionary.WILDCARD_VALUE) {
                if (ThaumcraftApi.objectTags.containsKey(Arrays.asList(item, 0))) continue;
                meta = 0;
            }

            stacks.add(new ItemStack(item, amount, meta));
        }

        stacks.sort(Comparator.<ItemStack>comparingInt(itemStack -> itemStack.stackSize).reversed());
        return stacks;
    }

    @Override
    public int getRecipeHeight(int recipeIndex) {
        return STACKS_OVERLAY_START_Y + 18 * ((AspectCachedRecipe) this.arecipes.get(recipeIndex)).rows + 2;
    }

    @Override
    public List<PositionedStack> getAuxiliaryStacks(int recipe) {
        return arecipes.get(recipe).getAuxiliaries();
    }

    protected class AspectCachedRecipe extends CachedThaumRecipe {

        private final Aspect aspect;
        private final List<PositionedStack> ingredients = new ArrayList<>();
        private final PositionedStack result;
        public final int rows;

        public AspectCachedRecipe(Aspect aspect, List<ItemStack> items) {
            super(true);
            this.aspect = aspect;

            final ItemStack aspectStack = new ItemStack(ModItems.itemAspect);
            ItemAspect.setAspect(aspectStack, aspect);
            this.result = new PositionedStack(aspectStack, TemplateThaumHandler.OUTPUT_X, 5);
            prereqs.add(new ResearchInfo(ResearchCategories.getResearch("ASPECTS"), true));

            setIngredients(items);
            rows = (items.size() + 8) / 9;
            arecipes.add(this);
        }

        private void setIngredients(List<ItemStack> fullItemStackList) {
            for (int i = 0; i < fullItemStackList.size(); i++) {
                final int x = STACKS_OVERLAY_START_X + 1 + i % 9 * 18;
                final int y = STACKS_OVERLAY_START_Y + 1 + i / 9 * 18;
                ItemStack stack = fullItemStackList.get(i);
                ingredients.add(new PositionedStack(stack, x, y, false));
            }
        }

        @Override
        public PositionedStack getResult() {
            return result;
        }

        @Override
        public List<PositionedStack> getAuxiliaries() {
            return ingredients;
        }
    }
}
