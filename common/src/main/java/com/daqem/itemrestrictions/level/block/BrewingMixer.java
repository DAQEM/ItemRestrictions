package com.daqem.itemrestrictions.level.block;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.alchemy.PotionBrewing;

import java.util.function.BinaryOperator;

/**
 * Finds what a brewing stand makes of an ingredient and a potion. Forge keeps the brewing recipes of other mods in a
 * registry of its own, which {@link PotionBrewing} does not know about, so it replaces the mixer.
 */
public final class BrewingMixer {

    private static BinaryOperator<ItemStack> mixer = PotionBrewing::mix;

    private BrewingMixer() {
    }

    public static void set(BinaryOperator<ItemStack> mixer) {
        BrewingMixer.mixer = mixer;
    }

    /**
     * @return the brewed potion, or the given potion when the ingredient does nothing to it
     */
    public static ItemStack mix(ItemStack ingredient, ItemStack potion) {
        return mixer.apply(ingredient, potion);
    }
}
