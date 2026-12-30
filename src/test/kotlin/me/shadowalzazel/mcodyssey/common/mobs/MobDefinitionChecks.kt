package me.shadowalzazel.mcodyssey.common.mobs

import me.shadowalzazel.mcodyssey.util.constants.EntityTags
import org.bukkit.entity.EntityType
import org.bukkit.entity.LivingEntity
import org.junit.Test
import java.lang.reflect.Proxy

class MobDefinitionChecks {
    @Test
    fun entityAndOptionalGearResolveWithoutRollingAWeapon() {
        val weapon = WeaponNode { error("Resolution must not roll items") }
        val gear = GearNode(weapon) { _, _ -> error("Resolution must not equip anything") }
        val entity = EntityNode(type = EntityType.SKELETON)
        val equipped = MobDefinition(entity, gear).resolve()
        check(equipped.type == EntityType.SKELETON)
        check(equipped.layers.single().gear?.weapon === weapon)
        check(MobDefinition(entity).resolve().layers.none { it.gear != null })
    }

    @Test
    fun sunkenLibrarySelectsGearOnlyForTheGuard() {
        val library = SpawnProfiles.SUNKEN_LIBRARY
        fun selected(type: EntityType, vararg tags: String) =
            library.select(type, tags.toSet()).map { it.id }

        check(selected(EntityType.SKELETON) == listOf("sunken_guard"))
        check(selected(EntityType.WITHER_SKELETON) == listOf("sunken_guard"))
        check(selected(EntityType.CREAKING) == listOf("creaking"))
        check(selected(EntityType.SPIDER, EntityTags.GIANT) == listOf("giant_spider"))
        check(selected(EntityType.CAVE_SPIDER, EntityTags.GIANT) == listOf("giant_spider"))
        check(selected(EntityType.SPIDER).isEmpty())
        check(selected(EntityType.ZOMBIE).isEmpty())
        check(library.resolve(EntityType.WITHER_SKELETON, emptySet()).layers.count { it.gear != null } == 1)
        check(library.resolve(EntityType.CREAKING, emptySet()).layers.none { it.gear != null })
        check(library.resolve(EntityType.SPIDER, setOf(EntityTags.GIANT)).layers.none { it.gear != null })
        check(library.resolve(EntityType.ZOMBIE, emptySet()).layers.none { it.gear != null })
    }

    @Test
    fun shadowChambersKeepsIntentionalArchetypeOrder() {
        check(SpawnProfiles.SHADOW_CHAMBERS.select(EntityType.SKELETON, setOf(EntityTags.TRIAL_ELITE, EntityTags.GIANT))
            .map { it.id } == listOf("trial_elite_shiny", "giant"))
    }

    @Test
    fun vectorAppliesEntityAndGearInOrderBeforeTheStructureBaseline() {
        val mob = Proxy.newProxyInstance(
            LivingEntity::class.java.classLoader, arrayOf(LivingEntity::class.java),
        ) { _, method, _ -> error("Unexpected Paper API call: " + method.name) } as LivingEntity
        val order = mutableListOf<String>()
        val entity = EntityNode(
            prepare = { order += "entity" },
            stats = statProfile { custom { order += "stats" } },
        )
        val gear = gearNode { _, _ -> order += "gear" }
        val baseline = MobDefinition(EntityNode(prepare = { order += "structure" })).resolve()

        MobDefinition(entity, gear).resolve().then(baseline).applyTo(mob)
        check(order == listOf("entity", "gear", "stats", "structure"))

        order.clear()
        MobDefinition(entity).resolve().then(baseline).applyTo(mob)
        check(order == listOf("entity", "stats", "structure"))
    }

    @Test
    fun structureSpawnAppliesItsArchetypeOnce() {
        var applications = 0
        val profile = StructureSpawnProfile("test", fallback = MobArchetype(
            id = "fallback",
            predicate = { _, tags -> tags.isEmpty() },
            definition = MobDefinition(EntityNode(prepare = { applications++ })),
        ))
        val tags = mutableSetOf<String>()
        val mob = Proxy.newProxyInstance(
            LivingEntity::class.java.classLoader, arrayOf(LivingEntity::class.java),
        ) { _, method, args ->
            when (method.name) {
                "getType" -> EntityType.SKELETON
                "getScoreboardTags" -> tags
                "addScoreboardTag" -> tags.add(args.single() as String)
                else -> error("Unexpected Paper API call: " + method.name)
            }
        } as LivingEntity

        profile.applyTo(mob)
        profile.applyTo(mob)
        check(applications == 1)
        check(EntityTags.SPAWN_HANDLED in tags)
    }
}
