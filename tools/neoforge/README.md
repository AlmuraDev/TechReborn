# Tech Reborn on NeoForge (branch `26.3-neoforge`)

Upstream Tech Reborn and Reborn Core are Fabric only. This branch ports both to NeoForge 26.3 (26.3.0.83, JDK 25)
for Almura 4.0, keeping upstream's code layout so upstream changes can still be merged.

## Building

```
./gradlew build -x test
```

- `build/libs/techreborn-neoforge-26.3-<version>.jar` is the one to install: it contains Reborn Core (jar-in-jar).
- `RebornCore/build/libs/reborncore-neoforge-26.3-<version>.jar` is Reborn Core on its own.

## What changed from upstream

- **Build**: ModDevGradle instead of Loom. Upstream's split source sets stay: `src/main` (both sides) and `src/client`
  (client only, compiled against main, packed into the same jar). `neoforge.mods.toml` replaces `fabric.mod.json`.
  The access widener became `RebornCore/src/main/resources/META-INF/accesstransformer.cfg` (shared by both mods).
- **Resources**: upstream generates recipes, models, loot tables and tags with Fabric datagen at build time. That output
  is committed here in `src/main/generated`, converted by `tools/neoforge/convert_datagen.py` (load conditions, custom
  ingredients and biome modifiers). The `src/datagen` and `src/gametest` source sets aren't built.
  To refresh after an upstream merge, see the top of `convert_datagen.py`.
- **Energy**: Team Reborn Energy is vendored in Reborn Core (`team.reborn.energy`, MIT) and rebuilt on NeoForge's
  transactions. Tech Reborn's energy is exposed as NeoForge `Capabilities.Energy` (block and item), one to one.
  NeoForge handlers move at most `Integer.MAX_VALUE` per call.
- **Items and fluids**: Fabric's transfer API became NeoForge's (`ResourceHandler`, `ItemResource`, `FluidResource`,
  `ItemAccess`). Machines expose their inventory and tank as NeoForge capabilities (Fabric did that automatically).
  Fluid amounts stay in Fabric's droplets inside Tech Reborn (`FluidValue`, 81 per millibucket) so recipes and saved
  tanks keep their values; NeoForge handlers see whole millibuckets. Every Reborn Core fluid gets a NeoForge `FluidType`.
- **Registration**: Tech Reborn still registers everything in one go, now inside NeoForge's block `RegisterEvent`
  (every registry is open during the register events). Classes that create blocks or items must not be loaded before.
- **Events and networking**: Fabric callbacks became NeoForge events; payloads are registered in
  `RegisterPayloadHandlersEvent` (client handlers in `RegisterClientPayloadHandlersEvent`). Ore depths are sent when a
  player joins instead of in Fabric's configuration phase. Reborn Core's own callbacks use a small `reborncore.common.event`.
- **Client**: entry points are `@Mod(dist = Dist.CLIENT)` classes; renderers, screens, key mappings, item model types,
  fluid models, GUI layers, picture-in-picture renderers and the block outline use NeoForge's events.
- **Loot**: vanilla loot tables are changed in `LootTableLoadEvent`; adding entries to existing pools needs the access
  transformer (`LootTable.pools`, `LootPool.entries`).
- **Compat**: JEI is ported (`@JeiPlugin`, recipes from `RecipesReceivedEvent`). REI isn't used on NeoForge and is left
  out of the build (`techreborn/compat/rei`, `techreborn/client/compat/rei`).

## Not done or not checked yet

- Nothing has been run in game yet (client or server).
- Upstream's own TODOs are unchanged (villager trades in `TRVillager`, render layer notes in `TechRebornClient`).
- Spotless (upstream's formatting) is kept but doesn't fail the build: run `./gradlew spotlessApply` by hand.
