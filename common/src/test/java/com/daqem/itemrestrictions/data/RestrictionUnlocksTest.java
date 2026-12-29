package com.daqem.itemrestrictions.data;

import com.daqem.arc.api.condition.ICondition;
import com.daqem.arc.api.condition.IConditionSerializer;
import com.daqem.arc.api.condition.IConditionType;
import com.daqem.arc.data.ActionData;
import com.daqem.arc.data.condition.OrCondition;
import net.minecraft.SharedConstants;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.Bootstrap;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

class RestrictionUnlocksTest {

    @BeforeAll
    static void bootstrap() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    private record Fake(Identifier id, boolean inverted, String data) implements ICondition {
        @Override public IConditionType<? extends ICondition> getType() {
            return type(id);
        }
        @Override public IConditionSerializer<? extends ICondition> getSerializer() { throw new UnsupportedOperationException(); }
        @Override public boolean isMet(ActionData actionData) { return true; }
        @Override public boolean isInverted() { return inverted; }
        @Override public Component getName() { return Component.literal(data); }
        @Override public Component getDescription(Object... args) { return Component.literal(data); }
        @Override public Component getDescription() { return Component.literal(data); }
    }

    private static IConditionType<ICondition> type(Identifier id) {
        return new IConditionType<>() {
            @Override public Identifier getIdentifier() { return id; }
            @Override public IConditionSerializer<ICondition> getSerializer() { throw new UnsupportedOperationException(); }
        };
    }

    /** Arc AND groups extend OrCondition, so this covers both. Real group classes whose types would need Arc's registry, which needs a running platform. */
    private static OrCondition or(ICondition... children) {
        return new OrCondition(false, List.of(children)) {
            @Override public IConditionType<?> getType() { return type(Identifier.parse("arc:or")); }
        };
    }

    private static ItemRestriction rule(boolean clientSide, ICondition... conditions) {
        return new ItemRestriction(Identifier.parse("test:rule"), null, List.of(RestrictionType.CRAFT), List.of(conditions), clientSide);
    }

    @Test
    void questConditionsAreHiddenWithoutAProvider() {
        var quest = new Fake(Identifier.parse("questlines:quest_completed"), true, "secret");
        assertFalse(RestrictionUnlocks.visible(null, rule(true, quest)));
        // Also inside AND and OR groups, which must never be partially stripped.
        assertFalse(RestrictionUnlocks.visible(null, rule(true, or(quest))));
        assertFalse(RestrictionUnlocks.visible(null, rule(true, or(new Fake(Identifier.parse("arc:x"), false, ""), or(quest)))));
        assertTrue(RestrictionUnlocks.visible(null, rule(true, new Fake(Identifier.parse("other:plain"), false, ""))));
        assertTrue(RestrictionUnlocks.visible(null, rule(true)), "explicitly unconditional rules stay visible");
    }

    @Test
    void serverOnlyRulesAreNeverVisible() {
        assertFalse(RestrictionUnlocks.visible(null, rule(false)));
    }

    @Test
    void providersDecideVisibilityAndSupplyReferences() {
        var type = Identifier.parse("questlines_test:quest");
        RestrictionUnlocks.register(type, (player, condition) -> !((Fake) condition).data().equals("hidden"),
                (player, condition) -> condition.isInverted()
                        ? Optional.of(new UnlockReference(Identifier.parse("questlines:quest"), Identifier.parse("pack:" + ((Fake) condition).data()), Component.literal("Q")))
                        : Optional.empty());
        assertThrows(IllegalStateException.class, () -> RestrictionUnlocks.register(type, (p, c) -> true, (p, c) -> Optional.empty()));

        var shown = new Fake(type, true, "first");
        var hidden = new Fake(type, true, "hidden");
        assertTrue(RestrictionUnlocks.visible(null, rule(true, shown)));
        assertFalse(RestrictionUnlocks.visible(null, rule(true, shown, hidden)));
        assertFalse(RestrictionUnlocks.visible(null, rule(true, or(shown, hidden))));

        assertEquals(Identifier.parse("pack:first"), RestrictionUnlocks.resolve(null, shown).orElseThrow().id());
        // A non-inverted completion check would not be lifted by completing the quest.
        assertTrue(RestrictionUnlocks.resolve(null, new Fake(type, false, "first")).isEmpty());
    }
}
