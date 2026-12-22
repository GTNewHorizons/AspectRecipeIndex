package com.gtnewhorizons.aspectrecipeindex.nei;

import java.awt.Point;
import java.awt.Rectangle;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import net.minecraft.client.Minecraft;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.IChatComponent;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.StatCollector;

import org.lwjgl.opengl.GL11;

import com.gtnewhorizons.aspectrecipeindex.AspectRecipeIndex;
import com.gtnewhorizons.aspectrecipeindex.mixins.late.thaumcraft.GuiResearchBrowserAccessor;
import com.gtnewhorizons.aspectrecipeindex.util.Util;

import codechicken.lib.gui.GuiDraw;
import codechicken.nei.recipe.GuiRecipe;
import cpw.mods.fml.common.Loader;
import thaumcraft.api.aspects.Aspect;
import thaumcraft.api.research.ResearchCategories;
import thaumcraft.api.research.ResearchCategoryList;
import thaumcraft.api.research.ResearchItem;
import thaumcraft.client.gui.GuiResearchBrowser;
import thaumcraft.client.gui.GuiResearchRecipe;
import thaumcraft.client.lib.UtilsFX;
import thaumcraft.common.lib.research.ResearchManager;
import tuhljin.automagy.config.ModResearchItems;
import tuhljin.automagy.lib.ThaumcraftExtension;

public class ResearchInfo {

    private static final boolean AUTOMAGY = Loader.isModLoaded("Automagy");
    private static final Minecraft MC = Minecraft.getMinecraft();
    public static final int RESEARCH_OFFSET_X = 101;
    public static final int RESEARCH_OFFSET_Y = 87;
    private final boolean isResearched;
    private final String category;
    private final String research;
    private final ResearchItem researchItem;
    private final ResourceLocation icon;
    private int prevX, prevY;

    public ResearchInfo(ResearchItem researchItem, boolean isResearched) {
        this.researchItem = researchItem;
        if (researchItem != null) {
            this.category = ResearchCategories.getCategoryName(researchItem.category);
            ResearchCategoryList list = ResearchCategories.getResearchList(researchItem.category);
            if (list != null && list.icon != null) {
                icon = list.icon;
            } else {
                icon = null;
            }
            this.research = researchItem.getName();
        } else {
            category = null;
            icon = null;
            research = "N/A";
        }
        this.isResearched = isResearched;
    }

    public void onHover(List<String> list) {
        list.add(
                String.format(
                        "%s%s%s: %s",
                        EnumChatFormatting.UNDERLINE,
                        isResearched ? EnumChatFormatting.GREEN : EnumChatFormatting.RED,
                        category != null ? category : "N/A",
                        research));
        try {
            getResearchPrerequisites(list, researchItem);
        } catch (Exception ignored) {} // modded thaum is weird sometimes
        if (list.size() > 2) {
            list.add(2, "");
        }
    }

    public void onDraw(int x, int y) {
        prevX = x;
        prevY = y;
        GL11.glPushMatrix();
        GL11.glPushAttrib(GL11.GL_ENABLE_BIT);
        GL11.glEnable(GL11.GL_BLEND);
        if (icon != null) {
            UtilsFX.bindTexture(icon);
        } else {
            UtilsFX.bindTexture("textures/items/thaumonomicon.png");
        }
        GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
        GL11.glTranslated(x, y, 0);
        GL11.glScaled(0.8, 0.8, 0);
        UtilsFX.drawTexturedQuadFull(0, 0, 0.0D);

        if (!isResearched) {
            GL11.glTranslated(20, 1, 0);
            GL11.glScaled(1.9, 1.9, 0);
            GuiDraw.drawString("X", 0, 0, Util.ColorUtils.error.getColor(), false);
        }
        GL11.glPopAttrib();
        GL11.glPopMatrix();
    }

    public Rectangle getRect(GuiRecipe<?> gui, int recipeIndex) {
        final Point offset = gui.getRecipePosition(recipeIndex);
        final int width = isResearched ? 13 : 24;
        return new Rectangle(gui.guiLeft + offset.x + prevX, gui.guiTop + offset.y + prevY, width, 13);
    }

    public boolean onClick() {
        return researchItem != null && openResearch(researchItem);
    }

    private boolean openResearch(ResearchItem research) {
        if (!Util.isResearchComplete(research.key)) return findRequiredParent(research);
        // There's always an edge case...
        if (research.key.equals("CAP_iron") || research.key.equals("ROD_wood")) {
            research = ResearchCategories.getResearch("BASICTHAUMATURGY");
        } else if (research.getPages() == null) {
            AspectRecipeIndex.LOGGER.warn(
                    "Tried to show research {} in category {} which has no pages!",
                    research.key,
                    research.category);
            return false;
        }
        GuiResearchBrowserAccessor.setSelectedCategory(research.category);
        double x = research.displayColumn * 24 - RESEARCH_OFFSET_X;
        double y = research.displayRow * 24 - RESEARCH_OFFSET_Y;
        MC.displayGuiScreen(new GuiResearchRecipe(research, 0, x, y));
        MC.thePlayer.playSound("thaumcraft:page", 1.0F, 1.0F);
        return true;
    }

    private boolean findRequiredParent(ResearchItem research) {
        // Find first available unresearched parent
        if (research.parents != null) {
            for (String parent : research.parents) {
                if (!Util.isResearchComplete(parent)) {
                    return findRequiredParent(ResearchCategories.getResearch(parent));
                }
            }
        }
        if (research.parentsHidden != null) {
            for (String parent : research.parentsHidden) {
                if (!Util.isResearchComplete(parent)) {
                    return findRequiredParent(ResearchCategories.getResearch(parent));
                }
            }
        }
        if (handleSpecialTriggerResearch(research)) return true;
        if (!Util.isResearchComplete("@" + research.key) && findUnscannedClues(research)) return true;
        if (AUTOMAGY && "AUTOMAGY".equals(research.category) && hasKillScan(research)) return true;
        if (weirdUnknownEdgeCase(research)) return true;
        // Focus this research if unresearched and prereqs are met
        GuiResearchBrowserAccessor.setSelectedCategory(research.category);
        double x = research.displayColumn * 24 - RESEARCH_OFFSET_X;
        double y = research.displayRow * 24 - RESEARCH_OFFSET_Y;

        MC.displayGuiScreen(new GuiResearchBrowser(x, y));
        MC.thePlayer.playSound("thaumcraft:page", 1.0F, 1.0F);
        return true;
    }

    private boolean handleSpecialTriggerResearch(ResearchItem research) {
        if (StatCollector.canTranslate("research.trigger.desc." + research.key)) {
            MC.thePlayer.addChatMessage(new ChatComponentTranslation("research.trigger.desc." + research.key));
            MC.thePlayer.closeScreen();
            return true;
        }
        if (!Util.isResearchComplete("@" + research.key)
                && StatCollector.canTranslate("research.clue.desc." + research.key)) {
            MC.thePlayer.addChatMessage(new ChatComponentTranslation("research.clue.desc." + research.key));
            MC.thePlayer.closeScreen();
            return true;
        }
        return false;
    }

    private boolean weirdUnknownEdgeCase(ResearchItem research) {
        if (research.isHidden() && !hasTrigger(research)) {
            MC.thePlayer.addChatMessage(
                    new ChatComponentTranslation("research.trigger.desc.UNKNOWN", research.key, research.category));
            MC.thePlayer.playSound("thaumcraft:craftfail", 1.0F, 1.0F);
            MC.thePlayer.closeScreen();
            return true;
        }
        return false;
    }

    private boolean hasTrigger(ResearchItem research) {
        return (research.getAspectTriggers() != null && research.getAspectTriggers().length > 0)
                || (research.getItemTriggers() != null && research.getItemTriggers().length > 0)
                || (research.getEntityTriggers() != null && research.getEntityTriggers().length > 0)
                || (AUTOMAGY && "AUTOMAGY".equals(research.category)
                        && !Util.getKeysByValue(ModResearchItems.cluesOnKill, research.key).isEmpty());
    }

    private static boolean findUnscannedClues(ResearchItem research) {
        List<IChatComponent> requiredClues = new ArrayList<>();
        // Item scan
        ItemStack[] itemTriggers = research.getItemTriggers();
        if (itemTriggers != null && itemTriggers.length != 0) {
            requiredClues.add(
                    new ChatComponentTranslation(
                            "aspectrecipeindex.chat.itemClue",
                            Arrays.stream(itemTriggers).map(ItemStack::getDisplayName)
                                    .collect(Collectors.joining(", "))));
        }
        // Entity scan
        String[] entityTriggers = research.getEntityTriggers();
        if (entityTriggers != null && entityTriggers.length != 0) {
            requiredClues.add(
                    new ChatComponentTranslation(
                            "aspectrecipeindex.chat.mobClue",
                            Arrays.stream(entityTriggers)
                                    .map((String s) -> StatCollector.translateToLocal("entity." + s + ".name"))
                                    .collect(Collectors.joining(", "))));
        }
        // Aspect scan
        Aspect[] aspectTriggers = research.getAspectTriggers();
        if (aspectTriggers != null && aspectTriggers.length != 0) {
            requiredClues.add(
                    new ChatComponentTranslation(
                            "aspectrecipeindex.chat.aspectClue",
                            Arrays.stream(aspectTriggers).map(Aspect::getName).collect(Collectors.joining(", "))));
        }
        if (!requiredClues.isEmpty()) {
            MC.thePlayer.addChatMessage(
                    new ChatComponentTranslation("aspectrecipeindex.chat.needClue", research.getName()));
            for (IChatComponent clue : requiredClues) {
                MC.thePlayer.addChatMessage(clue);
            }

            MC.thePlayer.closeScreen();
            return true;
        }
        return false;
    }

    private boolean hasKillScan(ResearchItem research) {
        Set<String> killList = Util.getKeysByValue(ModResearchItems.cluesOnKill, research.key);
        List<String> unkilled = killList.stream()
                .filter((String kill) -> !ThaumcraftExtension.isResearchDiscovered(MC.thePlayer, kill)).toList();
        if (unkilled.isEmpty()) return false;
        MC.thePlayer.addChatMessage(
                new ChatComponentTranslation(
                        "aspectrecipeindex.chat.killScanMob",
                        research.getName(),
                        unkilled.stream().map((String s) -> StatCollector.translateToLocal("entity." + s + ".name"))
                                .collect(Collectors.joining(", "))));
        MC.thePlayer.closeScreen();
        return true;
    }

    private static void getResearchPrerequisites(List<String> list, ResearchItem researchItem) {
        if (researchItem == null) return;
        boolean hasBook = Util.playerHasBook(false);
        if (Util.isResearchComplete(researchItem.key)) {
            if (hasBook)
                list.add(EnumChatFormatting.GREEN + StatCollector.translateToLocal("aspectrecipeindex.research.known"));
            else list.add(
                    EnumChatFormatting.RED + StatCollector.translateToLocal("aspectrecipeindex.research.known.book"));
        } else {
            if (hasBook) list.add(
                    EnumChatFormatting.GREEN + StatCollector.translateToLocal("aspectrecipeindex.research.unknown"));
            else list.add(
                    EnumChatFormatting.RED + StatCollector.translateToLocal("aspectrecipeindex.research.unknown.book"));
        }
        // Parent research
        getResearchListByName(list, researchItem.parents, Util.getUsername(), "parents");
        // Parent hidden research
        getResearchListByName(list, researchItem.parentsHidden, Util.getUsername(), "parentsHidden");
        // Item scan
        if (researchItem.getItemTriggers() != null && researchItem.getItemTriggers().length != 0) {
            list.add(StatCollector.translateToLocal("aspectrecipeindex.research.prerequisites.item") + ":");
            for (ItemStack itemStack : researchItem.getItemTriggers()) {
                String displayName = itemStack.getDisplayName();
                list.add("    " + displayName);
            }
        }
        // Entity scan
        if (researchItem.getEntityTriggers() != null && researchItem.getEntityTriggers().length != 0) {
            list.add(StatCollector.translateToLocal("aspectrecipeindex.research.prerequisites.entity") + ":");
            for (String entityKey : researchItem.getEntityTriggers()) {
                String entityName = StatCollector.translateToLocal("entity." + entityKey + ".name");
                list.add("    " + entityName);
            }
        }
        // Aspect scan
        if (researchItem.getAspectTriggers() != null && researchItem.getAspectTriggers().length != 0) {
            list.add(StatCollector.translateToLocal("aspectrecipeindex.research.prerequisites.aspect") + ":");
            for (Aspect aspect : researchItem.getAspectTriggers()) {
                String aspectName = aspect.getName() + " - " + aspect.getLocalizedDescription();
                list.add("    " + aspectName);
            }
        }
        // Kill scan
        if (AUTOMAGY && researchItem.category.equals("AUTOMAGY")) {
            Set<String> killList = Util.getKeysByValue(ModResearchItems.cluesOnKill, researchItem.key);
            if (!killList.isEmpty()) {
                list.add(StatCollector.translateToLocal("aspectrecipeindex.research.prerequisites.kill") + ":");
                for (String entityKey : killList) {
                    list.add("    " + StatCollector.translateToLocal("entity." + entityKey + ".name"));
                }
            }
        }
    }

    private static void getResearchListByName(List<String> list, String[] researchKeys, String playerName,
            String keysName) {
        if (researchKeys == null || researchKeys.length == 0) return;
        int needResearch = 0;
        list.add(StatCollector.translateToLocal("aspectrecipeindex.research.prerequisites." + keysName) + ":");
        for (String researchKey : researchKeys) {
            String researchName = ResearchCategories
                    .getCategoryName(ResearchCategories.getResearch(researchKey).category) + ": "
                    + ResearchCategories.getResearch(researchKey).getName();
            if (ResearchManager.isResearchComplete(playerName, researchKey)) {
                if (researchKeys.length <= 10) {
                    researchName = EnumChatFormatting.GREEN + "" + EnumChatFormatting.STRIKETHROUGH + researchName;
                    list.add(EnumChatFormatting.RESET + "    " + researchName);
                }
            } else {
                needResearch++;
                researchName = EnumChatFormatting.RED + researchName;
                list.add(EnumChatFormatting.RESET + "    " + researchName);
            }
        }
        if (researchKeys.length > 10 && needResearch == 0) {
            list.add(
                    EnumChatFormatting.GREEN + "    "
                            + StatCollector.translateToLocal("aspectrecipeindex.research.prerequisites.allresearched"));
        }
    }

}
