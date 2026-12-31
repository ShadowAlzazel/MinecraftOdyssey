package me.shadowalzazel.mcodyssey.common.mobs

import net.kyori.adventure.text.Component
import org.bukkit.Location
import org.bukkit.World
import org.bukkit.entity.EntityType
import org.bukkit.entity.LivingEntity
import org.bukkit.event.entity.CreatureSpawnEvent.SpawnReason
import org.bukkit.inventory.ItemStack

internal class WeaponNode(val create: () -> ItemStack)

internal class GearNode(
    val weapon: WeaponNode? = null,
    private val equip: (LivingEntity, ItemStack?) -> Component?,
) {
    fun applyTo(mob: LivingEntity): Component? = equip(mob, weapon?.create())
}

internal fun gearNode(weapon: WeaponNode? = null, equip: (LivingEntity, ItemStack?) -> Unit) =
    GearNode(weapon) { mob, item ->
        equip(mob, item)
        null
    }

internal data class EntityNode(
    val type: EntityType? = null,
    val prepare: (LivingEntity) -> Unit = {},
    val afterGear: (LivingEntity, Component?) -> Unit = { _, _ -> },
    val stats: StatProfile = StatProfile.EMPTY,
    val finish: (LivingEntity) -> Unit = {},
)

internal data class MobDefinition(val entity: EntityNode, val gear: GearNode? = null) {
    fun withEntityType(type: EntityType, prepare: (LivingEntity) -> Unit = {}): MobDefinition =
        copy(entity = entity.copy(type = type, prepare = { mob ->
            prepare(mob)
            entity.prepare(mob)
        }))

    fun resolve() = MobVector(listOf(this))
}

internal class MobVector(val layers: List<MobDefinition>) {
    val type: EntityType? = layers.firstNotNullOfOrNull { it.entity.type }

    fun then(next: MobVector): MobVector {
        require(type == null || next.type == null || type == next.type) { "A mob vector needs one entity type" }
        return MobVector(layers + next.layers)
    }

    fun applyTo(mob: LivingEntity) {
        require(type == null || mob.type == type) { "Mob type does not match its definition" }
        layers.forEach { (entity, gear) ->
            entity.prepare(mob)
            val gearName = gear?.applyTo(mob)
            entity.afterGear(mob, gearName)
            entity.stats.applyTo(mob)
            entity.finish(mob)
        }
    }

    fun createEntity(world: World, location: Location, reason: SpawnReason = SpawnReason.CUSTOM): LivingEntity =
        world.spawnEntity(location, requireNotNull(type), reason) as LivingEntity

    fun spawn(
        world: World,
        location: Location,
        reason: SpawnReason = SpawnReason.CUSTOM,
        beforeSpawn: ((LivingEntity) -> Unit)? = null,
    ): LivingEntity {
        val mob = if (beforeSpawn == null) {
            createEntity(world, location, reason)
        } else {
            world.spawnEntity(location, requireNotNull(type), reason) { beforeSpawn(it as LivingEntity) } as LivingEntity
        }
        applyTo(mob)
        return mob
    }
}
