package com.daqem.itemrestrictions.data;

import com.daqem.itemrestrictions.ItemRestrictions;
import com.daqem.itemrestrictions.config.ItemRestrictionsConfig;
import com.daqem.knot.api.platform.Platform;
import com.daqem.arc.api.action.data.ActionDataBuilder;
import com.daqem.arc.api.action.data.IActionDataType;
import com.daqem.arc.api.player.ArcPlayer;
import com.daqem.itemrestrictions.networking.clientbound.ClientboundUpdateItemRestrictionsPacket;
import com.daqem.knot.Knot;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import com.daqem.arc.data.ActionData;
import net.minecraft.world.item.ItemStack;
import com.google.gson.*;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimplePreparableReloadListener;
import net.minecraft.util.GsonHelper;
import net.minecraft.util.profiling.ProfilerFiller;
import org.jetbrains.annotations.NotNull;

import java.io.BufferedReader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.Stream;

public class ItemRestrictionManager extends SimplePreparableReloadListener<List<ItemRestriction>> {

    public static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping()
            .registerTypeHierarchyAdapter(ItemRestriction.class, new ItemRestriction.Serializer())
            .create();

    private static final RestrictionIndex EMPTY = new RestrictionIndex(List.of());
    private volatile RestrictionIndex index = EMPTY;
    private volatile RestrictionIndex clientIndex = EMPTY;

    private static ItemRestrictionManager instance;

    public ItemRestrictionManager() {
        instance = this;
    }

    @Override
    protected @NotNull List<ItemRestriction> prepare(ResourceManager resourceManager, @NotNull ProfilerFiller profilerFiller) {
        Map<Identifier, Resource> resourceMap = resourceManager.listResources("itemrestrictions/restrictions", (resourceLocation) ->
                        resourceLocation.getPath().endsWith(".json")).entrySet().stream()
                .collect(Collectors.toMap(entry ->
                                Identifier.fromNamespaceAndPath(
                                        entry.getKey().getNamespace(),
                                        entry.getKey().getPath()
                                                .substring(0, entry.getKey().getPath().length() - ".json".length())
                                                .substring("itemrestrictions/restrictions/".length())),
                        Map.Entry::getValue));

        Map<Identifier, JsonObject> map = new HashMap<>();
        for (Map.Entry<Identifier, Resource> entry : resourceMap.entrySet()) {
            Identifier location = entry.getKey();
            try (BufferedReader reader = entry.getValue().openAsReader()) {
                JsonObject jsonElement = GsonHelper.parse(reader);
                map.put(location, jsonElement);
            }
            catch (Exception runtimeException) {
                ItemRestrictions.API.LOGGER.error("Parsing error loading item restriction {}", location, runtimeException);
            }
        }

        try {
            Path configDir = Platform.INFO.getConfigFolder().resolve(ItemRestrictions.MOD_ID).resolve("restrictions");
            if (!Files.exists(configDir)) {
                Files.createDirectories(configDir);
            }
            try (Stream<Path> paths = Files.walk(configDir)) {
                paths.filter(path -> path.toString().endsWith(".json"))
                        .forEach(path -> {
                            try (BufferedReader reader = Files.newBufferedReader(path)) {
                                JsonObject jsonElement = GsonHelper.parse(reader);
                                String relativePath = configDir.relativize(path).toString();
                                relativePath = relativePath.replace("\\", "/");
                                relativePath = relativePath.substring(0, relativePath.length() - ".json".length());
                                String namespace;
                                String resourcePath;
                                int firstSlashIndex = relativePath.indexOf('/');
                                if (firstSlashIndex > 0) {
                                    namespace = relativePath.substring(0, firstSlashIndex);
                                    resourcePath = relativePath.substring(firstSlashIndex + 1);
                                } else {
                                    namespace = ItemRestrictions.MOD_ID;
                                    resourcePath = relativePath;
                                }
                                Identifier location = Identifier.fromNamespaceAndPath(namespace, resourcePath);
                                map.put(location, jsonElement);
                            } catch (Exception e) {
                                ItemRestrictions.API.LOGGER.error("Parsing error loading restriction from config {}", path, e);
                            }
                        });
            }
        } catch (Exception e) {
            ItemRestrictions.API.LOGGER.error("Error loading restrictions from config", e);
        }
        List<ItemRestriction> itemRestrictions = new ArrayList<>();
        List<String> excludedRestrictions = ItemRestrictionsConfig.excludedRestrictions.get();


        for (Map.Entry<Identifier, JsonObject> entry : map.entrySet()) {
            Identifier location = entry.getKey();
            if (excludedRestrictions.contains(location.toString())) {
                continue;
            }
            JsonObject jsonObject = entry.getValue();
            jsonObject.addProperty("location", location.toString());
            try {
                ItemRestriction itemRestriction = GSON.fromJson(entry.getValue(), ItemRestriction.class);
                itemRestrictions.add(itemRestriction);
            }
            catch (RuntimeException exception) {
                // A failed condition (including inside an Arc group) invalidates the whole rule.
                ItemRestrictions.API.LOGGER.warn("Disabled item restriction {}: {}", location, exception.getMessage());
            }
        }

        return itemRestrictions;
    }

    @Override
    protected void apply(List<ItemRestriction> object, @NotNull ResourceManager resourceManager, @NotNull ProfilerFiller profilerFiller) {
        ItemRestrictions.API.LOGGER.info("Loaded {} item restrictions", object.size());
        setItemRestrictions(object);
    }

    public static ItemRestrictionManager getInstance() {
        return instance != null ? instance : new ItemRestrictionManager();
    }

    public List<ItemRestriction> getItemRestrictions() {
        return index.rules.values().asList();
    }

    public ItemRestriction getItemRestriction(Identifier location) {
        return index.rules.get(location);
    }

    public void setItemRestrictions(List<ItemRestriction> itemRestrictions) {
        index = new RestrictionIndex(itemRestrictions);
    }

    /** Ordered candidates, including dynamic rules. Always evaluate before enforcing. */
    public List<ItemRestriction> getCandidates(ItemStack stack) {
        return index.candidates(stack.typeHolder()).toList();
    }

    /** Rules actually blocking the given action, including all event-specific Arc data. */
    public List<ItemRestriction> getApplicableRestrictions(ActionData data) {
        ItemStack stack = data.getData(IActionDataType.ITEM_STACK);
        if (stack == null) return List.of();
        boolean client = data.getPlayer().arc$getLevel().isClientSide();
        return (client ? clientIndex : index).candidates(stack.typeHolder())
                .filter(rule -> !client || RestrictionUnlocks.visible(data.getPlayer().arc$getPlayer(), rule))
                .filter(rule -> rule.matches(data))
                .toList();
    }

    /** Combines restrictions without mutating a rule or re-evaluating its conditions. */
    public RestrictionResult evaluate(ActionData data) {
        RestrictionResult result = new RestrictionResult();
        for (var rule : getApplicableRestrictions(data)) {
            result.merge(new RestrictionResult(rule.getRestrictionTypes()));
        }
        return result;
    }

    /** All rules safe to show to this viewer, including rules already unlocked. */
    public List<ItemRestriction> getVisibleRestrictions(Player player) {
        return forViewer(player).rules.values().stream()
                .filter(rule -> RestrictionUnlocks.visible(player, rule)).toList();
    }

    private RestrictionIndex forViewer(Player player) {
        return player.level().isClientSide() ? clientIndex : index;
    }

    /**
     * Rules that block this item for the viewer, previewed with the item, player and world only. Evaluation
     * never dispatches actions or consumes progress. Rules that need block, entity or recipe data are kept and
     * marked {@link RestrictionRequirement#contextual()}. Works on both sides; the client only knows synced rules.
     */
    public List<RestrictionRequirement> getRequirements(Player player, ItemStack stack) {
        if (stack.isEmpty() || !(player instanceof ArcPlayer arcPlayer)) return List.of();
        var data = new ActionDataBuilder(arcPlayer, null)
                .withData(IActionDataType.ITEM_STACK, stack)
                .withData(IActionDataType.ITEM, stack.getItem())
                .withData(IActionDataType.WORLD, player.level()).build();
        return forViewer(player).candidates(stack.typeHolder())
                .filter(rule -> !rule.getRestrictionTypes().isEmpty() && RestrictionUnlocks.visible(player, rule))
                .flatMap(rule -> RestrictionRequirement.evaluate(player, rule, data).stream())
                .toList();
    }

    /**
     * Visible rules with a condition that resolves to the given reference, for "what does this quest unlock".
     * Pair with {@link ItemRestriction#getTargets} to list the affected items.
     */
    public List<ItemRestriction> getRestrictionsUnlockedBy(Player player, Identifier kind, Identifier id) {
        return getVisibleRestrictions(player).stream()
                .filter(rule -> rule.getConditions().stream()
                        .filter(condition -> !RestrictionIndex.isSelector(condition))
                        .flatMap(condition -> RestrictionUnlocks.resolve(player, condition).stream())
                        .anyMatch(reference -> reference.kind().equals(kind) && reference.id().equals(id)))
                .toList();
    }

    /** Visible, provider-supplied unlocks for the currently blocking rules. */
    public List<UnlockReference> getUnlocks(Player player, ItemStack stack) {
        return getRequirements(player, stack).stream().flatMap(group -> group.unlocks().stream()).distinct().toList();
    }

    /** Re-send after a viewer gains or loses access to hidden information. Call on the server thread. */
    public void syncTo(ServerPlayer player) {
        Knot.NETWORKING.sendToPlayer(player, new ClientboundUpdateItemRestrictionsPacket(getVisibleRestrictions(player)));
    }

    /** Installs a full replacement, keeping the integrated server's authoritative index separate. */
    public void setClientRestrictions(List<ItemRestriction> rules, boolean integrated) {
        var replacement = new RestrictionIndex(rules);
        clientIndex = replacement;
        if (!integrated) index = replacement; // Preserve legacy manager lookups on remote clients.
    }

    public void clearClientRestrictions() {
        if (index == clientIndex) index = EMPTY;
        clientIndex = EMPTY;
    }
}
