package me.shadowalzazel.mcodyssey.common.effects.tasks

import me.shadowalzazel.mcodyssey.util.VectorParticles
import org.bukkit.Color
import org.bukkit.Particle
import org.bukkit.entity.LivingEntity
import org.bukkit.potion.PotionEffect
import org.bukkit.scheduler.BukkitRunnable

class AuraPotionEffect(
    private val entity: LivingEntity,
    private val effects: List<PotionEffect>,
    private val maxCount: Int,
    private val color: Color,
) : BukkitRunnable(), VectorParticles {
    private var pulses = 0

    override fun run() {
        if (entity.isDead || !entity.isValid) {
            cancel()
            return
        }

        for (target in entity.getNearbyEntities(3.0, 3.0, 3.0).filterIsInstance<LivingEntity>()) {
            target.world.spawnParticle(Particle.ENTITY_EFFECT, target.location, 15, 0.03, 0.1, 0.03, color)
            target.addPotionEffects(effects)
        }
        spawnLineParticles(Particle.ENTITY_EFFECT, entity.location, entity.location.clone().add(0.0, 3.0, 0.0), 40, color)
        if (++pulses >= maxCount) cancel()
    }
}
