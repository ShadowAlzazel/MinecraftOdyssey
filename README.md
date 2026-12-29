# Minecraft Odyssey

A server-side expansion for Minecraft (Paper). Players join one server and get new weapons, enchantments, bosses, mobs, alchemy, smithing and a new dimension (the Edge) with no client mods. The client only accepts a resource pack prompt.

Wiki: https://odyssey-wiki.netlify.app/

## The three repos

Odyssey is split across three repos that ship together and share one version tag (`v1.1-26.4`, ...).

| Repo | What it holds | Installed to |
|---|---|---|
| [MinecraftOdyssey](https://github.com/ShadowAlzazel/MinecraftOdyssey) (this) | Kotlin plugin: gameplay logic, recipes, bosses, listeners | `plugins/` |
| [OdysseyDataPack](https://github.com/ShadowAlzazel/OdysseyDataPack) | Enchantments, loot tables, worldgen (Edge dimension, structures), advancements, tags | `<world>/datapacks/OdysseyDataPack` |
| [OdysseyResourcePack](https://github.com/ShadowAlzazel/OdysseyResourcePack) | Models, textures, item definitions, sounds | Served to clients by the plugin |

The plugin will not start without the datapack (it needs the `odyssey:edge` world). The resource pack URL and SHA-1 are pinned in `OdysseyAssets.kt`.

## Requirements

| | Version |
|---|---|
| Minecraft / Paper | 26.4.1 (Paper build pinned in `build.gradle.kts`) |
| Java | 25 |
| Gradle | 9.7.1 (use the committed wrapper, `./gradlew`) |
| paperweight-userdev | 2.0.0-beta.24 |

## Build

```
./gradlew build
```

In IntelliJ, set Settings > Build Tools > Gradle > "Distribution" to **Wrapper** and the Gradle JVM to Java 25.

The plugin jar lands in `build/libs/`. Check it contains `plugin.yml` with the expected `api-version`.

## Source layout

All code is under `src/main/java/me/shadowalzazel/mcodyssey/`.

| Path | Purpose |
|---|---|
| `Odyssey.kt` | Plugin entry point: startup sequence, listener and command registration |
| `OdysseyAssets.kt` | Resource pack URL + SHA-1 sent to players on join |
| `OdysseyDatapack.kt`, `OdysseyListeners.kt` | Datapack check, core join/quit/death hooks |
| `api/` | Thin wrappers over Paper/registry APIs (item components, loot tables, advancements, tags) |
| `common/alchemy` | Cauldron alchemy and brewing |
| `common/arcane` | Spells, runes, casting (in progress, deferred) |
| `common/boss` | Boss framework (`OdysseyBoss`, `BossManager`) and each boss in its own folder |
| `common/combat`, `common/effects` | Weapon combat helpers, custom status effects |
| `common/enchantments` | Enchantment logic; definitions live in the datapack |
| `common/items`, `common/smithing`, `common/trims` | Custom items, tool materials, smithing upgrades, trims |
| `common/listeners` | Bukkit event listeners, grouped by system |
| `common/mobs` | Custom and elite mob factory, spawn profiles |
| `common/recipes`, `datagen/` | Recipe unlock rules and recipe/potion-mix generation |
| `common/tasks` | Scheduled `BukkitRunnable`s used by the systems above |
| `common/world_events` | Daily world events (built, not scheduled yet) |
| `server/commands` | Player and admin commands (must also be declared in `plugin.yml`) |
| `util/` | Shared helpers: keys, attributes, tooltips, particles |

Built but not wired in yet, kept on purpose: daily world events, `common.listeners.OtherListeners`, cartographer trades, piglin hiring, `FishingListeners`.

## Adding things

- **Listener:** create an `object ... : Listener` and add it to the list in `Odyssey.onEnable`.
- **Command:** add the executor under `server/commands`, declare it in `plugin.yml`, and map it in `Odyssey.onEnable`.
- **Boss:** extend `OdysseyBoss` in `common/boss/<name>/` and `BossManager.register` it in `Odyssey.onEnable`.
- **Enchantment:** add the JSON to the datapack first, then the key to `OdysseyEnchantments` and the behaviour to a listener.
- **Item model or texture:** change the resource pack, rebuild its zip, then update the hash in `OdysseyAssets.kt`.

## Upgrading Minecraft versions

Do all three repos together on one branch name.

1. Plugin: bump `paperBuild`, `pluginApiVersion` and `version` in `build.gradle.kts`, then fix compile errors.
2. Datapack: bump `pack.mcmeta` and `spyglass.json`, migrate changed formats, validate with Spyglass (zero errors).
3. Resource pack: bump `pack.mcmeta`, run `python build_pack.py <version>`, copy the SHA-1 into `OdysseyAssets.kt` and point the URL at the new tag.
4. Merge all three, then create the `v<plugin>-<mc>` GitHub release in each repo. The pack URL only resolves once that tag exists.
