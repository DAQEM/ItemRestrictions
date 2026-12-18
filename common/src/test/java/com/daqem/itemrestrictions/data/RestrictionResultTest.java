package com.daqem.itemrestrictions.data;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RestrictionResultTest {

    @Test
    void copiesTheGivenTypes() {
        List<RestrictionType> types = new ArrayList<>(List.of(RestrictionType.CRAFT));
        RestrictionResult result = new RestrictionResult(types);

        types.add(RestrictionType.SMELT);
        assertEquals(List.of(RestrictionType.CRAFT), result.getRestrictedBy());

        result.getRestrictedBy().add(RestrictionType.BREW);
        assertEquals(List.of(RestrictionType.CRAFT, RestrictionType.SMELT), types);
    }

    @Test
    void removesDuplicatesAndKeepsTheOrder() {
        RestrictionResult result = new RestrictionResult(List.of(RestrictionType.SMELT, RestrictionType.CRAFT, RestrictionType.SMELT));
        assertEquals(List.of(RestrictionType.SMELT, RestrictionType.CRAFT), result.getRestrictedBy());
    }

    @Test
    void mergeReturnsANewResult() {
        RestrictionResult first = new RestrictionResult(List.of(RestrictionType.CRAFT, RestrictionType.REPAIR));
        RestrictionResult second = new RestrictionResult(List.of(RestrictionType.REPAIR, RestrictionType.BREW));

        RestrictionResult merged = first.merge(second);
        assertNotSame(first, merged);
        assertNotSame(second, merged);
        assertEquals(List.of(RestrictionType.CRAFT, RestrictionType.REPAIR, RestrictionType.BREW), merged.getRestrictedBy());
        assertEquals(List.of(RestrictionType.CRAFT, RestrictionType.REPAIR), first.getRestrictedBy());
        assertEquals(List.of(RestrictionType.REPAIR, RestrictionType.BREW), second.getRestrictedBy());
    }

    @Test
    void onlyRestrictsItsOwnTypes() {
        assertFalse(new RestrictionResult().isRestricted());
        RestrictionResult result = new RestrictionResult(List.of(RestrictionType.CRAFT));
        assertTrue(result.isRestricted());
        assertTrue(result.isRestricted(RestrictionType.CRAFT));
        assertFalse(result.isRestricted(RestrictionType.SMELT));
    }
}
