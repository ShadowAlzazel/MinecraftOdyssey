package me.shadowalzazel.mcodyssey.common.enchantments.effects.tasks

import me.shadowalzazel.mcodyssey.util.constants.EffectTags
import me.shadowalzazel.mcodyssey.util.constants.EntityTags
import org.bukkit.Particle
import org.bukkit.entity.Entity
import org.bukkit.entity.LivingEntity
import org.bukkit.scheduler.BukkitRunnable

class GravitySingularityTask (
    private val entity: Entity,
    private val attacker: LivingEntity,
    private val modifier: Int,
    private val maxCount: Int) : BukkitRunnable()
{
    private var timer = System.currentTimeMillis()
    private var counter = 0
    private var singularityLocation = entity.location.clone()

    override fun run() {
        entity.also { singularity ->
            counter += 1
            if (EffectTags.GRAVITY_WELLED !in singularity.scoreboardTags) { this.cancel() }
            val movableSingularity = isMovingSingularity(singularity)
            if (movableSingularity) {
                singularityLocation = singularity.location.clone()
            }
            with(singularity.world) {
                val someLocation = singularityLocation.clone().add(0.0, 0.25, 0.0)
                spawnParticle(Particle.END_ROD, someLocation, 15, 0.5, 0.5, 0.5)
                spawnParticle(Particle.CRIT, someLocation, 45, 0.5, 0.40, 0.5)
                spawnParticle(Particle.PORTAL, someLocation, 55, 0.5, 0.4, 0.5)
                spawnParticle(Particle.SONIC_BOOM, someLocation, 2, 0.0, 0.0, 0.0)
            }
            singularity.location.getNearbyLivingEntities(3.25)
                .filter { it != attacker && !isMovingSingularity(it)
                }
                .forEach {
                it.teleport(singularityLocation.clone().add((-3..3).random() * 0.08, 0.1, (-3..3).random() * 0.08))
                it.damage(0.5 * modifier)
                }
            val timeElapsed = System.currentTimeMillis() - timer
            val isDead = singularity.isDead
            if (counter > maxCount || isDead || timeElapsed > (maxCount / 2) * 1000) {
                if (!singularity.isDead) { singularity.scoreboardTags.remove(EffectTags.GRAVITY_WELLED) }
                this.cancel()
            }
        }
    }


    private fun isMovingSingularity(target: Entity) : Boolean {
        if (target.scoreboardTags.contains(EntityTags.FALLING_SINGULARITY)) return true
        if (target.scoreboardTags.contains(EntityTags.MOVING_SINGULARITY)) return true
        return false
    }

}
