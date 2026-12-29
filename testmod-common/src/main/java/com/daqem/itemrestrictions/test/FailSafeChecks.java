package com.daqem.itemrestrictions.test;

import com.daqem.arc.api.condition.AbstractCondition;
import com.daqem.arc.api.condition.IConditionType;
import com.daqem.arc.data.ActionData;
import com.daqem.itemrestrictions.data.ItemRestriction;
import com.daqem.itemrestrictions.data.RestrictionType;
import io.netty.buffer.Unpooled;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;

import java.util.List;

/** A condition that throws while checked, and a rule the client cannot decode, must never restrict anyone. */
final class FailSafeChecks {
    private FailSafeChecks() {}

    static void run(ServerPlayer player, ActionData data) {
        int[] calls = {0};
        var throwing = new AbstractCondition(false) {
            @Override public IConditionType<?> getType() { return UnlockLevelCondition.TYPE; }
            @Override public boolean isMet(ActionData actionData) {
                calls[0]++;
                throw new IllegalStateException("broken on purpose");
            }
        };
        var broken = new ItemRestriction(Identifier.parse("test:throws"), null, List.of(RestrictionType.CRAFT),
                List.of(throwing), true);
        TestChecks.check(!broken.isRestricted(data).isRestricted() && broken.hasFailed(), "a throwing condition restricted the item");
        TestChecks.check(!broken.isRestricted(data).isRestricted() && calls[0] == 1, "a failed rule was evaluated again");

        var buf = new RegistryFriendlyByteBuf(Unpooled.buffer(), player.registryAccess());
        try {
            buf.writeVarInt(3);
            for (String id : List.of("test:first", "test:bad", "test:last")) {
                var entry = new RegistryFriendlyByteBuf(Unpooled.buffer(), player.registryAccess());
                if (id.equals("test:bad")) {
                    // Truncated, as a client sees a rule it cannot decode.
                    entry.writeIdentifier(Identifier.parse(id));
                    entry.writeBoolean(false);
                    entry.writeVarInt(1);
                    entry.writeVarInt(50);
                } else {
                    ItemRestriction.Serializer.toNetwork(entry, new ItemRestriction(Identifier.parse(id), null,
                            List.of(RestrictionType.CRAFT), List.of(), true));
                }
                buf.writeVarInt(entry.readableBytes());
                buf.writeBytes(entry);
                entry.release();
            }
            var rules = ItemRestriction.Serializer.listFromNetwork(buf);
            TestChecks.check(TestChecks.ids(rules).equals(List.of(Identifier.parse("test:first"), Identifier.parse("test:last")))
                    && !buf.isReadable(), "undecodable rule handling: " + TestChecks.ids(rules));
        } finally {
            buf.release();
        }
    }
}
