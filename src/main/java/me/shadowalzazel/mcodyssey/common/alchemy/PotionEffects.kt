@file:Suppress("UnstableApiUsage")

package me.shadowalzazel.mcodyssey.common.alchemy

import io.papermc.paper.datacomponent.item.PotionContents
import org.bukkit.potion.PotionEffect

internal fun PotionContents.effects(): List<PotionEffect> = potion()?.potionEffects.orEmpty() + customEffects()

internal fun PotionEffect.rebuiltForBrew(durationScale: Double, amplifierDelta: Int = 0): PotionEffect {
    val scaledDuration = if (isInfinite || type.isInstant) duration
        else (duration * durationScale).toInt().coerceAtLeast(1)
    return PotionEffect(
        type, scaledDuration, (amplifier + amplifierDelta).coerceAtMost(255),
        isAmbient, hasParticles(), hasIcon(),
    )
}
