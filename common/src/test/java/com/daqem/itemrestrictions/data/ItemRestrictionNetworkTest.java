package com.daqem.itemrestrictions.data;

import io.netty.buffer.Unpooled;
import net.minecraft.SharedConstants;
import net.minecraft.core.RegistryAccess;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.resources.Identifier;
import net.minecraft.server.Bootstrap;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** The failure paths log through the mod logger, which needs a platform; the in-game suite covers them. */
class ItemRestrictionNetworkTest {

    @BeforeAll
    static void bootstrap() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    private static ItemRestriction rule(String id) {
        return new ItemRestriction(Identifier.parse(id), null, List.of(RestrictionType.CRAFT, RestrictionType.PLACE_BLOCK), List.of(), false);
    }

    @Test
    void lengthPrefixedListRoundTrips() {
        var buf = new RegistryFriendlyByteBuf(Unpooled.buffer(), RegistryAccess.EMPTY);
        try {
            ItemRestriction.Serializer.listToNetwork(buf, List.of(rule("test:a"), rule("test:b")));
            var rules = ItemRestriction.Serializer.listFromNetwork(buf);
            assertEquals(List.of("test:a", "test:b"), rules.stream().map(r -> r.getIdentifier().toString()).toList());
            assertEquals(List.of(RestrictionType.CRAFT, RestrictionType.PLACE_BLOCK), rules.getLast().getRestrictionTypes());
            assertFalse(rules.getLast().isClientSide());
            assertFalse(buf.isReadable());
        } finally {
            buf.release();
        }
    }

    @Test
    void emptyList() {
        var buf = new RegistryFriendlyByteBuf(Unpooled.buffer(), RegistryAccess.EMPTY);
        try {
            ItemRestriction.Serializer.listToNetwork(buf, List.of());
            assertTrue(ItemRestriction.Serializer.listFromNetwork(buf).isEmpty());
            assertFalse(buf.isReadable());
        } finally {
            buf.release();
        }
    }
}
