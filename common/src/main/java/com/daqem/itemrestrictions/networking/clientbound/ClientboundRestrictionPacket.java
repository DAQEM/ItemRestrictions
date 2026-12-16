package com.daqem.itemrestrictions.networking.clientbound;

import com.daqem.itemrestrictions.ItemRestrictions;
import com.daqem.itemrestrictions.data.RestrictionType;
import com.daqem.knot.api.codec.KnotStreamCodecs;
import com.daqem.knot.api.codec.StreamCodec;
import com.daqem.knot.networking.CustomPacketPayload;
import net.minecraft.network.FriendlyByteBuf;
import org.jetbrains.annotations.NotNull;

public record ClientboundRestrictionPacket(RestrictionType restrictionType) implements CustomPacketPayload {

    public static final Type<@NotNull ClientboundRestrictionPacket> TYPE = new Type<>(ItemRestrictions.API.getId("clientbound_restriction_packet"));

    public static final StreamCodec<FriendlyByteBuf, ClientboundRestrictionPacket> STREAM_CODEC = StreamCodec.composite(
            KnotStreamCodecs.enumCodec(RestrictionType.class),
            ClientboundRestrictionPacket::restrictionType,
            ClientboundRestrictionPacket::new
    );

    @Override
    public @NotNull Type<? extends @NotNull CustomPacketPayload> type() {
        return TYPE;
    }

    public RestrictionType getRestrictionType() {
        return restrictionType;
    }
}
