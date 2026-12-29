package com.daqem.itemrestrictions.data;

import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import com.daqem.arc.api.action.data.IActionDataType;
import com.daqem.arc.api.condition.ICondition;
import com.daqem.arc.api.condition.IConditionSerializer;
import com.daqem.arc.data.ActionData;
import com.daqem.arc.data.condition.item.ItemCondition;
import com.daqem.arc.data.condition.item.ItemsCondition;
import com.daqem.arc.data.serializer.ArcSerializer;
import com.daqem.arc.registry.ArcRegistry;
import com.daqem.itemrestrictions.ItemRestrictions;
import com.google.gson.*;

import io.netty.buffer.Unpooled;

import net.minecraft.core.RegistryAccess;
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
    private volatile boolean failed;

    public ItemRestriction(Identifier location, @Nullable ItemStackTemplate iconTemplate, List<RestrictionType> restrictionTypes, List<ICondition> conditions, boolean clientSide) {
        this.location = location;
        this.iconTemplate = iconTemplate;
        this.cachedIcon = null;
        this.restrictionTypes = List.copyOf(restrictionTypes);
        this.conditions = List.copyOf(conditions);
        this.clientSide = clientSide;
    }

    public RestrictionResult isRestricted(ActionData actionData) {
        return matches(actionData) ? new RestrictionResult(restrictionTypes) : new RestrictionResult();
    }

    boolean matches(ActionData actionData) {
        if (failed || actionData.getData(IActionDataType.ITEM_STACK) == null) return false;
        ICondition current = null;
        try {
            for (ICondition condition : conditions) {
                current = condition;
                if (condition.isMet(actionData) == condition.isInverted()) return false;
            }
            return true;
        } catch (RuntimeException exception) {
            // Never let a broken condition restrict the item for everyone, or break the action it guards.
            failed = true;
            ItemRestrictions.API.LOGGER.warn("Disabled item restriction {} until the next reload: condition {} failed",
                    location, current.getType().getIdentifier(), exception);
            return false;
        }
    }

    /** True after a condition threw while being checked. The rule stays inactive until it is reloaded. */
    public boolean hasFailed() {
        return failed;
    }

    public static class Serializer implements JsonDeserializer<ItemRestriction>, ArcSerializer {

        public static final StreamCodec<RegistryFriendlyByteBuf, ItemRestriction> STREAM_CODEC = StreamCodec.of(
                Serializer::toNetwork,
                Serializer::fromNetwork
        );

        /**
         * Length-prefixes every rule, so a client that cannot decode one (for example because a condition type
         * is only registered on the server) drops that rule with a warning instead of disconnecting.
         */
        public static final StreamCodec<RegistryFriendlyByteBuf, List<ItemRestriction>> LIST_STREAM_CODEC = StreamCodec.of(
                Serializer::listToNetwork,
                Serializer::listFromNetwork
        );

        public static void listToNetwork(RegistryFriendlyByteBuf buf, List<ItemRestriction> restrictions) {
            buf.writeVarInt(restrictions.size());
            for (ItemRestriction restriction : restrictions) {
                var entry = new RegistryFriendlyByteBuf(Unpooled.buffer(), buf.registries(), buf.ids());
                try {
                    toNetwork(entry, restriction);
                    buf.writeVarInt(entry.readableBytes());
                    buf.writeBytes(entry);
                } finally {
                    entry.release();
                }
            }
        }

        public static List<ItemRestriction> listFromNetwork(RegistryFriendlyByteBuf buf) {
            int count = buf.readVarInt();
            List<ItemRestriction> restrictions = new ArrayList<>(count);
            for (int i = 0; i < count; i++) {
                int length = buf.readVarInt();
                var entry = new RegistryFriendlyByteBuf(buf.readSlice(length), buf.registries(), buf.ids());
                try {
                    ItemRestriction restriction = fromNetwork(entry);
                    if (entry.isReadable()) throw new IllegalStateException(entry.readableBytes() + " unread bytes");
                    restrictions.add(restriction);
                } catch (RuntimeException exception) {
                    ItemRestrictions.API.LOGGER.warn("Ignored an item restriction the client could not read: {}",
                            exception.getMessage());
                }
            }
            return restrictions;
        }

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

            for (JsonElement element : conditionsArray) {
                JsonObject condition = GsonHelper.convertToJsonObject(element, "condition");
                Identifier type = getIdentifier(condition, "type");
                var serializer = ArcRegistry.CONDITION.getOptional(type)
                        .orElseThrow(() -> new JsonParseException("Unknown condition " + type))
                        .getSerializer();
                conditions.add(serializer.fromJson(location, condition));
            }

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

    /**
     * The items this rule names through its positive item selectors, with tags expanded against the given
     * registries. Empty when the rule targets items dynamically (inverted or nested selectors, equipment checks,
     * or no item condition at all). Callers own the returned stacks.
     */
    public List<ItemStack> getTargets(RegistryAccess registries) {
        return conditions.stream().filter(RestrictionIndex::isSelector)
                .flatMap(condition -> switch (condition) {
                    case ItemsCondition items -> items.getItemStacks(registries).stream();
                    case ItemCondition item -> java.util.stream.Stream.of(item.getItemStackTemplate().create());
                    default -> java.util.stream.Stream.<ItemStack>empty();
                })
                .filter(stack -> !stack.isEmpty()).toList();
    }

    public boolean isClientSide() {
        return clientSide;
    }
}
