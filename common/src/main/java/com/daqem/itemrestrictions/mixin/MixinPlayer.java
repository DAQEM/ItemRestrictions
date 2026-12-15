package com.daqem.itemrestrictions.mixin;

import java.util.List;

import org.spongepowered.asm.mixin.Mixin;

import com.daqem.arc.data.ActionData;
import com.daqem.itemrestrictions.data.ItemRestriction;
import com.daqem.itemrestrictions.data.ItemRestrictionManager;
import com.daqem.itemrestrictions.data.RestrictionResult;
import com.daqem.itemrestrictions.level.player.ItemRestrictionsPlayer;

import net.minecraft.world.entity.player.Player;

@Mixin(Player.class)
public abstract class MixinPlayer implements ItemRestrictionsPlayer {

    @Override
    public RestrictionResult itemrestrictions$isRestricted(ActionData actionData) {
        List<ItemRestriction> itemRestrictions = ItemRestrictionManager.getInstance().getItemRestrictions();
        return itemRestrictions.stream()
                .filter(itemRestriction -> {
                    if (((Player) (Object) this).level().isClientSide()) {
                        return itemRestriction.isClientSide();
                    }
                    return true;
                })
                .map(itemRestriction -> itemRestriction.isRestricted(actionData))
                .filter(RestrictionResult::isRestricted)
                .reduce(RestrictionResult::merge)
                .orElseGet(RestrictionResult::new);
    }
}
