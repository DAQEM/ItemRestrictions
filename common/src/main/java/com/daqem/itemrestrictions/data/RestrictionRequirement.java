package com.daqem.itemrestrictions.data;

import com.daqem.arc.api.condition.ConditionEvaluator;
import com.daqem.arc.api.condition.ICondition;
import com.daqem.arc.data.ActionData;
import net.minecraft.world.entity.player.Player;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * One rule that currently blocks an item for a viewer.
 *
 * <p>{@code conditions} are the rule's non-selector predicates and {@code checks} their diagnostic results from
 * ArcLib's {@link ConditionEvaluator}, in the same order. Breaking any one of them clears this rule, but other
 * rules may still block the same operation. {@code contextual} is set when a check needs block, entity or recipe
 * data that an item preview does not have, so the rule only blocks in some situations. {@code targeted} is set
 * when the rule names this item through a top-level item or tag selector, as opposed to matching every item.</p>
 */
public record RestrictionRequirement(ItemRestriction restriction, List<ICondition> conditions,
                                     List<ConditionEvaluator.Check> checks, boolean contextual,
                                     boolean targeted, List<UnlockReference> unlocks) {
    public RestrictionRequirement {
        conditions = List.copyOf(conditions);
        checks = List.copyOf(checks);
        unlocks = List.copyOf(unlocks);
    }

    /** Evaluates without side effects. Empty when a condition fails or errors in the preview. */
    static Optional<RestrictionRequirement> evaluate(Player player, ItemRestriction rule, ActionData preview) {
        var result = ConditionEvaluator.evaluate(preview, rule.getConditions());
        boolean contextual = false;
        boolean targeted = false;
        List<ICondition> conditions = new ArrayList<>();
        List<ConditionEvaluator.Check> checks = new ArrayList<>();
        for (int i = 0; i < result.checks().size(); i++) {
            var check = result.checks().get(i);
            switch (check.status()) {
                case FAIL, ERROR -> {
                    return Optional.empty();
                }
                case MISSING -> contextual = true;
                case PASS -> {}
            }
            ICondition condition = rule.getConditions().get(i);
            if (RestrictionIndex.isSelector(condition)) {
                targeted = true;
            } else {
                conditions.add(condition);
                checks.add(check);
            }
        }
        var unlocks = conditions.stream()
                .flatMap(condition -> RestrictionUnlocks.resolve(player, condition).stream()).distinct().toList();
        return Optional.of(new RestrictionRequirement(rule, conditions, checks, contextual, targeted, unlocks));
    }
}
