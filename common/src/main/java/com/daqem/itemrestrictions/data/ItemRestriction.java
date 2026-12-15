package com.daqem.itemrestrictions.data;

import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import com.daqem.arc.api.action.data.IActionDataType;
import com.daqem.arc.api.condition.ICondition;
import com.daqem.arc.api.condition.IConditionSerializer;
import com.daqem.arc.data.ActionData;
import com.daqem.arc.data.serializer.ArcSerializer;
import com.daqem.arc.registry.ArcRegistry;
import com.daqem.itemrestrictions.ItemRestrictions;
import com.google.gson.*;

import com.mojang.brigadier.RedirectModifier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

public class ItemRestriction {

    private final ResourceLocation location;
    @Nullable
    private final ItemStack icon;
    private final List<RestrictionType> restrictionTypes;
    private final List<ICondition> conditions;
    private final boolean clientSide;

    public ItemRestriction(ResourceLocation location, @Nullable ItemStack icon, List<RestrictionType> restrictionTypes, List<ICondition> conditions, boolean clientSide) {
        this.location = location;
        this.icon = icon;
        this.restrictionTypes = restrictionTypes;
        this.conditions = conditions;
        this.clientSide = clientSide;
    }

    public RestrictionResult isRestricted(ActionData actionData) {
        ItemStack itemStack = actionData.getData(IActionDataType.ITEM_STACK);

        if (itemStack == null) {
            return new RestrictionResult();
        }

        boolean allConditionsMet = this.conditions.stream()
                .allMatch(condition ->
                        (condition.isMet(actionData) && !condition.isInverted()) ||
                                (!condition.isMet(actionData) && condition.isInverted())
                );

        if (allConditionsMet) {
            return new RestrictionResult(this.restrictionTypes);
        } else {
            return new RestrictionResult();
        }
    }

    public static class Serializer implements JsonDeserializer<ItemRestriction>, ArcSerializer {

        public static final StreamCodec<RegistryFriendlyByteBuf, ItemRestriction> STREAM_CODEC = StreamCodec.of(
                Serializer::toNetwork,
                Serializer::fromNetwork
        );

        @Override
        public ItemRestriction deserialize(JsonElement json, Type typeOfT, JsonDeserializationContext context) throws JsonParseException {
            JsonObject jsonObject = json.getAsJsonObject();
            ResourceLocation location = getIdentifier(jsonObject, "location");
            JsonArray restrictionTypesArray = GsonHelper.getAsJsonArray(jsonObject, "types");
            JsonArray conditionsArray = GsonHelper.getAsJsonArray(jsonObject, "conditions");
            boolean clientSide = GsonHelper.getAsBoolean(jsonObject, "client_side", true);

            List<RestrictionType> restrictionTypes = new ArrayList<>();
            List<ICondition> conditions = new ArrayList<>();
            ItemStack icon = getOptionalItemStack(jsonObject, "icon");

            restrictionTypesArray.forEach(jsonElement -> {
                String restrictionTypeString = jsonElement.getAsString();
                try {
                    RestrictionType restrictionType = RestrictionType.valueOf(restrictionTypeString.toUpperCase(Locale.ROOT));
                    restrictionTypes.add(restrictionType);
                } catch (IllegalArgumentException e) {
                    ItemRestrictions.API.LOGGER.error("Could not deserialize restriction type {} because: {}", restrictionTypeString, e.getMessage());
                }
            });

            conditionsArray.forEach(jsonElement -> {
                ResourceLocation conditionTypeLocation = ResourceLocation.parse(GsonHelper.getAsString(jsonElement.getAsJsonObject(), "type"));
                // Leaving the condition out would make the restriction apply to more than it should
                conditions.add(ArcRegistry.CONDITION.getOptional(conditionTypeLocation)
                        .orElseThrow(() -> new JsonParseException("Unknown condition type '" + conditionTypeLocation + "'"))
                        .getSerializer().fromJson(ResourceLocation.parse(""), jsonElement.getAsJsonObject()));
            });

            return new ItemRestriction(location, icon, restrictionTypes, conditions, clientSide);
        }

        public static void toNetwork(RegistryFriendlyByteBuf buf, ItemRestriction itemRestriction) {
            buf.writeResourceLocation(itemRestriction.location);
            buf.writeBoolean(itemRestriction.icon != null);
            if (itemRestriction.icon != null) {
                ItemStack.STREAM_CODEC.encode(buf, itemRestriction.icon);
            }
            buf.writeVarInt(itemRestriction.restrictionTypes.size());
            for (RestrictionType restrictionType : itemRestriction.restrictionTypes) {
                buf.writeUtf(restrictionType.name());
            }
            buf.writeVarInt(itemRestriction.conditions.size());
            for (ICondition condition : itemRestriction.conditions) {
                IConditionSerializer.toNetwork(condition, buf, itemRestriction.getIdentifier());
            }
            buf.writeBoolean(itemRestriction.clientSide);
        }

        public static ItemRestriction fromNetwork(RegistryFriendlyByteBuf buf) {
            ResourceLocation location = buf.readResourceLocation();
            boolean hasIcon = buf.readBoolean();
            ItemStack icon = null;
            if (hasIcon) {
                icon = ItemStack.STREAM_CODEC.decode(buf);
            }
            int restrictionTypeCount = buf.readVarInt();
            List<RestrictionType> restrictionTypes = new ArrayList<>(restrictionTypeCount);
            for (int i = 0; i < restrictionTypeCount; i++) {
                String restrictionTypeString = buf.readUtf();
                try {
                    RestrictionType restrictionType = RestrictionType.valueOf(restrictionTypeString.toUpperCase(Locale.ROOT));
                    restrictionTypes.add(restrictionType);
                } catch (IllegalArgumentException e) {
                    ItemRestrictions.API.LOGGER.error("Could not deserialize restriction type {} because: {}", restrictionTypeString, e.getMessage());
                }
            }
            int conditionCount = buf.readVarInt();
            List<ICondition> conditions = new ArrayList<>(conditionCount);
            for (int i = 0; i < conditionCount; i++) {
                conditions.add(IConditionSerializer.fromNetwork(buf));
            }
            boolean clientSide = buf.readBoolean();
            return new ItemRestriction(location, icon, restrictionTypes, conditions, clientSide);
        }
    }

    @SuppressWarnings("unused")
    public ResourceLocation getIdentifier() {
        return location;
    }

    @SuppressWarnings("unused")
    public ItemStack getIcon() {
        return icon != null ? icon : ItemStack.EMPTY;
    }

    @SuppressWarnings("unused")
    public List<ICondition> getConditions() {
        return conditions;
    }

    @SuppressWarnings("unused")
    public List<RestrictionType> getRestrictionTypes() {
        return restrictionTypes;
    }

    public boolean isClientSide() {
        return clientSide;
    }
}
