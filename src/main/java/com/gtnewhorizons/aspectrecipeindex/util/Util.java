package com.gtnewhorizons.aspectrecipeindex.util;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityClientPlayerMP;
import net.minecraft.item.ItemStack;

import com.gtnewhorizon.gtnhlib.color.ColorResource;
import com.gtnewhorizons.aspectrecipeindex.common.items.ItemAspect;

import cpw.mods.fml.common.Loader;
import cpw.mods.fml.common.Optional;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import thaumcraft.api.ThaumcraftApiHelper;
import thaumcraft.api.aspects.Aspect;
import thaumcraft.api.aspects.AspectList;
import thaumcraft.api.aspects.IEssentiaContainerItem;
import thaumcraft.api.research.ResearchCategories;
import thaumcraft.common.config.ConfigItems;
import thaumcraft.common.items.ItemWispEssence;
import vazkii.akashictome.MorphingHandler;
import vazkii.akashictome.network.NetworkHandler;
import vazkii.akashictome.network.message.MessageMorphTome;
import xonin.backhand.api.core.BackhandUtils;

public class Util {

    private static final boolean BACKHAND = Loader.isModLoaded("backhand");
    private static final boolean AKASHICTOME = Loader.isModLoaded("akashictome");
    private static final ItemStack THAUMONOMICON = new ItemStack(ConfigItems.itemThaumonomicon);

    public static boolean shouldShowRecipe(String researchKey) {
        return ResearchCategories.getResearch(researchKey) != null
                && (ARIConfig.showLockedRecipes || isResearchComplete(researchKey));
    }

    public static boolean isResearchComplete(String researchKey) {
        return ThaumcraftApiHelper.isResearchComplete(Util.getUsername(), researchKey);
    }

    public static boolean shouldShowAspect(Aspect aspect) {
        return ARIConfig.showUndiscoveredAspectRecipes
                || ThaumcraftApiHelper.hasDiscoveredAspect(getUsername(), aspect);
    }

    public static <T, E> Set<T> getKeysByValue(Map<T, E> map, E value) {
        return map.entrySet().stream().filter(entry -> Objects.equals(entry.getValue(), value)).map(Map.Entry::getKey)
                .collect(Collectors.toSet());
    }

    @SideOnly(Side.CLIENT)
    public static String getUsername() {
        if (Minecraft.getMinecraft().thePlayer != null) {
            return Minecraft.getMinecraft().thePlayer.getCommandSenderName();
        }
        return "   "; // return invalid username
    }

    public static class ColorUtils {

        private static final ColorResource.Factory color = new ColorResource.Factory("aspectrecipeindex");

        public static final ColorResource
        // spotless:off
          text             = color.rgb("text",            "0x404040"),
          instabilityOff   = color.rgb("instabilityOff",  "0xFFFFFF"),
          instability0     = color.rgb("instability0",    "0x0000AA"),
          instability1     = color.rgb("instability1",    "0x5555FF"),
          instability2     = color.rgb("instability2",    "0xAA00AA"),
          instability3     = color.rgb("instability3",    "0xFFFF55"),
          instability4     = color.rgb("instability4",    "0xFFAA00"),
          instability5     = color.rgb("instability5",    "0xAA0000"),
          experience       = color.rgb("experience",      "0x00AA00"),
          error            = color.rgb("error",           "0xAB0000");
      // spotless:on
    }

    public static List<Aspect> getEssentiaFromItem(ItemStack input) {
        List<Aspect> inputAspects = new ArrayList<>();
        if (input.getItem() instanceof ItemAspect) {
            Aspect aspect = ItemAspect.getAspect(input);
            if (aspect != null) {
                inputAspects.add(aspect);
            }
        } else if (!(input.getItem() instanceof ItemWispEssence)
                && input.getItem() instanceof IEssentiaContainerItem container) {
                    AspectList aspects = container.getAspects(input);
                    if (aspects != null && aspects.size() > 0) {
                        inputAspects.addAll(aspects.aspects.keySet());
                    }
                }
        return inputAspects;
    }

    public static boolean playerHasBook(boolean selectIt) {
        if (!ARIConfig.requireBookToSeeResearch) return true;
        EntityClientPlayerMP player = Minecraft.getMinecraft().thePlayer;
        ItemStack heldItem = player.getHeldItem();
        if (isBook(heldItem)) {
            if (selectIt && AKASHICTOME) morphAkashicTome(player, player.inventory.currentItem);
            return true;
        } else if (BACKHAND && isBook(BackhandUtils.getOffhandItem(player))) {
            if (selectIt && AKASHICTOME) morphAkashicTome(player, BackhandUtils.getOffhandSlot(player));
            return true;
        }
        for (int i = 0; i < 9; i++) {
            if (isBook(player.inventory.mainInventory[i])) {
                if (selectIt) {
                    player.inventory.currentItem = i;
                    if (AKASHICTOME) morphAkashicTome(player, i);
                }
                return true;
            }
        }
        return false;
    }

    public static boolean isBook(ItemStack item) {
        return item != null && ((item.getItem() == ConfigItems.itemThaumonomicon)
                || (AKASHICTOME && MorphingHandler.isAkashicTome(item)
                        && MorphingHandler.containsItem(item, THAUMONOMICON)));
    }

    @Optional.Method(modid = "akashictome")
    private static void morphAkashicTome(EntityClientPlayerMP player, int slot) {
        ItemStack book = player.inventory.getStackInSlot(slot);
        if (MorphingHandler.isAkashicTome(book)
                && (!MorphingHandler.isMorphedTome(book) || book.getItem() != ConfigItems.itemThaumonomicon)) {
            NetworkHandler.INSTANCE.sendToServer(new MessageMorphTome("Thaumcraft", slot));
            ItemStack newStack = MorphingHandler.getShiftStackForMod(book, "Thaumcraft");
            player.inventory.setInventorySlotContents(slot, newStack);
        }
    }
}
