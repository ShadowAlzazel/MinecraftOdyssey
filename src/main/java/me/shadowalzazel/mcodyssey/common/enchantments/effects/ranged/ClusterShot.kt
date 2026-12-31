package me.shadowalzazel.mcodyssey.common.enchantments.effects.ranged

import me.shadowalzazel.mcodyssey.util.constants.EntityTags
import me.shadowalzazel.mcodyssey.util.constants.EntityTags.getIntTag
import me.shadowalzazel.mcodyssey.util.constants.EntityTags.removeTag
import me.shadowalzazel.mcodyssey.util.constants.EntityTags.setIntTag
import org.bukkit.entity.AbstractArrow
import org.bukkit.entity.Arrow
import org.bukkit.entity.Entity
import org.bukkit.entity.LivingEntity
import org.bukkit.entity.SpectralArrow
import org.bukkit.util.Vector
import kotlin.math.cos
import kotlin.math.sin

internal object ClusterShot {
    fun arm(projectile: Entity, level: Int) {
        if (projectile !is Arrow && projectile !is SpectralArrow) return
        if (EntityTags.REPLICATED_ARROW in projectile.scoreboardTags) return
        projectile.addScoreboardTag(EntityTags.CLUSTER_SHOT_ARROW)
        projectile.setIntTag(EntityTags.CLUSTER_SHOT_MODIFIER, level)
    }

    fun burst(projectile: AbstractArrow, target: LivingEntity) {
        if (projectile !is Arrow && projectile !is SpectralArrow) return
        if (!projectile.removeScoreboardTag(EntityTags.CLUSTER_SHOT_ARROW)) return
        val level = projectile.getIntTag(EntityTags.CLUSTER_SHOT_MODIFIER) ?: return
        projectile.removeTag(EntityTags.CLUSTER_SHOT_MODIFIER)
        val origin = target.eyeLocation.add(0.0, 0.5, 0.0)
        for (velocity in velocities(level)) {
            when (projectile) {
                is Arrow -> origin.world.spawn(origin, Arrow::class.java) { fragment ->
                    initialize(fragment, projectile, velocity)
                }
                is SpectralArrow -> origin.world.spawn(origin, SpectralArrow::class.java) { fragment ->
                    initialize(fragment, projectile, velocity)
                    fragment.glowingTicks = projectile.glowingTicks
                }
            }
        }
    }

    private fun initialize(fragment: AbstractArrow, source: AbstractArrow, velocity: Vector) {
        fragment.addScoreboardTag(EntityTags.REPLICATED_ARROW)
        fragment.itemStack = source.itemStack.asOne()
        fragment.shooter = source.shooter
        fragment.setHasLeftShooter(false)
        fragment.velocity = velocity
        fragment.fireTicks = source.fireTicks
        fragment.setGravity(source.hasGravity())
        fragment.pickupStatus = AbstractArrow.PickupStatus.DISALLOWED
        fragment.isPersistent = false
    }

    fun velocities(level: Int): List<Vector> {
        val count = level.coerceAtLeast(0) * 4
        return List(count) { index ->
            val angle = 2 * Math.PI * index / count
            Vector(cos(angle), 0.02, sin(angle)).normalize().multiply(1.77)
        }
    }
}
