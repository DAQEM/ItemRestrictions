package com.daqem.itemrestrictions.data;

import com.daqem.arc.data.condition.item.ItemCondition;
import com.daqem.arc.registry.ArcRegistry;
import com.daqem.itemrestrictions.ItemRestrictions;
import com.daqem.itemrestrictions.config.ItemRestrictionsConfig;
import com.daqem.itemrestrictions.networking.clientbound.ClientboundUpdateItemRestrictionsPacket;
import com.daqem.knot.api.platform.Platform;
import com.google.gson.JsonParseException;
import io.netty.buffer.Unpooled;
import net.minecraft.SharedConstants;
import net.minecraft.core.Registry;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.Bootstrap;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.PathPackResources;
import net.minecraft.server.packs.resources.MultiPackResourceManager;
import net.minecraft.util.profiling.InactiveProfiler;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionUtils;
import net.minecraft.world.item.alchemy.Potions;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ItemRestrictionManagerTest {

    private static final String VALID = """
            {"types": ["craft", "brew"], "conditions": [
              {"type": "arc:item", "item": {"id": "minecraft:potion", "tag": {"Potion": "minecraft:swiftness"}}}
            ]}""";
    private static final String UNKNOWN_CONDITION = """
            {"types": ["craft"], "conditions": [
              {"type": "arc:items", "items": ["minecraft:stone"]}, {"type": "jobsplus:job_level", "level": 5}
            ]}""";

    @TempDir
    Path pack;

    @BeforeAll
    static void bootstrap() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
        ArcRegistry.init();
        // The loaders make a value available as soon as it is registered, Minecraft only does that when freezing
        Stream.of(ArcRegistry.CONDITION, ArcRegistry.NUMBER_PROVIDER).forEach(Registry::freeze);
    }

    @AfterEach
    void reset() throws IOException {
        ItemRestrictionsConfig.excludedRestrictions.set(List.of());
        Files.deleteIfExists(configRestriction());
    }

    @Test
    void unknownConditionTypesAreRejected() {
        JsonParseException exception = assertThrows(JsonParseException.class, () -> parse(UNKNOWN_CONDITION));
        assertTrue(exception.getMessage().contains("jobsplus:job_level"), exception.getMessage());
    }

    @Test
    void invalidRestrictionsAreSkippedOneByOne() throws IOException {
        // The restrictions of Jobs+ Tools all have a condition of Jobs+, which is optional
        for (int i = 0; i < 76; i++) {
            write("unknown_" + i, UNKNOWN_CONDITION);
        }
        write("not_json", "{");
        write("no_types", "{\"conditions\": []}");
        write("condition_is_a_string", "{\"types\": [\"craft\"], \"conditions\": [\"arc:is_wet\"]}");
        write("invalid_condition_id", "{\"types\": [\"craft\"], \"conditions\": [{\"type\": \"Not An Id\"}]}");
        write("invalid_item", "{\"types\": [\"craft\"], \"conditions\": [{\"type\": \"arc:item\", \"item\": \"minecraft:nothing\"}]}");
        write("valid", VALID);
        write("folder/valid", VALID);

        assertEquals(Set.of("test:valid", "test:folder/valid"), load());
    }

    @Test
    void skipsRestrictionsOnlyWhenTheirRequiredModIsAbsent() throws IOException {
        write("always", VALID);
        write("installed", VALID.replace("{\"types\"", "{\"required_mod\": \"itemrestrictions\", \"types\""));
        write("absent", VALID.replace("{\"types\"", "{\"required_mod\": \"jobsplus\", \"types\""));

        assertEquals(Set.of("test:always", "test:installed"), load());
    }

    @Test
    void readsTheConfigFolderAndExcludesRestrictions() throws IOException {
        write("valid", VALID);
        write("excluded", VALID);
        Files.createDirectories(configRestriction().getParent());
        Files.writeString(configRestriction(), VALID);
        ItemRestrictionsConfig.excludedRestrictions.set(List.of("test:excluded"));

        assertEquals(Set.of("test:valid", "custom:from_config"), load());
    }

    @Test
    void packetKeepsTheRestrictions() {
        ItemRestriction withoutIcon = parse(VALID);
        ItemRestriction withIcon = parse("""
                {"icon": {"id": "minecraft:potion", "tag": {"Potion": "minecraft:swiftness"}}, "types": ["smelt"], "conditions": [
                  {"type": "arc:item_equipped", "item": "minecraft:iron_helmet", "check_components": "none", "inverted": true}
                ], "client_side": false}""");
        assertTrue(withoutIcon.getIcon().isEmpty());

        FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
        ClientboundUpdateItemRestrictionsPacket.STREAM_CODEC.encode(buf, new ClientboundUpdateItemRestrictionsPacket(List.of(withoutIcon, withIcon)));
        List<ItemRestriction> decoded = ClientboundUpdateItemRestrictionsPacket.STREAM_CODEC.decode(buf).getItemRestrictions();
        assertEquals(0, buf.readableBytes());
        assertEquals(2, decoded.size());

        ItemStack swiftness = PotionUtils.setPotion(new ItemStack(Items.POTION), Potions.SWIFTNESS);
        assertTrue(decoded.get(0).getIcon().isEmpty());
        assertTrue(decoded.get(0).isClientSide());
        assertEquals(List.of(RestrictionType.CRAFT, RestrictionType.BREW), decoded.get(0).getRestrictionTypes());
        assertTrue(ItemStack.matches(swiftness, ((ItemCondition) decoded.get(0).getConditions().get(0)).getItemStack()));

        assertEquals(withIcon.getIdentifier(), decoded.get(1).getIdentifier());
        assertTrue(ItemStack.matches(swiftness, decoded.get(1).getIcon()));
        assertEquals(List.of(RestrictionType.SMELT), decoded.get(1).getRestrictionTypes());
        assertEquals(false, decoded.get(1).isClientSide());
        assertTrue(decoded.get(1).getConditions().get(0).isInverted());
    }

    private static ItemRestriction parse(String json) {
        return ItemRestrictionManager.GSON.fromJson(json.replaceFirst("\\{", "{\"location\": \"test:parsed\", "), ItemRestriction.class);
    }

    private Set<String> load() {
        try (MultiPackResourceManager resourceManager = new MultiPackResourceManager(PackType.SERVER_DATA, List.of(new PathPackResources("test", this.pack, false)))) {
            return new ItemRestrictionManager().prepare(resourceManager, InactiveProfiler.INSTANCE).stream()
                    .map(ItemRestriction::getIdentifier)
                    .map(ResourceLocation::toString)
                    .collect(Collectors.toSet());
        }
    }

    private void write(String name, String json) throws IOException {
        Path file = this.pack.resolve("data/test/itemrestrictions/restrictions/" + name + ".json");
        Files.createDirectories(file.getParent());
        Files.writeString(file, json);
    }

    private static Path configRestriction() {
        return Platform.INFO.getConfigFolder().resolve(ItemRestrictions.MOD_ID).resolve("restrictions/custom/from_config.json");
    }
}
