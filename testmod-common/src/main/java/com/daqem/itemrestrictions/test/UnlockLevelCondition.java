package com.daqem.itemrestrictions.test;

import com.daqem.arc.api.condition.AbstractCondition;
import com.daqem.arc.api.condition.IConditionType;
import com.daqem.arc.api.definition.ArcField;
import com.daqem.arc.api.definition.ArcFields;
import com.daqem.arc.api.definition.FieldSerializer;
import com.daqem.arc.data.ActionData;
import com.google.gson.JsonObject;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.GsonHelper;

/** Stands in for an optional integration's unlock condition. XP levels are synced, so clients can preview it. */
public final class UnlockLevelCondition extends AbstractCondition {
    public static final IConditionType<UnlockLevelCondition> TYPE =
            IConditionType.register(TestMod.getId("unlock_level"), new Serializer());

    private final int level;

    public UnlockLevelCondition(boolean inverted, int level) {
        super(inverted);
        this.level = level;
    }

    public int level() {
        return level;
    }

    @Override public IConditionType<?> getType() { return TYPE; }

    @Override public boolean isMet(ActionData data) {
        return data.getPlayer().arc$getPlayer().experienceLevel >= level;
    }

    @Override public Component getDescription() {
        return Component.literal((isInverted() ? "Below level " : "At least level ") + level);
    }

    static void init() {
    }

    public static final class Serializer implements FieldSerializer.Condition<UnlockLevelCondition> {
        @Override public void define(ArcFields<UnlockLevelCondition> fields) {
            fields.field("level", ArcField.Type.INTEGER, c -> c.level).range(0, 100).optional(1);
        }

        @Override public UnlockLevelCondition fromJson(Identifier id, JsonObject json, boolean inverted) {
            return new UnlockLevelCondition(inverted, GsonHelper.getAsInt(json, "level", 1));
        }
    }
}
