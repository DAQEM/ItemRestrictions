# Integrating with Item Restrictions

This guide is for mods that read restrictions or explain them to players, such as a quest mod that shows "unlocked by quest X". Item Restrictions has no dependency on any such mod. Integrations register themselves through the hooks below, so they stay optional on both sides.

All classes are in `com.daqem.itemrestrictions`. Everything under `data` is safe on a dedicated server. Everything under `client` is client-only.

## Loading rules

- A rule with a condition type that Arc does not know is disabled as a whole. This includes unknown types nested inside `arc:or` or `arc:and`. The log names the rule and the condition. The other rules stay active. A missing integration therefore never turns a "locked until" rule into "locked for everyone".
- A rule with `"conditions": []` applies to every item, exactly as before. Only a condition that is present and unknown disables a rule.
- A condition that throws while it is checked disables its rule until the next reload, with a warning. The guarded action goes ahead. `ItemRestriction.hasFailed()` reports it.
- Each synced rule is length-prefixed. A client that cannot read one, for example because a condition type exists only on the server, drops it with a warning and keeps the rest. The server still enforces it.
- `"client_side": false` rules are enforced on the server only. They are never sent to clients.

## Queries

`ItemRestrictionManager.getInstance()` holds one immutable snapshot per reload. Rules are indexed by item and by item tag, using the live tags of the holder, so tag reloads apply immediately. Rules whose first item selector is inverted, nested in a group, or an equipment check stay in an ordered fallback list and are always evaluated.

| Method | Side | Use |
|---|---|---|
| `getApplicableRestrictions(ActionData)` | both | Rules that block this action, with all event data (block, entity, recipe). Ignores presentation visibility on the server. |
| `evaluate(ActionData)` | both | The merged `RestrictionResult` for an action. Does not change any rule. |
| `getCandidates(ItemStack)` | both | Index candidates in load order. A candidate is not a match: always evaluate it. |
| `getRequirements(Player, ItemStack)` | both | Visible rules that block this item for this player now, as `RestrictionRequirement`s. |
| `getUnlocks(Player, ItemStack)` | both | The distinct `UnlockReference`s of those requirements. |
| `getRestrictionsUnlockedBy(Player, kind, id)` | both | Visible rules lifted by a reference: "what does this quest unlock". |
| `ItemRestriction.getTargets(RegistryAccess)` | both | The items a rule names through its item and tag selectors, with tags expanded. |
| `getVisibleRestrictions(Player)` | both | All rules this player may see, locked or not. |
| `syncTo(ServerPlayer)` | server | Re-sends the visible rules after a player's visibility changed. |

`getRequirements` previews with the item, the player and the world only. It uses Arc's `ConditionEvaluator`, so it never dispatches actions or consumes progress such as distance. Each `RestrictionRequirement` has:

- `conditions` and `checks`: the rule's non-selector conditions and their diagnostic results, in the same order. Breaking any one lifts this rule. Other rules may still block the item.
- `contextual`: a condition needs block, entity or recipe data the preview does not have. The rule blocks the item only in some situations.
- `targeted`: the rule names this item through a top-level selector. A contextual rule that is not targeted, for example "cannot break furnaces", matches every item in a preview. The built-in tooltip hides it.
- `unlocks`: references supplied by providers.

On the client, results cover only the rules the server sent, and are only as accurate as each condition's client-side evaluation. For example, `arc:has_advancement` and the current `questlines:quest_completed` are always false on the client, so a completed quest would still show as locked in tooltips. An integration whose state lives on the server should sync that state and evaluate its conditions from it.

## Unlock providers

A provider maps one Arc condition type to visibility and to a reference that players can follow. Register it from common initialisation, so it runs on both physical sides, before players join:

```java
// QuestlinesArc.QUEST_COMPLETED is questlines:quest_completed. canSee and title stand for
// Questlines' own visibility and naming rules.
RestrictionUnlocks.register(QuestlinesArc.QUEST_COMPLETED.getIdentifier(),
        // Visibility: deny anything the player must not learn about yet.
        (player, condition) -> canSee(player, ((QuestCompletedCondition) condition).questId()),
        // Reference: only when fulfilling it lifts the rule. An inverted completion check means
        // "restricted while not completed".
        (player, condition) -> {
            var quest = ((QuestCompletedCondition) condition).questId();
            return condition.isInverted()
                    ? Optional.of(new UnlockReference(Identifier.parse("questlines:quest"), quest, title(player, quest)))
                    : Optional.empty();
        });
```

Hidden information is protected as follows:

- When a provider denies visibility for any condition of a rule, including inside an AND or OR group, the server leaves the whole rule out of that player's sync, and out of `getRequirements` and the other presentation queries. Enforcement on the server is unchanged.
- Conditions in the `questlines` namespace are hidden when no provider is registered for their type. Without Questlines, such rules do not load at all.
- A provider that throws hides the rule, or skips the reference, and logs a warning.
- After a player's visibility changes, for example when a secret quest is revealed, call `ItemRestrictionManager.getInstance().syncTo(player)` on the server thread. Sync also runs on join and after `/reload`.

On the client the provider receives the local player. A client only ever holds rules the server allowed, so its visibility check may simply trust that, as the test mod does.

## Tooltips and opening references

`client.RestrictionTooltips` adds lines to the tooltip of every item that has visible requirements: the restricted actions, "only in some situations" for contextual rules, each reference title, and the rule's conditions. The conditions are shown only while Shift is held when a reference exists. Players can turn the lines off in `config/itemrestrictions/item-restrictions-client.yaml`.

```java
// Client initialisation only.
RestrictionTooltips.registerOpener(Identifier.parse("questlines:quest"),
        reference -> QuestBookScreen.open(reference.id()));

RestrictionTooltips.registerExtension(context -> {
    if (context.restricted()) context.lines().add(Component.literal("..."));
});
```

Tooltips cannot be clicked. Instead, while a tooltip shows a reference with a registered opener, it says "Press O to open". The key mapping `key.itemrestrictions.open_unlock` (default `O`, in the Inventory category) calls the opener in any screen that shows item tooltips. Extensions run on the render thread after the built-in lines, for every item, restricted or not. They may change `context.lines()`. Keep them cheap: tooltips are rebuilt every frame, although requirement previews are cached per item and tick.

The test mod (`testmod-common`, `TestUnlocks` and `TestModClient`) is a complete working example. It uses an XP-level condition in place of a quest condition.
