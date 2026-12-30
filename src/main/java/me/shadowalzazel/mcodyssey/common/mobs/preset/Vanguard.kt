package me.shadowalzazel.mcodyssey.common.mobs.preset

import me.shadowalzazel.mcodyssey.common.mobs.EntityNode
import me.shadowalzazel.mcodyssey.common.mobs.MobArchetypes
import me.shadowalzazel.mcodyssey.common.mobs.MobDefinition
import me.shadowalzazel.mcodyssey.common.mobs.MobEquipment
import me.shadowalzazel.mcodyssey.util.constants.EntityTags
import net.kyori.adventure.text.Component
import org.bukkit.Location
import org.bukkit.World
import org.bukkit.entity.EntityType
import org.bukkit.entity.Skeleton
import org.bukkit.entity.SkeletonHorse

object Vanguard {

    private val vanguard = MobArchetypes.VANGUARD.definition.withEntityType(EntityType.SKELETON) { mob ->
        mob.addScoreboardTag(EntityTags.VANGUARD)
    }
    private val knightDefinition = vanguard.copy(
        entity = vanguard.entity.copy(finish = { mob -> mob.customName(Component.text("Vanguard Knight")) }),
    )

    fun spawn(world: World, location: Location): Skeleton =
        vanguard.resolve().spawn(world, location) as Skeleton

    fun spawnKnight(world: World, location: Location): Pair<Skeleton, SkeletonHorse> {
        val knight = knightDefinition.resolve().spawn(world, location) as Skeleton
        val mount = MobDefinition(EntityNode(type = EntityType.SKELETON_HORSE, finish = { mob ->
            val horse = mob as SkeletonHorse
            horse.isTamed = false
            horse.addPassenger(knight)
            MobEquipment.setHealthAttribute(horse, 100.0)
            MobEquipment.addSpeedAttribute(horse, 0.13)
            MobEquipment.addStepAttribute(horse, 2.5)
            horse.heal(100.0)
        })).resolve().spawn(world, location) as SkeletonHorse
        return knight to mount
    }
}
