package com.daqem.itemrestrictions.forge;

import com.daqem.itemrestrictions.ItemRestrictions;
import net.minecraftforge.fml.common.Mod;

@Mod(ItemRestrictions.MOD_ID)
public class ItemRestrictionsForge {
    public ItemRestrictionsForge() {
        ItemRestrictions.init();
    }
}
