package com.daqem.itemrestrictions.test;

import com.daqem.arc.api.action.data.ActionDataBuilder;
import com.daqem.arc.api.action.data.IActionDataType;
import com.daqem.arc.api.player.ArcPlayer;
import com.daqem.itemrestrictions.data.ItemRestriction;
import com.daqem.itemrestrictions.data.ItemRestrictionManager;
import com.daqem.itemrestrictions.data.RestrictionRequirement;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.List;

/** Shared assertions. Throws with a readable message on the first failure. */
final class TestChecks {
    static final Identifier LEVEL = Identifier.parse("test:level_unlock");
    static final Identifier SECRET = Identifier.parse("test:secret_unlock");
    static final Identifier SERVER_ONLY = Identifier.parse("test:server_only");

    static void check(boolean passed, String message) {
        if (!passed) throw new AssertionError(message);
    }

    static List<Identifier> ids(List<ItemRestriction> rules) {
        return rules.stream().map(ItemRestriction::getIdentifier).toList();
    }

    static List<Identifier> requirementIds(Player player, ItemStack stack) {
        return ItemRestrictionManager.getInstance().getRequirements(player, stack).stream()
                .map(requirement -> requirement.restriction().getIdentifier()).toList();
    }

    /** Server view. {@code locked} is whether the player is still below level 5. */
    static void server(Player player, boolean locked) {
        var manager = ItemRestrictionManager.getInstance();
        var flint = Items.FLINT.getDefaultInstance();
        var visible = ids(manager.getVisibleRestrictions(player));
        check(visible.contains(LEVEL), "level rule must be visible: " + visible);
        check(!visible.contains(SERVER_ONLY), "client_side=false rule must not be visible");
        check(visible.contains(SECRET) == player.entityTags().contains(TestUnlocks.REVEAL_TAG), "secret rule visibility must follow the provider");

        // Enforcement ignores presentation visibility.
        var data = new ActionDataBuilder((ArcPlayer) player, null)
                .withData(IActionDataType.ITEM_STACK, flint).withData(IActionDataType.ITEM, Items.FLINT).build();
        var applicable = ids(manager.getApplicableRestrictions(data));
        check(applicable.contains(SECRET) && applicable.contains(SERVER_ONLY), "hidden rules must still be enforced: " + applicable);
        check(applicable.contains(LEVEL) == locked, "level rule enforcement: " + applicable);

        var requirements = manager.getRequirements(player, flint);
        var ids = requirements.stream().map(r -> r.restriction().getIdentifier()).toList();
        check(!ids.contains(SERVER_ONLY), "requirements must only list visible rules: " + ids);
        check(ids.contains(LEVEL) == locked, "level requirement: " + ids);
        if (locked) {
            RestrictionRequirement level = requirements.get(ids.indexOf(LEVEL));
            check(!level.contextual() && level.targeted(), "item-only rule must be targeted and not contextual");
            check(level.conditions().size() == 1 && level.checks().size() == 1, "selector must be excluded from conditions");
            check(level.unlocks().size() == 1 && level.unlocks().getFirst().id().equals(TestUnlocks.id(5)), "unlock reference: " + level.unlocks());
        }

        var unlockedBy = ids(manager.getRestrictionsUnlockedBy(player, TestUnlocks.KIND, TestUnlocks.id(5)));
        check(unlockedBy.equals(List.of(LEVEL)), "reverse lookup: " + unlockedBy);
        var targets = manager.getItemRestriction(LEVEL).getTargets(player.level().registryAccess());
        check(targets.size() == 1 && targets.getFirst().is(Items.FLINT), "targets: " + targets);

        // An item in an Arc OR group alongside block and entity alternatives.
        check(requirementIds(player, Items.STONE.getDefaultInstance()).contains(Identifier.parse("test:test")), "OR group rule for stone");
        var stone = manager.getRequirements(player, Items.STONE.getDefaultInstance());
        check(stone.stream().noneMatch(RestrictionRequirement::contextual), "stone matches the OR group directly");
        // The OR group's block and entity alternatives cannot be ruled out from an item alone.
        var stick = manager.getRequirements(player, Items.STICK.getDefaultInstance());
        check(stick.size() == 1 && stick.getFirst().restriction().getIdentifier().equals(Identifier.parse("test:test"))
                && stick.getFirst().contextual() && !stick.getFirst().targeted(), "stick: " + requirementIds(player, Items.STICK.getDefaultInstance()));
    }

    /** Client view. Returns the observed secret state for the server to compare. */
    static boolean client(Player player) {
        var manager = ItemRestrictionManager.getInstance();
        var visible = ids(manager.getVisibleRestrictions(player));
        check(visible.contains(LEVEL), "client must receive the level rule: " + visible);
        check(!visible.contains(SERVER_ONLY), "client must not receive server-only rules: " + visible);
        var requirements = manager.getRequirements(player, Items.FLINT.getDefaultInstance());
        check(requirements.stream().anyMatch(r -> r.restriction().getIdentifier().equals(LEVEL)
                && r.unlocks().stream().anyMatch(u -> u.id().equals(TestUnlocks.id(5)))), "client requirement with reference");
        return visible.contains(SECRET);
    }
}
