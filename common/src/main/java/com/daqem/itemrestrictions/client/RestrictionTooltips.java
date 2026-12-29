package com.daqem.itemrestrictions.client;

import com.daqem.arc.api.condition.ICondition;
import com.daqem.itemrestrictions.ItemRestrictions;
import com.daqem.itemrestrictions.config.ItemRestrictionsClientConfig;
import com.daqem.itemrestrictions.data.ItemRestrictionManager;
import com.daqem.itemrestrictions.data.RestrictionRequirement;
import com.daqem.itemrestrictions.data.RestrictionType;
import com.daqem.itemrestrictions.data.UnlockReference;
import com.daqem.knot.Knot;
import com.daqem.knot.events.EventResult;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.ChatFormatting;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentUtils;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;

/**
 * Client API for restriction tooltips. Register from client initialisation only.
 *
 * <p>{@link #registerExtension} adds or changes tooltip lines for any item, restricted or not.
 * {@link #registerOpener} makes {@link UnlockReference}s of one kind openable: while such a reference is shown in
 * a tooltip, the "open unlock" key calls the opener, for example to open a quest in a quest book. Nothing here
 * depends on the mod that supplies the references.</p>
 */
public final class RestrictionTooltips {
    private RestrictionTooltips() {}

    /** Everything a tooltip extension may read. {@code lines} is the live tooltip and may be changed. */
    public record Context(LocalPlayer player, ItemStack stack, TooltipFlag flag,
                          List<RestrictionRequirement> requirements, List<Component> lines) {
        public boolean restricted() {
            return !requirements.isEmpty();
        }
    }

    @FunctionalInterface
    public interface Extension {
        /** Runs after the built-in lines on the render thread. Keep it cheap: tooltips are rebuilt every frame. */
        void append(Context context);
    }

    public static final KeyMapping OPEN_UNLOCK = new KeyMapping("key.itemrestrictions.open_unlock",
            InputConstants.Type.KEYBOARD, InputConstants.KEY_O, KeyMapping.Category.INVENTORY);

    private static final long HOVER_WINDOW_NANOS = 250_000_000L;
    private static final List<Extension> EXTENSIONS = new CopyOnWriteArrayList<>();
    private static final Map<Identifier, Consumer<UnlockReference>> OPENERS = new ConcurrentHashMap<>();

    private static @Nullable Cache cache;
    private static List<UnlockReference> hovered = List.of();
    private static long hoveredAt;

    private record Cache(ItemStack stack, long gameTime, List<RestrictionRequirement> requirements) {}

    public static void registerExtension(Extension extension) {
        EXTENSIONS.add(extension);
    }

    /** Called on the render thread with a reference the server let this player see. */
    public static void registerOpener(Identifier kind, Consumer<UnlockReference> opener) {
        if (OPENERS.putIfAbsent(kind, opener) != null) {
            throw new IllegalStateException("Duplicate unlock opener for " + kind);
        }
    }

    public static boolean canOpen(UnlockReference reference) {
        return OPENERS.containsKey(reference.kind());
    }

    /** Opens a reference with its registered opener. Returns false when no opener is registered or it failed. */
    public static boolean open(UnlockReference reference) {
        var opener = OPENERS.get(reference.kind());
        if (opener == null) return false;
        try {
            opener.accept(reference);
            return true;
        } catch (RuntimeException error) {
            ItemRestrictions.API.LOGGER.warn("Failed to open unlock reference {} {}", reference.kind(), reference.id(), error);
            return false;
        }
    }

    static void init() {
        Knot.KEY_MAPPING_REGISTRY.register(OPEN_UNLOCK);
        Knot.Events.Client.TOOLTIP_GATHER_COMPONENTS.register(RestrictionTooltips::gather);
        Knot.Events.Client.PLAYER_QUIT.register(player -> clear());
        com.daqem.knot.events.client.ClientScreenInputEvent.KEY_PRESSED_PRE.register((client, screen, key, scanCode, modifiers) ->
                OPEN_UNLOCK.matches(new KeyEvent(key, scanCode, modifiers, false)) && openHovered()
                        ? EventResult.INTERRUPT_TRUE : EventResult.PASS);
    }

    static void clear() {
        cache = null;
        hovered = List.of();
    }

    private static boolean openHovered() {
        if (System.nanoTime() - hoveredAt > HOVER_WINDOW_NANOS) return false;
        for (UnlockReference reference : hovered) {
            if (open(reference)) return true;
        }
        return false;
    }

    private static void gather(ItemStack stack, net.minecraft.world.item.Item.TooltipContext context, TooltipFlag flag, List<Component> lines) {
        Minecraft minecraft = Minecraft.getInstance();
        LocalPlayer player = minecraft.player;
        // Search trees build tooltips for every item off-thread; only decorate what a player is looking at.
        if (player == null || stack.isEmpty() || minecraft.gui.screen() == null || !minecraft.isSameThread()) return;
        List<RestrictionRequirement> requirements = requirements(player, stack);
        if (ItemRestrictionsClientConfig.showTooltips.get()) {
            // A block- or entity-only rule matches every item in a preview; only show it where it names the item.
            var shown = requirements.stream().filter(r -> !r.contextual() || r.targeted()).toList();
            if (!shown.isEmpty()) appendDefault(minecraft, shown, lines);
        }
        var context2 = new Context(player, stack, flag, requirements, lines);
        for (Extension extension : EXTENSIONS) {
            try {
                extension.append(context2);
            } catch (RuntimeException error) {
                ItemRestrictions.API.LOGGER.warn("Restriction tooltip extension failed", error);
            }
        }
    }

    private static List<RestrictionRequirement> requirements(LocalPlayer player, ItemStack stack) {
        long time = player.level().getGameTime();
        Cache current = cache;
        if (current != null && current.gameTime == time && ItemStack.isSameItemSameComponents(current.stack, stack)) {
            return current.requirements;
        }
        List<RestrictionRequirement> requirements;
        try {
            requirements = ItemRestrictionManager.getInstance().getRequirements(player, stack);
        } catch (RuntimeException error) {
            ItemRestrictions.API.LOGGER.warn("Could not preview restrictions for {}", stack.getItem(), error);
            requirements = List.of();
        }
        cache = new Cache(stack.copy(), time, requirements);
        return requirements;
    }

    private static void appendDefault(Minecraft minecraft, List<RestrictionRequirement> requirements, List<Component> lines) {
        var types = new LinkedHashSet<RestrictionType>();
        var references = new LinkedHashSet<UnlockReference>();
        boolean contextual = false;
        for (var requirement : requirements) {
            types.addAll(requirement.restriction().getRestrictionTypes());
            references.addAll(requirement.unlocks());
            contextual |= requirement.contextual();
        }
        types.remove(RestrictionType.NONE);
        if (types.isEmpty()) return;

        lines.add(ItemRestrictions.API.translatable("tooltip.restricted", ComponentUtils.formatList(types,
                type -> ItemRestrictions.API.translatable(type.getTooltipTranslationKey()))).withStyle(ChatFormatting.RED));
        if (contextual) {
            lines.add(ItemRestrictions.API.translatable("tooltip.contextual").withStyle(ChatFormatting.DARK_GRAY));
        }
        boolean openable = false;
        for (UnlockReference reference : references) {
            lines.add(ItemRestrictions.API.translatable("tooltip.unlocked_by", reference.title()).withStyle(ChatFormatting.GOLD));
            openable |= canOpen(reference);
        }
        hovered = List.copyOf(references);
        hoveredAt = System.nanoTime();
        if (openable) {
            lines.add(ItemRestrictions.API.translatable("tooltip.open", OPEN_UNLOCK.getTranslatedKeyMessage())
                    .withStyle(ChatFormatting.DARK_GRAY));
        }

        boolean showConditions = references.isEmpty() || !ItemRestrictionsClientConfig.conditionsRequireShift.get()
                || minecraft.hasShiftDown();
        List<Component> conditions = new ArrayList<>();
        if (showConditions) {
            for (var requirement : requirements) {
                // Within one rule every condition must hold; across rules any one restricts.
                List<Component> parts = requirement.conditions().stream().map(RestrictionTooltips::describe)
                        .filter(java.util.Objects::nonNull).toList();
                if (parts.isEmpty()) continue;
                if (requirements.size() == 1) {
                    conditions.addAll(parts);
                } else {
                    Component line = ComponentUtils.formatList(parts, ItemRestrictions.API.translatable("tooltip.and"));
                    if (!conditions.contains(line)) conditions.add(line);
                }
            }
        }
        if (!conditions.isEmpty()) {
            lines.add(ItemRestrictions.API.translatable(requirements.size() == 1 ? "tooltip.while_all" : "tooltip.while_any")
                    .withStyle(ChatFormatting.GRAY));
            conditions.forEach(line -> lines.add(Component.literal(" - ").append(line).withStyle(ChatFormatting.GRAY)));
        } else if (!showConditions) {
            lines.add(ItemRestrictions.API.translatable("tooltip.hold_shift").withStyle(ChatFormatting.DARK_GRAY));
        }
    }

    /** Arc descriptions already read as the effective, inversion-aware requirement. */
    private static @Nullable Component describe(ICondition condition) {
        try {
            return condition.describe().text();
        } catch (RuntimeException error) {
            return null;
        }
    }
}
