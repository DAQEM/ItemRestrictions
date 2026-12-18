package com.daqem.itemrestrictions.forge;

import com.daqem.itemrestrictions.ItemRestrictions;
import com.daqem.itemrestrictions.level.block.BrewingMixer;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.common.brewing.BrewingRecipeRegistry;
import net.minecraftforge.fml.common.Mod;

@Mod(ItemRestrictions.MOD_ID)
public class ItemRestrictionsForge {
    public ItemRestrictionsForge() {
        ItemRestrictions.init();
        BrewingMixer.set(ItemRestrictionsForge::mix);
    }

    private static ItemStack mix(ItemStack ingredient, ItemStack potion) {
        ItemStack output = BrewingRecipeRegistry.getOutput(potion, ingredient);
        return output.isEmpty() ? potion : output;
    }
}
