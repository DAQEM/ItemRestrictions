package com.daqem.itemrestrictions.test;

import com.daqem.itemrestrictions.client.RestrictionTooltips;
import net.minecraft.client.Minecraft;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;

final class TestModClient {
    static void init() {
        // Reports back to the server so the scenario can assert the full hover, key and open path.
        RestrictionTooltips.registerOpener(TestUnlocks.KIND, reference -> {
            var minecraft = Minecraft.getInstance();
            var player = minecraft.player;
            String report;
            try {
                boolean secret = TestChecks.client(player);
                var lines = Items.FLINT.getDefaultInstance()
                        .getTooltipLines(Item.TooltipContext.of(player.level()), player, TooltipFlag.NORMAL)
                        .stream().map(line -> line.getString()).toList();
                TestChecks.check(lines.stream().anyMatch(line -> line.contains("Reach level 5")), "tooltip lines: " + lines);
                report = "ok secret=" + secret;
            } catch (AssertionError | RuntimeException error) {
                report = "fail " + error.getMessage();
            }
            player.connection.sendCommand("irtest_opened " + reference.id() + " " + report);
        });
    }
}
