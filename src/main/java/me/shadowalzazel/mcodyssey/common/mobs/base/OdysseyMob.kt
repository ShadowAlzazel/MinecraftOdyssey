package me.shadowalzazel.mcodyssey.common.mobs.base

import me.shadowalzazel.mcodyssey.common.mobs.MobEliteMaker
import me.shadowalzazel.mcodyssey.common.mobs.StatProfile
import me.shadowalzazel.mcodyssey.util.constants.AttributeTags
import me.shadowalzazel.mcodyssey.util.constants.EntityTags
import net.kyori.adventure.text.Component
import net.kyori.adventure.text.format.TextColor
import org.bukkit.Location
import org.bukkit.World
import org.bukkit.entity.Entity
import org.bukkit.entity.EntityType
import org.bukkit.entity.LivingEntity

abstract class OdysseyMob(
    protected val displayName: String,
    protected val tagName: String,
    protected val type: EntityType,
    protected val stats: StatProfile = StatProfile.EMPTY,
) : MobEliteMaker {
    protected fun spawnBase(world: World, location: Location): Entity {
        return world.spawnEntity(location, type).apply {
            addScoreboardTag(EntityTags.ODYSSEY_MOB)
            addScoreboardTag("odyssey.$tagName")
            if (this is LivingEntity) {
                customName(Component.text(displayName, TextColor.color(255, 170, 75)))
                isCustomNameVisible = true
                stats.applyTo(this)
            }
        }
    }

    abstract fun spawn(world: World, location: Location): Entity
}