# Plugin anatomy

- The main plugin entry is `Odyssey.kt`. The commands in `server/commands` and event listeners in `common/listeners` connect gameplay to Paper.
- `common/mobs/MobDefinition.kt` defines the mob vector. An entity node supplies the type and traits. An optional gear node equips the mob and may draw on a weapon node. A vector applies these in order. A mob with no gear node keeps its native equipment.
- `common/mobs/SpawnProfiles.kt` and `MobArchetypes.kt` define structure selection, including which modifiers stack and which fallback applies. `NaturalElites.kt` handles natural elite rolls. `SpawningHelpers.kt` supplies the structure and rally clone definitions.
- `common/mobs/OdysseyMobs.kt` maps command IDs to named mobs. Named mob files describe special behavior such as mounts and scheduled effects. `EquipmentPresets.kt` supplies equipment rolls, and `MobEquipment.kt` builds and applies the resulting gear.

Paths above are relative to `src/main/java/me/shadowalzazel/mcodyssey`. Run `./gradlew check` or `gradlew.bat check` for the plugin checks, including mob selection and vector application order.

See [Developer architecture](DEVELOPMENT.md) for the mob and tome definition flow and [Summoning mobs for testing](ADMIN-SUMMON-MOB.md) for operator examples.
