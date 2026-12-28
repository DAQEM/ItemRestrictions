package com.daqem.itemrestrictions.mixin;

import org.spongepowered.asm.mixin.Mixin;

import com.daqem.arc.data.ActionData;
import com.daqem.itemrestrictions.data.ItemRestrictionManager;
import com.daqem.itemrestrictions.data.RestrictionResult;
import com.daqem.itemrestrictions.level.player.ItemRestrictionsPlayer;

import net.minecraft.world.entity.player.Player;

@Mixin(Player.class)
public abstract class MixinPlayer implements ItemRestrictionsPlayer {

    @Override
    public RestrictionResult itemrestrictions$isRestricted(ActionData actionData) {
        return ItemRestrictionManager.getInstance().evaluate(actionData);
    }
}
