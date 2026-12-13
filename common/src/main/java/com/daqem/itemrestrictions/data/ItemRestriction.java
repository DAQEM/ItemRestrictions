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
import net.minecraft.resources.Identifier;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import org.jetbrains.annotations.Nullable;

public class ItemRestriction {

    private final Identifier location;
    @Nullable
    private final ItemStackTemplate iconTemplate;
    private ItemStack cachedIcon;
    private final List<RestrictionType> restrictionTypes;
    private final List<ICondition> conditions;
    private final boolean clientSide;

    public ItemRestriction(Identifier location, @Nullable ItemStackTemplate iconTemplate, List<RestrictionType> restrictionTypes, List<ICondition> conditions, boolean clientSide) {
        this.location = location;
        this.iconTemplate = iconTemplate;
        this.cachedIcon = null;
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
            Identifier location = getIdentifier(jsonObject, "location");
            JsonArray restrictionTypesArray = GsonHelper.getAsJsonArray(jsonObject, "types");
            JsonArray conditionsArray = GsonHelper.getAsJsonArray(jsonObject, "conditions");
            boolean clientSide = GsonHelper.getAsBoolean(jsonObject, "client_side", true);

            List<RestrictionType> restrictionTypes = new ArrayList<>();
            List<ICondition> conditions = new ArrayList<>();
            ItemStackTemplate iconStackTemplate = getOptionalItemStackTemplate(jsonObject, "icon");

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
                Identifier conditionTypeLocation = Identifier.parse(GsonHelper.getAsString(jsonElement.getAsJsonObject(), "type"));
                ArcRegistry.CONDITION.getOptional(conditionTypeLocation).ifPresent(conditionType -> {
                    conditions.add(conditionType.getSerializer().fromJson(Identifier.parse(""), jsonElement.getAsJsonObject()));
                });
            });

            return new ItemRestriction(location, iconStackTemplate, restrictionTypes, conditions, clientSide);
        }

        public static void toNetwork(RegistryFriendlyByteBuf buf, ItemRestriction itemRestriction) {
            buf.writeIdentifier(itemRestriction.location);
            buf.writeBoolean(itemRestriction.iconTemplate != null);
            if (itemRestriction.iconTemplate != null) {
                ItemStackTemplate.STREAM_CODEC.encode(buf, itemRestriction.iconTemplate);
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
            Identifier location = buf.readIdentifier();
            boolean hasIcon = buf.readBoolean();
            ItemStackTemplate icon = null;
            if (hasIcon) {
                icon = ItemStackTemplate.STREAM_CODEC.decode(buf);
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
    public Identifier getIdentifier() {
        return location;
    }

    @SuppressWarnings("unused")
    public ItemStack getIcon() {
        if (iconTemplate == null) {
            return ItemStack.EMPTY;
        }
        if (cachedIcon != null) {
            return cachedIcon;
        }
        this.cachedIcon = iconTemplate.create();
        return cachedIcon;
    }

    @SuppressWarnings("unused")
    public @Nullable ItemStackTemplate getIconTemplate() {
        return iconTemplate;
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
