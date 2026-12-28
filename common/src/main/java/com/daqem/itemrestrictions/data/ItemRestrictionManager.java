package com.daqem.itemrestrictions.data;

import com.daqem.itemrestrictions.ItemRestrictions;
import com.daqem.itemrestrictions.config.ItemRestrictionsConfig;
import com.daqem.knot.api.platform.Platform;
import com.google.common.collect.ImmutableMap;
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

    private ImmutableMap<Identifier, ItemRestriction> itemRestrictions = ImmutableMap.of();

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
        this.itemRestrictions = object.stream()
                .collect(ImmutableMap.toImmutableMap(
                        ItemRestriction::getIdentifier,
                        itemRestriction -> itemRestriction
                ));
    }

    public static ItemRestrictionManager getInstance() {
        return instance != null ? instance : new ItemRestrictionManager();
    }

    public List<ItemRestriction> getItemRestrictions() {
        return itemRestrictions.values().asList();
    }

    public ItemRestriction getItemRestriction(Identifier location) {
        return itemRestrictions.get(location);
    }

    public void setItemRestrictions(List<ItemRestriction> itemRestrictions) {
        this.itemRestrictions = itemRestrictions.stream()
                .collect(ImmutableMap.toImmutableMap(
                        ItemRestriction::getIdentifier,
                        itemRestriction -> itemRestriction
                ));
    }
}
