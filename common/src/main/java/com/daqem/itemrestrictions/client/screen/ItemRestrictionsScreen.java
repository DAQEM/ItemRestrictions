package com.daqem.itemrestrictions.client.screen;

import com.daqem.knot.Knot;
import com.daqem.itemrestrictions.client.translator.ConfigTranslator;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import java.util.Map;
import java.util.WeakHashMap;
import com.daqem.itemrestrictions.ItemRestrictions;
import com.daqem.itemrestrictions.data.RestrictionType;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.MutableComponent;

public final class ItemRestrictionsScreen {
    private static final Map<Screen, RestrictionType> restrictions = new WeakHashMap<>();

    public static void init() {
        Knot.Events.Client.LANGUAGE_LOAD_TRANSLATIONS.register(ConfigTranslator::load);
        Knot.Events.Client.SCREEN_AFTER_RENDER.register((screen, graphics, mouseX, mouseY, partialTick) -> {
            RestrictionType type = restrictions.get(screen);
            if (type != null && type != RestrictionType.NONE) {
                renderCantCraftMessage(graphics, Minecraft.getInstance().font, screen.width, screen.height, 166, type);
            }
        });
    }

    public static void setRestriction(Screen screen, RestrictionType type) {
        restrictions.put(screen, type);
    }

    private static void renderCantCraftMessage(GuiGraphics guiGraphics, Font font, int width, int height, int imageHeight, RestrictionType restrictionType) {
        MutableComponent component = ItemRestrictions.API.translatable(restrictionType.getTranslationKey()).withStyle(ChatFormatting.RED);
        guiGraphics.drawString(font, component, (int) ((width / 2F) - (font.width(component) / 2F)), (int) ((height - imageHeight) / 4F), 0xFFFFFFFF);
    }
}
