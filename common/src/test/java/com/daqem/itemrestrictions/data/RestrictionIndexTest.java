package com.daqem.itemrestrictions.data;

import com.daqem.arc.api.ComponentMatchType;
import com.daqem.arc.data.condition.item.ItemsCondition;
import com.daqem.arc.model.ArcItemStack;
import net.minecraft.SharedConstants;
import net.minecraft.resources.Identifier;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.Items;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class RestrictionIndexTest {
    @BeforeAll
    static void bootstrap() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    @Test
    void replacesSnapshotAndPreservesOrderWithDynamicRulesAndDuplicateTargets() {
        var target = new ArcItemStack(new ItemStackTemplate(Items.STICK));
        var direct = new ItemRestriction(Identifier.parse("test:direct"), null, List.of(RestrictionType.BREW),
                List.of(new ItemsCondition(false, ComponentMatchType.NONE, List.of(target, target), List.of())), true);
        var inverted = new ItemRestriction(Identifier.parse("test:inverted"), null, List.of(RestrictionType.CRAFT),
                List.of(new ItemsCondition(true, ComponentMatchType.NONE, List.of(target), List.of())), true);
        var index = new RestrictionIndex(List.of(inverted, direct));
        assertEquals(List.of(inverted, direct), index.candidates(Items.STICK.builtInRegistryHolder()).toList());
        assertEquals(List.of(inverted), index.candidates(Items.STONE.builtInRegistryHolder()).toList());
        index = new RestrictionIndex(List.of());
        assertTrue(index.candidates(Items.STICK.builtInRegistryHolder()).toList().isEmpty());
        assertNull(index.rules.get(direct.getIdentifier()));
    }

    @Test
    void mergedResultsDoNotModifyRuleTypes() {
        var types = List.of(RestrictionType.CRAFT);
        var result = new RestrictionResult(types);
        result.merge(new RestrictionResult(List.of(RestrictionType.SMELT)));
        assertEquals(List.of(RestrictionType.CRAFT, RestrictionType.SMELT), result.getRestrictedBy());
        assertEquals(List.of(RestrictionType.CRAFT), types);
    }
}
