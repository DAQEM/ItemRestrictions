package com.daqem.itemrestrictions.data;

import com.daqem.arc.api.condition.ICondition;
import com.daqem.arc.data.condition.OrCondition;
import com.daqem.itemrestrictions.ItemRestrictions;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Player;

import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BiFunction;
import java.util.function.BiPredicate;

/** Common integration hooks. Register on both physical sides before the first player joins. */
public final class RestrictionUnlocks {
    private RestrictionUnlocks() {}

    private record Provider(BiPredicate<Player, ICondition> visible,
                            BiFunction<Player, ICondition, Optional<UnlockReference>> unlock) {}

    private static final Map<Identifier, Provider> PROVIDERS = new ConcurrentHashMap<>();

    /**
     * Visibility must deny unknown or secret data, including on the client. A denial hides the whole
     * rule from sync and presentation, never from server enforcement. Return a reference only if
     * fulfilling it actually clears this condition (e.g. an inverted completion check).
     */
    public static void register(Identifier type, BiPredicate<Player, ICondition> visible,
                                BiFunction<Player, ICondition, Optional<UnlockReference>> unlock) {
        if (PROVIDERS.putIfAbsent(type, new Provider(visible, unlock)) != null) {
            throw new IllegalStateException("Duplicate restriction provider for " + type);
        }
    }

    static boolean visible(Player player, ItemRestriction rule) {
        return rule.isClientSide() && rule.getConditions().stream().allMatch(condition -> visible(player, condition));
    }

    private static boolean visible(Player player, ICondition condition) {
        Identifier type = condition.getType().getIdentifier();
        Provider provider = PROVIDERS.get(type);
        // Quest identifiers must never cross the network without an explicit visibility decision.
        if (provider == null && type.getNamespace().equals("questlines")) return false;
        try {
            if (provider != null && !provider.visible.test(player, condition)) return false;
            // Arc AND also extends OrCondition. Never strip individual children from a group.
            return !(condition instanceof OrCondition group)
                    || group.getConditions().stream().allMatch(child -> visible(player, child));
        } catch (RuntimeException error) {
            ItemRestrictions.API.LOGGER.warn("Hiding restriction after visibility check failed for {}", type, error);
            return false;
        }
    }

    static Optional<UnlockReference> resolve(Player player, ICondition condition) {
        var type = condition.getType().getIdentifier();
        var provider = PROVIDERS.get(type);
        if (provider == null) return Optional.empty();
        try {
            return provider.unlock.apply(player, condition);
        } catch (RuntimeException error) {
            ItemRestrictions.API.LOGGER.warn("Skipping unlock reference after lookup failed for {}", type, error);
            return Optional.empty();
        }
    }
}
