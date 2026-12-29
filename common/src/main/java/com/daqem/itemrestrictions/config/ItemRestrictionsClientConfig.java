package com.daqem.itemrestrictions.config;

import com.daqem.itemrestrictions.ItemRestrictions;
import com.daqem.knot.api.platform.Platform;
import com.daqem.yamlconfig.api.config.ConfigExtension;
import com.daqem.yamlconfig.api.config.ConfigType;
import com.daqem.yamlconfig.api.config.IConfigBuilder;
import com.daqem.yamlconfig.api.config.entry.IConfigEntry;
import com.daqem.yamlconfig.impl.config.ConfigBuilder;

/** Client-only presentation preferences. Never read on a dedicated server. */
public class ItemRestrictionsClientConfig {

    public static final IConfigEntry<Boolean> showTooltips;
    public static final IConfigEntry<Boolean> conditionsRequireShift;

    static {
        IConfigBuilder builder = new ConfigBuilder(
                ItemRestrictions.MOD_ID,
                "item-restrictions-client",
                ConfigExtension.YAML,
                ConfigType.CLIENT,
                Platform.INFO.getConfigFolder().resolve(ItemRestrictions.MOD_ID)
        );

        builder.push("tooltips");
        showTooltips = builder.defineBoolean("enabled", true)
                .withComments("Show why an item is restricted and what unlocks it in item tooltips.");
        conditionsRequireShift = builder.defineBoolean("conditions_require_shift", true)
                .withComments("Only list the conditions of a restriction while Shift is held, when an unlock is known.");
        builder.pop();

        builder.build();
    }

    public static void init() {
    }
}
