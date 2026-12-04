package me.shadowalzazel.mcodyssey.common.arcane.util

import org.bukkit.FluidCollisionMode
import org.bukkit.Location
import org.bukkit.entity.Entity
import org.bukkit.entity.Player
import org.bukkit.entity.Projectile
import org.bukkit.scheduler.BukkitRunnable
import org.bukkit.util.Vector

@Deprecated("Outdated API", level=DeprecationLevel.WARNING)
class MagicMissileLauncher (
    private val initialVelocity: Vector,
    private val projectile: Projectile,
    private val maxDurationInTicks: Int,
    private val trackingDelayInTicks: Int,
    private val guided: Boolean,
    private val period: Int,
    private val target: Location,
    private val targetEntity: Entity? = null
) : BukkitRunnable()
{
    private var counter = 0

    override fun run() {
        counter += 1
        if (counter > maxDurationInTicks.div(period)) {
            projectile.remove()
            this.cancel()
            return
        }
        if (projectile.isDead) {
            projectile.remove()
            this.cancel()
            return
        }
        if (counter > trackingDelayInTicks.div(period)) {
            val destination = if (guided) {
                getGuidedLocation() ?: target
            } else {
                targetEntity?.location ?: target
            }
            val origin = projectile.location
            val velocity = destination.clone().subtract(origin).toVector().normalize().multiply(initialVelocity.length())
            projectile.velocity = velocity
        }
    }

    private fun getGuidedLocation(): Location? {
        val launcher = projectile.shooter ?: return null
        if (launcher !is Player) return null
        val reach = 48.0
        val result = launcher.rayTraceBlocks(reach, FluidCollisionMode.NEVER) ?: return null
        val location = result.hitPosition.toLocation(launcher.world)
        return location
    }


}