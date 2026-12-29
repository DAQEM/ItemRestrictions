package com.daqem.itemrestrictions.data;

import com.daqem.arc.api.condition.ICondition;
import net.minecraft.world.entity.player.Player;

import java.util.List;

/**
 * One currently blocking rule. Conditions are the non-selector predicates that keep it active.
 * Breaking any one clears this rule, but other rules may still block the same operation.
 */
public record RestrictionRequirement(ItemRestriction restriction, List<ICondition> conditions,
                                     List<UnlockReference> unlocks) {
    public RestrictionRequirement {
        conditions = List.copyOf(conditions);
        unlocks = List.copyOf(unlocks);
    }

    static RestrictionRequirement of(Player player, ItemRestriction rule) {
        var conditions = rule.getConditions().stream().filter(condition -> !RestrictionIndex.isSelector(condition)).toList();
        var unlocks = conditions.stream().flatMap(condition -> RestrictionUnlocks.resolve(player, condition).stream()).toList();
        return new RestrictionRequirement(rule, conditions, unlocks);
    }
}
