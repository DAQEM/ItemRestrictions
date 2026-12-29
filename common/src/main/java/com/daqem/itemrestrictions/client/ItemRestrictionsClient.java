package com.daqem.itemrestrictions.client;

import com.daqem.itemrestrictions.ItemRestrictions;
import com.daqem.itemrestrictions.config.ItemRestrictionsClientConfig;
import com.daqem.itemrestrictions.data.ItemRestrictionManager;
import com.daqem.itemrestrictions.data.RestrictionType;
import com.daqem.knot.Knot;
import com.daqem.knot.events.EventResult;
import com.daqem.knot.events.client.ClientLanguageEvent;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.MutableComponent;

import java.util.Collections;
import java.util.Map;
import java.util.WeakHashMap;

public class ItemRestrictionsClient {

    private static final Map<Screen, RestrictionType> SCREEN_RESTRICTIONS = Collections.synchronizedMap(new WeakHashMap<>());

    public static void init() {
        ClientLanguageEvent.registerConfigTranslations(ItemRestrictions.MOD_ID);
        ItemRestrictionsClientConfig.init();
        RestrictionTooltips.init();
        Knot.Events.Client.PLAYER_QUIT.register(player -> {
            ItemRestrictionManager.getInstance().clearClientRestrictions();
            SCREEN_RESTRICTIONS.clear();
        });

        Knot.Events.Client.SCREEN_BEFORE_RENDER.register((screen, graphics, mouseX, mouseY, partialTicks) -> {
            RestrictionType restrictionType = SCREEN_RESTRICTIONS.get(screen);
            if (restrictionType != null && restrictionType != RestrictionType.NONE) {
                renderCantCraftMessage(graphics, screen.getFont(), screen.width, screen.height, 166, restrictionType);
            }
            return EventResult.PASS;
        });
    }

    public static void setScreenRestriction(Screen screen, RestrictionType restrictionType) {
        if (screen == null) return;
        if (restrictionType == null || restrictionType == RestrictionType.NONE) {
            SCREEN_RESTRICTIONS.remove(screen);
        } else {
            SCREEN_RESTRICTIONS.put(screen, restrictionType);
        }
    }

    private static void renderCantCraftMessage(GuiGraphicsExtractor guiGraphics, Font font, int width, int height, int imageHeight, RestrictionType restrictionType) {
        MutableComponent component = ItemRestrictions.API.translatable(restrictionType.getTranslationKey()).withStyle(ChatFormatting.RED);
        guiGraphics.text(font, component, (int) ((width / 2F) - (font.width(component) / 2F)), (int) ((height - imageHeight) / 4F), 0xFFFFFFFF);
    }
}
