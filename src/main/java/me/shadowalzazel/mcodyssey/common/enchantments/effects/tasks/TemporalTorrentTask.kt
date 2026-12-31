package me.shadowalzazel.mcodyssey.common.enchantments.effects.tasks

import me.shadowalzazel.mcodyssey.util.constants.EntityTags
import org.bukkit.entity.Projectile
import org.bukkit.scheduler.BukkitRunnable
import org.bukkit.util.Vector

class TemporalTorrentTask (
    private val level: Int,
    private val initialVelocity: Vector,
    private val projectile: Projectile
) : BukkitRunnable()
{
    private var counter = 0

    override fun run() {
        counter += 1
        if (!projectile.scoreboardTags.contains(EntityTags.TEMPORAL_ARROW)) return
        if (projectile.isDead) this.cancel()

        if (counter > level) {
            val newSpeed = initialVelocity.clone().length() * (1.0 + (0.1 * level))
            projectile.velocity = projectile.velocity.multiply(newSpeed)
            this.cancel()
        }
    }
}
