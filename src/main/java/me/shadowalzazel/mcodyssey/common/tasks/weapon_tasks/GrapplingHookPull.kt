package me.shadowalzazel.mcodyssey.common.tasks.weapon_tasks

import me.shadowalzazel.mcodyssey.util.VectorParticles
import me.shadowalzazel.mcodyssey.util.constants.EntityTags
import org.bukkit.entity.LivingEntity
import org.bukkit.entity.Player
import org.bukkit.entity.Projectile
import org.bukkit.inventory.ItemStack
import org.bukkit.scheduler.BukkitRunnable

@Suppress("UnstableApiUsage")
class GrapplingHookPull(
    private val hooker: LivingEntity,
    private val hook: Projectile,
    private val grapplingHook: ItemStack,
    private val power: Double = 0.2,
    private val maxClose: Double? = 2.0
) : BukkitRunnable(), VectorParticles {
    override fun run() {
        if (hooker.scoreboardTags.contains(EntityTags.CANCEL_GRAPPLE)) {
            cancelGrapple("Override Cancel")
            return
        }
        val hookerActive = !hooker.isDead && hooker.isTicking
        if (!hookerActive) {
            cancelGrapple("Not Active")
            return
        }
        val mainHand = hooker.equipment?.itemInMainHand
        if (mainHand != grapplingHook) {
            cancelGrapple("Not Matching Item [pull]")
            return
        }
        if (hooker is Player && hooker.isSneaking) {
            cancelGrapple("Toggle Shift")
            return
        }

        val isGrappling = hooker.scoreboardTags.contains(EntityTags.IS_GRAPPLING)
        if (isGrappling) {
            val destination = hook.location
            val origin = hooker.location
            val pullForce = power
            val pullingVector = destination.clone().subtract(origin).toVector().normalize().multiply(pullForce)
            val newVector = hooker.velocity.clone().add(pullingVector)
            hooker.velocity = newVector
            val distance = destination.distance(origin)
        } else {
            cancelGrapple("Not Grappling")
            return
        }
    }

    private fun cancelGrapple(reason: String) {
        hooker.removeScoreboardTag(EntityTags.IS_GRAPPLING)
        this.cancel()
    }

}