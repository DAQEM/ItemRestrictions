package com.daqem.itemrestrictions.event;

import com.daqem.itemrestrictions.data.ItemRestrictionManager;
import com.daqem.itemrestrictions.networking.clientbound.ClientboundRestrictionPacket;
import com.daqem.itemrestrictions.networking.clientbound.ClientboundUpdateItemRestrictionsPacket;
import com.daqem.knot.Knot;
import net.minecraft.world.inventory.AnvilMenu;
import net.minecraft.world.inventory.SmithingMenu;
import net.minecraft.world.item.Items;
import com.daqem.arc.api.action.data.ActionDataBuilder;
import com.daqem.arc.api.action.data.IActionDataType;
import com.daqem.arc.api.player.ArcPlayer;
import com.daqem.arc.api.player.ArcServerPlayer;
import com.daqem.itemrestrictions.ItemRestrictions;
import com.daqem.itemrestrictions.data.RestrictionResult;
import com.daqem.itemrestrictions.data.RestrictionType;
import com.daqem.itemrestrictions.level.player.ItemRestrictionsPlayer;
import com.daqem.knot.events.EventPriority;
import com.daqem.knot.events.EventResult;
import com.daqem.knot.events.common.block.BlockEvent;
import com.daqem.knot.events.common.entity.EntityEvent;
import com.daqem.knot.events.common.item.ItemEvent;
import net.minecraft.ChatFormatting;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

public class ItemRestrictionsEvents {

    public static void registerEvents() {
        BlockEvent.BREAK_BLOCK.register((serverLevel, blockPos, blockState, serverPlayer) -> {
            if (serverPlayer instanceof ItemRestrictionsPlayer itemRestrictionsPlayer && serverPlayer instanceof ArcServerPlayer arcServerPlayer) {
                if (blockState != null) {
                    RestrictionResult result = itemRestrictionsPlayer.itemrestrictions$isRestricted(
                            new ActionDataBuilder(arcServerPlayer, null)
                                    .withData(IActionDataType.ITEM_STACK, blockState.getBlock().asItem().getDefaultInstance())
                                    .withData(IActionDataType.ITEM, blockState.getBlock().asItem())
                                    .withData(IActionDataType.BLOCK_STATE, blockState)
                                    .withData(IActionDataType.BLOCK_POSITION, blockPos)
                                    .withData(IActionDataType.WORLD, serverLevel)
                                    .build());

                    if (result.isRestricted(RestrictionType.BREAK_BLOCK)) {
                        serverPlayer.sendSystemMessage(ItemRestrictions.API.translatable(RestrictionType.BREAK_BLOCK.getTranslationKey()).withStyle(ChatFormatting.RED), true);
                        return EventResult.INTERRUPT_FALSE;
                    }
                }


                ItemStack usedItemStack = serverPlayer.getMainHandItem();
                RestrictionResult result = itemRestrictionsPlayer.itemrestrictions$isRestricted(
                        new ActionDataBuilder(arcServerPlayer, null)
                                .withData(IActionDataType.ITEM_STACK, usedItemStack)
                                .withData(IActionDataType.ITEM, usedItemStack.getItem())
                                .withData(IActionDataType.BLOCK_STATE, blockState)
                                .withData(IActionDataType.BLOCK_POSITION, blockPos)
                                .withData(IActionDataType.WORLD, serverLevel)
                                .build());

                if (result.isRestricted(RestrictionType.ITEM_BREAK_BLOCK)) {
                    serverPlayer.sendSystemMessage(ItemRestrictions.API.translatable(RestrictionType.ITEM_BREAK_BLOCK.getTranslationKey()).withStyle(ChatFormatting.RED), true);
                    return EventResult.INTERRUPT_FALSE;
                }
            }
            return EventResult.PASS;
        }, EventPriority.HIGHEST);

        BlockEvent.GET_DESTROY_SPEED.register((player, blockState, blockPos, itemStack, mutableFloat) -> {
            if (player instanceof ItemRestrictionsPlayer itemRestrictionsPlayer && player instanceof ArcPlayer arcPlayer) {
                if (blockState != null) {
                    RestrictionResult result = itemRestrictionsPlayer.itemrestrictions$isRestricted(
                            new ActionDataBuilder(arcPlayer, null)
                                    .withData(IActionDataType.ITEM_STACK, blockState.getBlock().asItem().getDefaultInstance())
                                    .withData(IActionDataType.ITEM, blockState.getBlock().asItem())
                                    .withData(IActionDataType.BLOCK_STATE, blockState)
                                    .withData(IActionDataType.BLOCK_POSITION, blockPos)
                                    .withData(IActionDataType.WORLD, player.level())
                                    .build());

                    if (result.isRestricted(RestrictionType.BREAK_BLOCK)) {
                        if (player instanceof ServerPlayer serverPlayer) {
                            serverPlayer.sendSystemMessage(ItemRestrictions.API.translatable(RestrictionType.BREAK_BLOCK.getTranslationKey()).withStyle(ChatFormatting.RED), true);
                        }
                        mutableFloat.setValue(0.0F);
                        return EventResult.INTERRUPT_FALSE;
                    }
                }


                ItemStack usedItemStack = player.getMainHandItem();
                RestrictionResult result = itemRestrictionsPlayer.itemrestrictions$isRestricted(
                        new ActionDataBuilder(arcPlayer, null)
                                .withData(IActionDataType.ITEM_STACK, usedItemStack)
                                .withData(IActionDataType.ITEM, usedItemStack.getItem())
                                .withData(IActionDataType.BLOCK_STATE, blockState)
                                .withData(IActionDataType.BLOCK_POSITION, blockPos)
                                .withData(IActionDataType.WORLD, player.level())
                                .build());

                if (result.isRestricted(RestrictionType.ITEM_BREAK_BLOCK)) {
                    if (player instanceof ServerPlayer serverPlayer) {
                        serverPlayer.sendSystemMessage(ItemRestrictions.API.translatable(RestrictionType.ITEM_BREAK_BLOCK.getTranslationKey()).withStyle(ChatFormatting.RED), true);
                    }
                    mutableFloat.setValue(0.0F);
                    return EventResult.INTERRUPT_FALSE;
                }
            }
            return EventResult.PASS;
        });

        BlockEvent.PLACE_BLOCK.register((level, blockPos, blockState, entity) -> {
            if (entity instanceof ItemRestrictionsPlayer itemRestrictionsPlayer && entity instanceof ArcPlayer arcPlayer) {
                if (blockState != null) {
                    RestrictionResult result = itemRestrictionsPlayer.itemrestrictions$isRestricted(
                            new ActionDataBuilder(arcPlayer, null)
                                    .withData(IActionDataType.ITEM_STACK, blockState.getBlock().asItem().getDefaultInstance())
                                    .withData(IActionDataType.ITEM, blockState.getBlock().asItem())
                                    .withData(IActionDataType.BLOCK_STATE, blockState)
                                    .withData(IActionDataType.BLOCK_POSITION, blockPos)
                                    .withData(IActionDataType.WORLD, level)
                                    .build());

                    if (result.isRestricted(RestrictionType.PLACE_BLOCK)) {
                        if (entity instanceof ServerPlayer serverPlayer) {
                            serverPlayer.sendSystemMessage(ItemRestrictions.API.translatable(RestrictionType.PLACE_BLOCK.getTranslationKey()).withStyle(ChatFormatting.RED), true);
                        }
                        return EventResult.INTERRUPT_FALSE;
                    }
                }
            }
            return EventResult.PASS;
        }, EventPriority.HIGHEST);

        EntityEvent.PLAYER_HURT_ENTITY.register((serverPlayer, livingEntity, damageSource, mutableFloat) -> {
            if (serverPlayer instanceof ItemRestrictionsPlayer itemRestrictionsPlayer && serverPlayer instanceof ArcServerPlayer arcServerPlayer) {
                ItemStack usedItemStack = serverPlayer.getMainHandItem();
                RestrictionResult result = itemRestrictionsPlayer.itemrestrictions$isRestricted(
                        new ActionDataBuilder(arcServerPlayer, null)
                                .withData(IActionDataType.ITEM_STACK, usedItemStack)
                                .withData(IActionDataType.ITEM, usedItemStack.getItem())
                                .withData(IActionDataType.ENTITY, livingEntity)
                                .withData(IActionDataType.DAMAGE_SOURCE, damageSource)
                                .withData(IActionDataType.WORLD, serverPlayer.level())
                                .withData(IActionDataType.BLOCK_POSITION, serverPlayer.blockPosition())
                                .build());

                if (result.isRestricted(RestrictionType.HURT_ENTITY)) {
                    serverPlayer.sendSystemMessage(ItemRestrictions.API.translatable(RestrictionType.HURT_ENTITY.getTranslationKey()).withStyle(ChatFormatting.RED), true);
                    return EventResult.INTERRUPT_FALSE;
                }
            }
            return EventResult.PASS;
        }, EventPriority.HIGHEST);

        ItemEvent.USE_ITEM.register((level, player, interactionHand, itemStack) -> {
            if (player instanceof ItemRestrictionsPlayer itemRestrictionsPlayer && player instanceof ArcPlayer arcPlayer) {
                RestrictionResult result = itemRestrictionsPlayer.itemrestrictions$isRestricted(
                        new ActionDataBuilder(arcPlayer, null)
                                .withData(IActionDataType.ITEM_STACK, itemStack)
                                .withData(IActionDataType.ITEM, itemStack.getItem())
                                .withData(IActionDataType.WORLD, level)
                                .withData(IActionDataType.BLOCK_POSITION, player.blockPosition())
                                .withData(IActionDataType.HAND, interactionHand)
                                .build());

                if (result.isRestricted(RestrictionType.USE_ITEM)) {
                    if (player instanceof ServerPlayer serverPlayer) {
                        serverPlayer.sendSystemMessage(ItemRestrictions.API.translatable(RestrictionType.USE_ITEM.getTranslationKey()).withStyle(ChatFormatting.RED), true);
                    }
                    return EventResult.INTERRUPT_FALSE;
                }
            }
            return EventResult.PASS;
        }, EventPriority.HIGHEST);

        EntityEvent.INTERACT_WITH_ENTITY.register((player, entity, interactionHand) -> {
            if (player instanceof ItemRestrictionsPlayer itemRestrictionsPlayer && player instanceof ArcPlayer arcPlayer) {
                ItemStack usedItemStack = player.getItemInHand(interactionHand);
                RestrictionResult result = itemRestrictionsPlayer.itemrestrictions$isRestricted(
                        new ActionDataBuilder(arcPlayer, null)
                                .withData(IActionDataType.ITEM_STACK, usedItemStack)
                                .withData(IActionDataType.ITEM, usedItemStack.getItem())
                                .withData(IActionDataType.ENTITY, entity)
                                .withData(IActionDataType.WORLD, player.level())
                                .withData(IActionDataType.BLOCK_POSITION, player.blockPosition())
                                .withData(IActionDataType.HAND, interactionHand)
                                .build());

                if (result.isRestricted(RestrictionType.INTERACT_ENTITY)) {
                    if (player instanceof ServerPlayer serverPlayer) {
                        serverPlayer.sendSystemMessage(ItemRestrictions.API.translatable(RestrictionType.INTERACT_ENTITY.getTranslationKey()).withStyle(ChatFormatting.RED), true);
                    }
                    return EventResult.INTERRUPT_FALSE;
                }
            }
            return EventResult.PASS;
        }, EventPriority.HIGHEST);

        BlockEvent.RIGHT_CLICK_BLOCK.register((itemStack, level, player, interactionHand, blockState, blockPos) -> {
            if (player instanceof ItemRestrictionsPlayer itemRestrictionsPlayer && player instanceof ArcPlayer arcPlayer) {
                RestrictionResult result = itemRestrictionsPlayer.itemrestrictions$isRestricted(
                        new ActionDataBuilder(arcPlayer, null)
                                .withData(IActionDataType.ITEM_STACK, itemStack)
                                .withData(IActionDataType.ITEM, itemStack.getItem())
                                .withData(IActionDataType.BLOCK_STATE, blockState)
                                .withData(IActionDataType.BLOCK_POSITION, blockPos)
                                .withData(IActionDataType.WORLD, level)
                                .withData(IActionDataType.HAND, interactionHand)
                                .build());

                if (result.isRestricted(RestrictionType.INTERACT_BLOCK)) {
                    if (player instanceof ServerPlayer serverPlayer) {
                        serverPlayer.sendSystemMessage(ItemRestrictions.API.translatable(RestrictionType.INTERACT_BLOCK.getTranslationKey()).withStyle(ChatFormatting.RED), true);
                    }
                    return EventResult.INTERRUPT_FALSE;
                }
            }
            return EventResult.PASS;
        }, EventPriority.HIGHEST);

        Knot.Events.Player.PLAYER_JOIN.register(player ->
                Knot.NETWORKING.sendToPlayer(player, new ClientboundUpdateItemRestrictionsPacket(ItemRestrictionManager.getInstance().getItemRestrictions())));

        Knot.Events.Server.RELOAD_RESOURCES.register(playerList -> {
            for (ServerPlayer player : playerList.getPlayers()) {
                Knot.NETWORKING.sendToPlayer(player, new ClientboundUpdateItemRestrictionsPacket(ItemRestrictionManager.getInstance().getItemRestrictions()));
            }
        });

        Knot.Events.Menu.CRAFTING_RESULT.register((menu, level, player, container, resultSlots, recipeHint) -> {
            if (player instanceof ServerPlayer serverPlayer && serverPlayer instanceof ItemRestrictionsPlayer itemRestrictionsPlayer && serverPlayer instanceof ArcPlayer arcPlayer) {
                ItemStack itemStack = resultSlots.getItem(0);
                RestrictionResult restrictionResult = itemRestrictionsPlayer.itemrestrictions$isRestricted(new ActionDataBuilder(arcPlayer, null)
                        .withData(IActionDataType.ITEM_STACK, itemStack)
                        .withData(IActionDataType.ITEM, itemStack.getItem())
                        .withData(IActionDataType.WORLD, level)
                        .build());
                if (restrictionResult.isRestricted(RestrictionType.CRAFT)) {
                    resultSlots.setItem(0, ItemStack.EMPTY);
                    Knot.NETWORKING.sendToPlayer(serverPlayer, new ClientboundRestrictionPacket(RestrictionType.CRAFT));
                } else {
                    Knot.NETWORKING.sendToPlayer(serverPlayer, new ClientboundRestrictionPacket(RestrictionType.NONE));
                }
            }
        });

        Knot.Events.Menu.ANVIL_RESULT.register((menu, player, inputSlots, resultSlots) -> {
            if (player instanceof ServerPlayer serverPlayer && serverPlayer instanceof ItemRestrictionsPlayer itemRestrictionsPlayer && serverPlayer instanceof ArcPlayer arcPlayer) {
                ItemStack inputStack = inputSlots.getItem(0);
                if (!inputStack.isEmpty() && !inputSlots.getItem(1).isEmpty() && !inputSlots.getItem(1).is(Items.ENCHANTED_BOOK)) {
                    RestrictionResult restrictionResult = itemRestrictionsPlayer.itemrestrictions$isRestricted(new ActionDataBuilder(arcPlayer, null)
                            .withData(IActionDataType.ITEM_STACK, inputStack)
                            .withData(IActionDataType.ITEM, inputStack.getItem())
                            .withData(IActionDataType.WORLD, serverPlayer.level())
                            .build());
                    if (restrictionResult.isRestricted(RestrictionType.REPAIR)) {
                        resultSlots.setItem(0, ItemStack.EMPTY);
                        Knot.NETWORKING.sendToPlayer(serverPlayer, new ClientboundRestrictionPacket(RestrictionType.REPAIR));
                        return EventResult.INTERRUPT_FALSE;
                    }
                }
            }
            return EventResult.PASS;
        });

        Knot.Events.Menu.SMITHING_RESULT.register((menu, player, inputSlots, resultSlots) -> {
            if (player instanceof ServerPlayer serverPlayer && serverPlayer instanceof ItemRestrictionsPlayer itemRestrictionsPlayer && serverPlayer instanceof ArcPlayer arcPlayer) {
                if (!inputSlots.getItem(0).isEmpty() && !inputSlots.getItem(1).isEmpty()) {
                    ItemStack stack = resultSlots.getItem(0);
                    RestrictionResult restrictionResult = itemRestrictionsPlayer.itemrestrictions$isRestricted(new ActionDataBuilder(arcPlayer, null)
                            .withData(IActionDataType.ITEM_STACK, stack)
                            .withData(IActionDataType.ITEM, stack.getItem())
                            .withData(IActionDataType.WORLD, serverPlayer.level())
                            .build());
                    if (restrictionResult.isRestricted(RestrictionType.CRAFT)) {
                        resultSlots.setItem(0, ItemStack.EMPTY);
                        Knot.NETWORKING.sendToPlayer(serverPlayer, new ClientboundRestrictionPacket(RestrictionType.CRAFT));
                        return EventResult.INTERRUPT_FALSE;
                    }
                }
            }
            return EventResult.PASS;
        });

        Knot.Events.Menu.ITEM_COMBINER_SLOTS_CHANGED.register((menu, player, changedContainer) -> {
            if (menu instanceof AnvilMenu || menu instanceof SmithingMenu) {
                if (player instanceof ServerPlayer serverPlayer) {
                    if (!(!menu.getSlot(0).getItem().isEmpty() && !menu.getSlot(1).getItem().isEmpty())) {
                        Knot.NETWORKING.sendToPlayer(serverPlayer, new ClientboundRestrictionPacket(RestrictionType.NONE));
                    }
                }
            }
        });

        Knot.Events.Menu.GRINDSTONE_SLOTS_CHANGED.register((menu, repairSlots, player) -> {
            if (player instanceof ServerPlayer serverPlayer) {
                if (repairSlots.getItem(0).isEmpty() || repairSlots.getItem(1).isEmpty()) {
                    Knot.NETWORKING.sendToPlayer(serverPlayer, new ClientboundRestrictionPacket(RestrictionType.NONE));
                }
            }
        });

        Knot.Events.Menu.GRINDSTONE_RESULT.register((menu, repairSlots, resultSlots, player) -> {
            if (player instanceof ServerPlayer serverPlayer && !repairSlots.getItem(0).isEmpty() && !repairSlots.getItem(1).isEmpty()) {
                ItemStack resultSlotItem = resultSlots.getItem(0);
                if (!resultSlotItem.isEmpty() && serverPlayer instanceof ItemRestrictionsPlayer itemRestrictionsPlayer && serverPlayer instanceof ArcPlayer arcPlayer) {
                    RestrictionResult result = itemRestrictionsPlayer.itemrestrictions$isRestricted(
                            new ActionDataBuilder(arcPlayer, null)
                                    .withData(IActionDataType.ITEM_STACK, resultSlotItem)
                                    .withData(IActionDataType.ITEM, resultSlotItem.getItem())
                                    .withData(IActionDataType.WORLD, serverPlayer.level())
                                    .build());
                    if (result.isRestricted(RestrictionType.REPAIR)) {
                        menu.getSlot(2).set(ItemStack.EMPTY);
                        Knot.NETWORKING.sendToPlayer(serverPlayer, new ClientboundRestrictionPacket(RestrictionType.REPAIR));
                    }
                }
            }
        });

        Knot.Events.Menu.ENCHANTMENT_CLICK.register((menu, player, buttonId) -> {
            if (player instanceof ServerPlayer serverPlayer && serverPlayer instanceof ItemRestrictionsPlayer itemRestrictionsPlayer && serverPlayer instanceof ArcPlayer arcPlayer) {
                ItemStack stack = menu.getSlot(0).getItem();
                RestrictionResult craftingResult = itemRestrictionsPlayer.itemrestrictions$isRestricted(new ActionDataBuilder(arcPlayer, null)
                        .withData(IActionDataType.ITEM_STACK, stack)
                        .withData(IActionDataType.ITEM, stack.getItem())
                        .withData(IActionDataType.WORLD, serverPlayer.level())
                        .build());
                if (craftingResult.isRestricted(RestrictionType.ENCHANT)) {
                    Knot.NETWORKING.sendToPlayer(serverPlayer, new ClientboundRestrictionPacket(RestrictionType.ENCHANT));
                    return EventResult.INTERRUPT_FALSE;
                }
            }
            return EventResult.PASS;
        });

        Knot.Events.Menu.ENCHANTMENT_SLOTS_CHANGED.register((menu, changedContainer, player) -> {
            if (player instanceof ServerPlayer serverPlayer) {
                Knot.NETWORKING.sendToPlayer(serverPlayer, new ClientboundRestrictionPacket(RestrictionType.NONE));
            }
        });
    }
}
