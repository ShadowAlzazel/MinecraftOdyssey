package me.shadowalzazel.mcodyssey.common.mobs.base

import me.shadowalzazel.mcodyssey.common.mobs.EntityNode
import me.shadowalzazel.mcodyssey.common.mobs.GearNode
import me.shadowalzazel.mcodyssey.common.mobs.MobDefinition
import me.shadowalzazel.mcodyssey.common.mobs.StatProfile
import me.shadowalzazel.mcodyssey.util.constants.EntityTags
import net.kyori.adventure.text.Component
import net.kyori.adventure.text.format.TextColor
import org.bukkit.Location
import org.bukkit.World
import org.bukkit.entity.Entity
import org.bukkit.entity.EntityType
import org.bukkit.entity.LivingEntity

internal abstract class OdysseyMob(
    protected val displayName: String,
    tagName: String,
    type: EntityType,
    stats: StatProfile = StatProfile.EMPTY,
) {
    private val entity = EntityNode(type = type, prepare = { mob ->
        mob.addScoreboardTag(EntityTags.ODYSSEY_MOB)
        mob.addScoreboardTag("odyssey.$tagName")
        mob.customName(Component.text(displayName, TextColor.color(255, 170, 75)))
        mob.isCustomNameVisible = true
    }, stats = stats)

    protected fun spawnBase(
        world: World,
        location: Location,
        gear: GearNode? = null,
        finish: (LivingEntity) -> Unit = {},
    ): LivingEntity = MobDefinition(entity.copy(finish = finish), gear).resolve().spawn(world, location)

    abstract fun spawn(world: World, location: Location): Entity
}
