package com.daqem.itemrestrictions.data;

import com.daqem.arc.api.condition.ICondition;
import com.daqem.arc.data.condition.item.ItemCondition;
import com.daqem.arc.data.condition.item.ItemsCondition;
import com.daqem.arc.model.target.ArcItemTarget;
import com.google.common.collect.ImmutableListMultimap;
import com.google.common.collect.ImmutableMap;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.core.Holder;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Stream;

/** One snapshot per reload. A bucket is a necessary condition, never a sufficient match. */
final class RestrictionIndex {
    private record Entry(int order, ItemRestriction rule) {}

    final ImmutableMap<Identifier, ItemRestriction> rules;
    private final ImmutableListMultimap<Item, Entry> items;
    private final ImmutableListMultimap<TagKey<Item>, Entry> tags;
    private final List<Entry> fallback;

    RestrictionIndex(List<ItemRestriction> restrictions) {
        var byId = ImmutableMap.<Identifier, ItemRestriction>builder();
        var byItem = ImmutableListMultimap.<Item, Entry>builder();
        var byTag = ImmutableListMultimap.<TagKey<Item>, Entry>builder();
        var dynamic = new ArrayList<Entry>();
        int order = 0;
        for (var rule : restrictions) {
            byId.put(rule.getIdentifier(), rule);
            var entry = new Entry(order++, rule);
            // Any positive top-level selector must match. Never narrow a mixed OR or an equipment target.
            ICondition selector = rule.getConditions().stream().filter(RestrictionIndex::isSelector).findFirst().orElse(null);
            if (selector instanceof ItemCondition single) {
                byItem.put(single.getItemStackTemplate().item().value(), entry);
            } else if (selector instanceof ItemsCondition multiple) {
                multiple.getItems().forEach(item -> byItem.put(item.getItemStackTemplate().item().value(), entry));
                multiple.getItemTags().forEach(tag -> byTag.put(tag, entry));
            } else {
                dynamic.add(entry);
            }
        }
        rules = byId.buildOrThrow();
        items = byItem.build();
        tags = byTag.build();
        fallback = List.copyOf(dynamic);
    }

    static boolean isSelector(ICondition condition) {
        return !condition.isInverted() && (condition.getClass() == ItemsCondition.class
                || condition.getClass() == ItemCondition.class && ((ItemCondition) condition).getTarget() == ArcItemTarget.ACTION);
    }

    Stream<ItemRestriction> candidates(Holder<Item> item) {
        // Arc's ACTION target can substitute ITEM when the provided stack is empty.
        if (item.value() == Items.AIR) return rules.values().stream();
        var direct = items.get(item.value());
        if (tags.isEmpty() && fallback.isEmpty()) return direct.stream().map(Entry::rule).distinct();
        if (tags.isEmpty() && direct.isEmpty()) return fallback.stream().map(Entry::rule);

        // Query live holder tags, including changes applied after the reload listener ran.
        Stream<Entry> matchingTags = tags.isEmpty() ? Stream.empty()
                : item.tags().flatMap(tag -> tags.get(tag).stream());
        return Stream.concat(Stream.concat(direct.stream(), matchingTags), fallback.stream())
                .distinct().sorted(Comparator.comparingInt(Entry::order)).map(Entry::rule);
    }
}
