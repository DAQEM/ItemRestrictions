package com.daqem.itemrestrictions.test.forge;

import com.daqem.itemrestrictions.test.TestMod;
import net.minecraftforge.fml.common.Mod;

@Mod(TestMod.MOD_ID)
public class TestModForge {
    public TestModForge() {
        TestMod.init();
    }
}
