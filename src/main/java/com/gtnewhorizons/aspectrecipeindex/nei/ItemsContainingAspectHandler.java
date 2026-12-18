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

import com.gtnewhorizons.aspectrecipeindex.AspectRecipeIndex;
import com.gtnewhorizons.aspectrecipeindex.ModItems;
import com.gtnewhorizons.aspectrecipeindex.client.ThaumcraftHooks;
import com.gtnewhorizons.aspectrecipeindex.common.items.ItemAspect;
import com.gtnewhorizons.aspectrecipeindex.util.ARIConfig;
import com.gtnewhorizons.aspectrecipeindex.util.Util;

import codechicken.lib.gui.GuiDraw;
import codechicken.lib.gui.GuiDraw.ITooltipLineHandler;
import codechicken.nei.ItemsTooltipLineHandler;
import codechicken.nei.PositionedStack;
import codechicken.nei.recipe.GuiRecipe;
import thaumcraft.api.ThaumcraftApi;
import thaumcraft.api.aspects.Aspect;
import thaumcraft.api.aspects.AspectList;
import thaumcraft.api.research.ResearchCategories;
import thaumcraft.client.gui.GuiResearchRecipe;
import thaumcraft.common.Thaumcraft;
import thaumcraft.common.lib.crafting.ThaumcraftCraftingManager;
import thaumcraft.common.lib.research.ScanManager;

public class ItemsContainingAspectHandler extends TemplateThaumHandler {

    private static final ResourceLocation BACKGROUND = new ResourceLocation(
            AspectRecipeIndex.MODID,
            "textures/gui/itemstack_background.png");
    private static final int STACKS_OVERLAY_WIDTH = 163;
    private static final int STACKS_OVERLAY_HEIGHT = 74;
    private static final int STACKS_OVERLAY_START_X = TemplateThaumHandler.OUTPUT_X - STACKS_OVERLAY_WIDTH / 2 + 8;
    private static final int STACKS_OVERLAY_START_Y = 116 - STACKS_OVERLAY_HEIGHT;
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
                if (!Util.shouldShowAspect(aspect)) {
                    continue;
                }
                final List<ItemStack> containingItemStacks = findContainingItemStacks(aspect);
                new AspectCachedRecipe(aspect, containingItemStacks);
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
        }
        GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);

        GuiDraw.changeTexture(BACKGROUND);
        GuiDraw.drawTexturedModalRect(
                STACKS_OVERLAY_START_X,
                STACKS_OVERLAY_START_Y,
                0,
                0,
                STACKS_OVERLAY_WIDTH,
                STACKS_OVERLAY_HEIGHT);
    }

    @Override
    public void drawForeground(int recipe) {
        drawExtras(recipe);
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
            first.initStackList(fullList);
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

    protected class AspectCachedRecipe extends CachedThaumRecipe {

        private static final int STACKS_COUNT = 36;
        private final Aspect aspect;
        private final int start;
        private ItemStack[] localPageStacks;
        private List<PositionedStack> ingredients = null;
        private final PositionedStack result;
        private AspectCachedRecipe next = null;

        public AspectCachedRecipe(Aspect aspect, List<ItemStack> fullItemStackList) {
            this(aspect, fullItemStackList, 0);
        }

        private AspectCachedRecipe(Aspect aspect, List<ItemStack> fullItemStackList, int start) {
            super(true);
            this.start = start;
            this.aspect = aspect;

            final ItemStack aspectStack = new ItemStack(ModItems.itemAspect);
            ItemAspect.setAspect(aspectStack, aspect);
            this.result = new PositionedStack(aspectStack, TemplateThaumHandler.OUTPUT_X, 5);
            prereqs.add(new ResearchInfo(ResearchCategories.getResearch("ASPECTS"), true));

            arecipes.add(this);
            initStackList(fullItemStackList);
        }

        private void initStackList(List<ItemStack> fullItemStackList) {
            this.localPageStacks = getItemsInInterval(fullItemStackList);
            this.ingredients = null;

            if (next != null) {
                next.initStackList(fullItemStackList);
            } else if (start + STACKS_COUNT < fullItemStackList.size()) {
                next = new AspectCachedRecipe(aspect, fullItemStackList, start + STACKS_COUNT);
            }
        }

        @Override
        public PositionedStack getResult() {
            return result;
        }

        @Override
        public List<PositionedStack> getIngredients() {
            if (ingredients == null) {
                ingredients = new ArrayList<>(localPageStacks.length);
                for (int i = 0; i < localPageStacks.length; i++) {
                    int x = STACKS_OVERLAY_START_X + 1 /* small offset from top like in vanilla */ + i % 9 * (16 + 2);
                    int y = STACKS_OVERLAY_START_Y + 1 /* small offset from top like in vanilla */ + i / 9 * (16 + 2);
                    ItemStack stack = localPageStacks[i];
                    ingredients.add(new PositionedStack(stack, x, y));
                }
            }

            return ingredients;
        }

        private ItemStack[] getItemsInInterval(List<ItemStack> stacksIn) {
            int count = start + STACKS_COUNT <= stacksIn.size() ? STACKS_COUNT : stacksIn.size() - start;
            ItemStack[] itemStacks = new ItemStack[count];

            for (int i = 0; i < itemStacks.length; i++) {
                itemStacks[i] = stacksIn.get(start + i);
            }

            return itemStacks;
        }
    }
}
