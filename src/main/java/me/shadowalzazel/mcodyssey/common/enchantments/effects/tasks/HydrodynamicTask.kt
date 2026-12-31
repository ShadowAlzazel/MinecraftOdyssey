package me.shadowalzazel.mcodyssey.common.enchantments.effects.tasks

import org.bukkit.entity.AbstractArrow
import org.bukkit.scheduler.BukkitRunnable

class HydrodynamicTask(
    private val arrow: AbstractArrow,
    level: Int
) : BukkitRunnable()
{
    // Vanilla arrows keep 60% of their speed each tick in water and 99% in air
    private val dragCompensation = minOf(VANILLA_WATER_SPEED_KEPT + (0.13 * level), AIR_SPEED_KEPT) / VANILLA_WATER_SPEED_KEPT
    private var lastArrowTick = arrow.ticksLived
    private var wasInWater = false

    override fun run() {
        if (!arrow.isValid || arrow.isInBlock) {
            this.cancel()
            return
        }
        // Arrows in unloaded or frozen chunks don't tick, so they have no drag to make up for
        if (arrow.ticksLived == lastArrowTick) return
        lastArrowTick = arrow.ticksLived
        // The drag of a tick depends on whether the arrow ended the tick before in water
        if (wasInWater) arrow.velocity = arrow.velocity.multiply(dragCompensation)
        wasInWater = arrow.isInWater
    }

    private companion object {
        const val VANILLA_WATER_SPEED_KEPT = 0.6
        const val AIR_SPEED_KEPT = 0.99
    }
}
