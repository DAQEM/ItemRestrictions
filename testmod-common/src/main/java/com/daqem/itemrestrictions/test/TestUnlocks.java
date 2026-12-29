package com.daqem.itemrestrictions.test;

import com.daqem.itemrestrictions.data.RestrictionUnlocks;
import com.daqem.itemrestrictions.data.UnlockReference;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;

import java.util.Optional;

/** The integration shape Questlines uses: visibility plus references, registered on both sides. */
final class TestUnlocks {
    static final Identifier KIND = TestMod.getId("level");
    static final int SECRET_LEVEL = 99;
    static final String REVEAL_TAG = "ir_reveal";

    static Identifier id(int level) {
        return TestMod.getId("level_" + level);
    }

    static void init() {
        RestrictionUnlocks.register(UnlockLevelCondition.TYPE.getIdentifier(),
                (player, condition) -> ((UnlockLevelCondition) condition).level() != SECRET_LEVEL
                        // The server decides. A client only ever holds what it was sent.
                        || !(player instanceof ServerPlayer server) || server.entityTags().contains(REVEAL_TAG),
                (player, condition) -> condition.isInverted()
                        ? Optional.of(new UnlockReference(KIND, id(((UnlockLevelCondition) condition).level()),
                                Component.literal("Reach level " + ((UnlockLevelCondition) condition).level())))
                        : Optional.empty());
    }
}
