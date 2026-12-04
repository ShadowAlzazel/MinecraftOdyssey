package me.shadowalzazel.mcodyssey.common.arcane.util

import org.bukkit.Particle
import org.bukkit.entity.Projectile
import org.bukkit.scheduler.BukkitRunnable
import kotlin.random.Random

@Deprecated("Outdated API", level=DeprecationLevel.WARNING)
class ArcaneBallTimer(
    private val magicBall: Projectile,
    private val particle: Particle
) : BukkitRunnable() {

    private val maxTicksAlive = 20 * 20
    private var counter = 0

    override fun run() {
        if (magicBall.isDead || counter >= maxTicksAlive) {
            magicBall.remove()
            this.cancel()
            return
        }
        val jitter: (Double) -> Double = { original ->
            original + Random.nextDouble(-0.03, 0.03)
        }

        repeat(5) {
            val particleLocation = magicBall.location.clone().add(jitter(0.0), jitter(0.0), jitter(0.0))
            magicBall.world.spawnParticle(particle, particleLocation, 1, 0.0, 0.0, 0.0)
        }
        counter++
    }

}