package com.daqem.itemrestrictions.data;

import com.daqem.itemrestrictions.ItemRestrictions;
import net.minecraft.network.chat.MutableComponent;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;

public class RestrictionResult {

    private final List<RestrictionType> restrictedBy;

    public RestrictionResult() {
        restrictedBy = new ArrayList<>();
    }

    public RestrictionResult(List<RestrictionType> restrictedBy) {
        // Copied, as the given list can be the one of an item restriction itself
        this.restrictedBy = new ArrayList<>(new LinkedHashSet<>(restrictedBy));
    }

    /**
     * Combines the restriction types of both results in a new result. This result and the other result stay unchanged.
     */
    public RestrictionResult merge(RestrictionResult other) {
        List<RestrictionType> types = new ArrayList<>(this.restrictedBy);
        types.addAll(other.restrictedBy);
        return new RestrictionResult(types);
    }

    public boolean isRestricted() {
        return !this.restrictedBy.isEmpty();
    }

    public boolean isRestricted(RestrictionType restrictionType) {
        return this.restrictedBy.contains(restrictionType);
    }

    @SuppressWarnings("unused")
    public List<RestrictionType> getRestrictedBy() {
        return restrictedBy;
    }

    @SuppressWarnings("unused")
    public MutableComponent getMessage() {
        return ItemRestrictions.API.translatable("inventory.restricted", this.restrictedBy.size());
    }
}
