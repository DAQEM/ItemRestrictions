package com.daqem.itemrestrictions.mixin.block;

import com.daqem.itemrestrictions.level.block.ItemRestrictionsBrewingStandBlockEntity;
import com.daqem.itemrestrictions.level.block.ItemRestrictionsFurnaceBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.entity.*;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Remembers the last player that used a furnace or a brewing stand. Both have a {@code stillValid} of their own.
 */
@Mixin({AbstractFurnaceBlockEntity.class, BrewingStandBlockEntity.class})
public abstract class MixinPlayerTrackingBlockEntity extends BlockEntity {

    public MixinPlayerTrackingBlockEntity(BlockEntityType<?> blockEntityType, BlockPos blockPos, BlockState blockState) {
        super(blockEntityType, blockPos, blockState);
    }

    @Inject(at = @At("TAIL"), method = "stillValid(Lnet/minecraft/world/entity/player/Player;)Z")
    private void stillValid(Player player, CallbackInfoReturnable<Boolean> cir) {
        if (player instanceof ServerPlayer serverPlayer) {
            if (this instanceof ItemRestrictionsBrewingStandBlockEntity brewingStand) {
                if (brewingStand.itemrestrictions$getPlayer() != serverPlayer) {
                    brewingStand.itemrestrictions$setPlayer(serverPlayer);
                    // The UUID is what gets saved, it stays the same when the player logs in again
                    if (!serverPlayer.getUUID().equals(brewingStand.itemrestrictions$getPlayerUUID())) {
                        brewingStand.itemrestrictions$setPlayerUUID(serverPlayer.getUUID());
                        setChanged();
                    }
                }
            }
            if (this instanceof ItemRestrictionsFurnaceBlockEntity furnace) {
                if (furnace.itemrestrictions$getPlayer() != serverPlayer) {
                    furnace.itemrestrictions$setPlayer(serverPlayer);
                    // The UUID is what gets saved, it stays the same when the player logs in again
                    if (!serverPlayer.getUUID().equals(furnace.itemrestrictions$getPlayerUUID())) {
                        furnace.itemrestrictions$setPlayerUUID(serverPlayer.getUUID());
                        setChanged();
                    }
                }
            }
        }
    }
}
