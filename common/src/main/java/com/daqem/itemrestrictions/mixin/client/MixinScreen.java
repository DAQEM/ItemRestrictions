package com.daqem.itemrestrictions.mixin.client;

import com.daqem.itemrestrictions.client.screen.ItemRestrictionsScreen;
import com.daqem.itemrestrictions.data.RestrictionType;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Renderable;
import net.minecraft.client.gui.components.events.AbstractContainerEventHandler;
import net.minecraft.client.gui.screens.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Screen.class)
public abstract class MixinScreen extends AbstractContainerEventHandler implements Renderable, ItemRestrictionsScreen {

    @Shadow
    protected Font font;
    @Shadow
    public int width;
    @Shadow
    public int height;
    @Unique
    private RestrictionType itemrestrictions$restrictionType;

    @Override
    public void itemrestrictions$cantCraft(RestrictionType restrictionType) {
        this.itemrestrictions$restrictionType = restrictionType;
    }

    // Not injected into render: on NeoForge, AbstractContainerScreen copies that method instead of calling it.
    @Inject(
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/gui/screens/Screen;render(Lnet/minecraft/client/gui/GuiGraphics;IIF)V",
                    shift = At.Shift.AFTER
            ),
            method = "renderWithTooltip"
    )
    private void itemrestrictions$renderWithTooltip(GuiGraphics graphics, int mouseX, int mouseY, float partialTick, CallbackInfo ci) {
        if (itemrestrictions$restrictionType != null && itemrestrictions$restrictionType != RestrictionType.NONE) {
            renderCantCraftMessage(graphics, font, width, height, 166, itemrestrictions$restrictionType);
        }
    }
}
