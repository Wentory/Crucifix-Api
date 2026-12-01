# Crucifix API

A standalone Crucifix for Minecraft with a public Java API for integrations. License: MIT. Author: Wentory.

This is an unofficial fan project inspired by DOORS and is not affiliated with or endorsed by LSPLASH. DOORS and the original Crucifix concept belong to LSPLASH.

[Play DOORS on Roblox](https://www.roblox.com/games/6516141723/DOORS)

The main mod adds **one item**, `crucifix_api:crucifix`, with the original model, 100 durability, and a crafting recipe: four stripped logs, one diamond and two gold blocks. It appears in Tools & Utilities.

**No targets are enabled by default.** The API does not automatically banish Minecraft mobs, players, or blocks. It does not add Ransom, Hijack, Honey Pot, accessories, or a Curios dependency. Integrations decide what the Crucifix can affect and what happens to each target.

## Downloads and compatibility

Choose the release that matches your Minecraft version and mod loader.
All versions live on the `main` branch. Each download is labeled with its Minecraft version and mod loader.

| Minecraft | Loader | Java | Release |
| --- | --- | --- | --- |
| 1.21.1 | NeoForge 21.1.242 or later in the 21.1 series | 21 | [v1.0.0](https://github.com/Wentory/Crucifix-Api/releases/tag/v1.0.0) |

## For players

Install the main JAR on the client and server, alongside an addon that supports the target mod. Left/right clicking with the Crucifix invokes integrations; unsupported targets cause no banishment and cost no durability. Vanilla melee hits and block breaking are suppressed. Unhandled right clicks on blocks still reach normal chest/door behavior and other mods' discovery hooks.

The recipe unlocks in the recipe book when a diamond enters your inventory. It can also be viewed with a recipe viewer.

## Official integrations

| Mod | Mod version | Minecraft | Loader | Status |
| --- | --- | --- | --- | --- |
| [Ransom in Minecraft](https://github.com/Wentory/Ransom-In-Minecraft) | 1.2.2 | 1.20.1 | Forge | In development · Required dependency |
| [Ransom in Minecraft](https://github.com/Wentory/Ransom-In-Minecraft) | 1.2.2 | 1.21.1 | NeoForge | In development · Required dependency |
| [Ransom in Minecraft](https://github.com/Wentory/Ransom-In-Minecraft) | 1.2.2 | 26.2 | Fabric, NeoForge | In development · Required dependency |

Ransom 1.2.1 and earlier use their built-in Crucifix.

## Connect your mod

For a local project, put the main API JAR for your Minecraft version and loader into your addon's `libs/` directory. This example uses the NeoForge 1.21.1 release:

```groovy
dependencies {
    implementation files('libs/crucifix-api-neoforge-1.21.1-1.0.0.jar')
}
```

Alternatively, `./gradlew.bat publishToMavenLocal` publishes the mod, sources and JavaDoc as `com.wentory:crucifix-api-neoforge-1.21.1:1.0.0`. No public Maven repository is configured.

Declare the API dependency in your addon's `META-INF/neoforge.mods.toml`:

```toml
[[dependencies.your_mod_id]]
modId="crucifix_api"
type="required"
versionRange="[1.0.0,2.0.0)"
ordering="AFTER"
side="BOTH"
```

Import public types from `com.wentory.crucifix_api.api`. On NeoForge 1.21.1, register interactions during `FMLCommonSetupEvent.enqueueWork`. The [NeoForge 1.21.1 example addon](versions/neoforge-1.21.1/example-addon) demonstrates registration, manual usage, automatic defensive use and a block interaction.

### Entity integration

```java
event.enqueueWork(() -> CrucifixApi.registerEntity(
        ResourceLocation.fromNamespaceAndPath("your_mod_id", "my_entity"),
        0,
        MyEntities.MY_ENTITY.get(),
        context -> {
            var target = (LivingEntity) ((CrucifixTarget.EntityTarget) context.target()).entity();
            var capture = CrucifixBanishments.start(
                    context, target, BanishmentOptions.DEFAULT, Entity::discard);
            return capture.isPresent()
                    ? CrucifixResult.success(1, 20)
                    : CrucifixResult.resisted(0, 10);
        }));
```

`Entity::discard` is chosen explicitly by the integration. Replace it with your own cleanup, cure, teleport or release callback. The API does not decide which entities deserve removal. The completion callback is **not called** after cancellation or interrupted capture.

### Available interactions

| Entry point | Purpose |
| --- | --- |
| `CrucifixApi.registerEntity(id, priority, entityType, handler)` | Match a particular entity type, including modded entities and players. |
| `CrucifixApi.registerBlock(id, priority, block, handler)` | Match a block; obtain its block entity through the context's level and target position. |
| `CrucifixApi.register(id, priority, predicate, handler)` | Custom conditions: entity state, tags, player encounter state, dimension, held item, or use in air. |
| `CrucifixApi.tryUse(player, hand, target, trigger)` | Trigger the same checks and costs from your own server-side event, such as a monster attacking the player. |
| `CrucifixApi.tryUseInventory(player, slot, target, trigger)` | Activate an owned inventory Crucifix during a scripted encounter without changing the selected slot or moving items. Server integrations only; no client target/slot packet is accepted by the API. |
| `CrucifixApi.registeredInteractions()` | Inspect the registered interaction IDs. |
| `CrucifixBanishments.start(context, target, options, completed)` | Optional timed capture, original circle/projection/chains, particles, sound and target fade. Returns an empty `Optional` if unavailable or canceled. |
| `CrucifixBanishments.cancel(server, id)` | Stop capture and restore original entity flags. |
| `CrucifixBanishments.isActive(entity)` | Avoid duplicate encounters or special behavior during capture. |
| `CrucifixVisuals.circle(level, position, ticks, scale)` | Play a presentation-only effect for block, encounter or custom mechanics. |

Triggers: `USE_ENTITY`, `ATTACK_ENTITY`, `USE_BLOCK`, `ATTACK_BLOCK`, `USE_AIR`, `AUTOMATIC`. Filter `context.trigger()` if your rule must respond to only one trigger.

`context` contains the server player, source stack and inventory slot, associated hand, server level, target and trigger. `context.held()` distinguishes an equipped source from inventory activation. **Do not replace or move the source stack inside a handler.** Return the durability cost instead. Costs affect only that source stack; an inventory activation never replaces the selected item.

Registration IDs must be unique. Higher priority runs first. Equal priorities are ordered lexically by namespaced ID, not by mod loading order. A handler returning `PASS` allows the next matching rule to run. `SUCCESS` and `RESISTED` stop the search. Avoid broad, high-priority catch-all rules that consume another mod's interactions.

### Results and events

- `CrucifixResult.PASS`: no action, no cost and no cooldown.
- `CrucifixResult.success(durabilityCost, cooldownTicks)`: successful integration action.
- `CrucifixResult.resisted(durabilityCost, cooldownTicks)`: handled refusal/failure, with an optional cost. No built-in random failure is imposed on an integration.

Costs apply once on the server. Creative-mode durability behavior follows Minecraft. Cooldown is applied to the item type, including when the last point of durability breaks the stack. Reentrant attempts from an integration callback cannot charge or trigger the player recursively.

Listen on `NeoForge.EVENT_BUS`:

- `CrucifixUseEvent`: cancel before any integration action or API cost.
- `CrucifixUsedEvent`: observe the result after costs have been applied.
- `CrucifixBanishmentEvent.Start`: cancel an optional capture before it changes the target.
- `CrucifixBanishmentEvent.End`: observe completion or cancellation and its reason, after original AI/gravity/invulnerability/motion have been restored.

### Capture and cleanup

The example addon uses an Enderman to demonstrate resistance. A handler can call
`CrucifixBanishments.startFailure(context, target, scale)` and return a resisted result.
The failure sound starts with the capture. At tick 70 the effect turns red and
floor illumination switches off. Chains break at tick 180. At tick 190 the target
is released and the ordinary circle outro begins. Addons can listen for
`CrucifixBanishmentEvent.Phase` to drive their own animations and for
`CrucifixBanishmentEvent.End` with reason `RESISTED` to react after release.

`BanishmentOptions` sets capture duration, visual outro duration, scale, freezing, protection from damage, and whether to fade the target. Defaults are 100 capture ticks and 180 visual ticks. For a cure/release that keeps the entity visible, set `fadeTarget` to `false`.

Capture is canceled if the owner dies/leaves, either participant changes dimension, or the target dies/unloads. A pre-shutdown cleanup and saved recovery marker prevent an interrupted capture from permanently leaving a mob invulnerable or without AI after reload. Captures are not resumed after a restart and do not keep chunks loaded. Addon-specific state still belongs to the addon; use the end event to clean it up.

The standard fade supports renderers based on `LivingEntityRenderer`. Custom renderers may query the **client-only** `ClientCrucifixEffects.progress(entity, partialTick)` and apply their own presentation. Do not reference this client class from server-loaded addon classes. Other custom renderers are not universally intercepted.

Items in `crucifix_api:crucifixes` receive the same interaction routing. Add a custom Crucifix item to that item tag if your integration provides one; the API never empties, replaces or invents an inventory slot.

## Verification

`build` includes API regression checks and compilation of the separate example addon. The example JAR is not included in the main JAR. Client and dedicated-server runtime behavior still needs in-game verification.

Suggested manual checks:

1. API alone: only the Crucifix item/recipe are added; clicking a zombie, player or chest produces no banishment and costs nothing.
2. With the example addon: left/right click a zombie, then test the offhand; one capture, one durability cost, and an eventual removal.
3. With the example addon: right click a chest; its inventory is preserved and a circle plays. Crouch and use in air for a separate presentation-only action.
4. With the example addon: let a zombie attack while holding a Crucifix; the addon routes its defensive reaction through the same API.
5. During capture, leave the world, change dimension, unload the target or stop the server. Original AI/gravity/invulnerability must be restored on cancellation/reload.
6. Multiplayer: a second player and a player starting to track the target during capture should see the effect. Check the model and transparent circle with your shader/rendering mods.

## AI usage

I used AI to write the Java code. I tested the mod, directed how it should work, and made the project icon myself.

## Feedback and bug reports

Found a bug or have feedback? Join [Wentory's Workshop on Discord](https://discord.gg/EzCnhBqSNk).
