package com.daqem.itemrestrictions.test;

import com.daqem.arc.api.action.data.ActionDataBuilder;
import com.daqem.arc.api.action.data.IActionDataType;
import com.daqem.arc.api.player.ArcPlayer;
import com.daqem.itemrestrictions.data.ItemRestriction;
import com.daqem.itemrestrictions.data.ItemRestrictionManager;
import com.daqem.itemrestrictions.data.RestrictionType;
import com.daqem.knot.Knot;
import com.daqem.knot.api.platform.Platform;
import net.minecraft.commands.arguments.BooleanArgument;
import net.minecraft.commands.arguments.StringArgument;
import net.minecraft.commands.Commands;
import net.minecraft.world.item.Items;
import com.mojang.logging.LogUtils;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.Identifier;
import org.slf4j.Logger;

public class TestMod {
    public static final String MOD_ID = "itemrestrictions_test";
    public static final Logger LOGGER = LogUtils.getLogger();

    private static String opened = "";

    public static void init() {
        UnlockLevelCondition.init();
        TestUnlocks.init();
        Platform.INFO.executeOnPhysicalClient(() -> TestModClient::init);
        Knot.Events.Server.COMMAND_REGISTER.register((dispatcher, registry, selection) -> {
            dispatcher.register(Commands.literal("irtest_checks")
                    .then(Commands.argument("locked", BooleanArgument.bool()).executes(context -> {
                        try {
                            TestChecks.server(context.getSource().getPlayerOrException(), BooleanArgument.getBool(context, "locked"));
                            return 1;
                        } catch (AssertionError error) {
                            context.getSource().sendFailure(Component.literal(error.getMessage()));
                            return 0;
                        }
                    })));
            dispatcher.register(Commands.literal("irtest_sync").executes(context -> {
                ItemRestrictionManager.getInstance().syncTo(context.getSource().getPlayerOrException());
                return 1;
            }));
            dispatcher.register(Commands.literal("irtest_opened")
                    .then(Commands.argument("report", StringArgument.greedyString()).executes(context -> {
                        opened = StringArgument.getString(context, "report");
                        return 1;
                    })));
            dispatcher.register(Commands.literal("irtest_opened_ready").executes(context -> opened.isEmpty() ? 0 : 1));
            dispatcher.register(Commands.literal("irtest_opened_result")
                    .then(Commands.argument("secret", BooleanArgument.bool()).executes(context -> {
                        String expected = TestUnlocks.id(5) + " ok secret=" + BooleanArgument.getBool(context, "secret");
                        boolean passed = opened.equals(expected);
                        if (!passed) context.getSource().sendFailure(Component.literal("Expected '" + expected + "' but got '" + opened + "'"));
                        opened = "";
                        return passed ? 1 : 0;
                    })));
        });
        Knot.Events.Player.PLAYER_JOIN.register(player -> {
            var manager = ItemRestrictionManager.getInstance();
            if (manager.getItemRestriction(Identifier.parse("test:unknown")) != null
                    || manager.getItemRestriction(Identifier.parse("test:mixed")) != null
                    || manager.getItemRestriction(Identifier.parse("test:nested")) != null
                    || manager.getItemRestriction(Identifier.parse("test:pickaxe_test")) == null) {
                throw new AssertionError("Only rules with unknown conditions should be disabled");
            }
            var unconditional = ItemRestrictionManager.GSON.fromJson("""
                    {"location":"test:unconditional","types":["craft"],"conditions":[]}
                    """, ItemRestriction.class);
            var data = new ActionDataBuilder((ArcPlayer) player, null)
                    .withData(IActionDataType.ITEM_STACK, Items.STICK.getDefaultInstance()).build();
            if (!unconditional.isRestricted(data).isRestricted(RestrictionType.CRAFT)) {
                throw new AssertionError("Explicitly empty conditions must remain unconditional");
            }
            FailSafeChecks.run(player, data);
        });
    }

    public static Identifier getId(String id) {
        return Identifier.fromNamespaceAndPath(MOD_ID, id);
    }

    public static MutableComponent translatable(String str) {
        return Component.translatable(MOD_ID + "." + str);
    }

    public static MutableComponent translatable(String str, Object... objects) {
        return Component.translatable(MOD_ID + "." + str, objects);
    }

    public static MutableComponent literal(String str) {
        return Component.literal(str);
    }
}
