@file:Suppress("UnstableApiUsage", "DEPRECATION")

package me.shadowalzazel.mcodyssey.common.enchantments.effects.melee

import me.shadowalzazel.mcodyssey.Odyssey
import me.shadowalzazel.mcodyssey.common.enchantments.registry.EnchantmentManager
import org.bukkit.entity.AbstractArrow
import org.bukkit.entity.Player
import org.bukkit.entity.Trident
import org.bukkit.event.entity.EntityDamageByEntityEvent
import org.bukkit.event.entity.EntityDamageEvent.DamageModifier
import org.bukkit.util.Vector

internal object ProjectileBlockEffects : EnchantmentManager {
    fun onHit(event: EntityDamageByEntityEvent) {
        val blocker = event.entity as? Player ?: return
        val arrow = event.damager as? AbstractArrow ?: return
        if (!blocker.isBlocking || !event.isApplicable(DamageModifier.BLOCKING) ||
            event.getDamage(DamageModifier.BLOCKING) >= 0.0
        ) return

        val item = blocker.activeItem
        MeleeBlockEffects.recordBlock(blocker, item)
        val enchantment = getOdysseyEnchantmentFromString("mirror_force") ?: return
        val level = item.getEnchantmentLevel(enchantment)
        if (level <= 0 || arrow is Trident || arrow.shooter == blocker) return
        val outgoing = reflectedVelocity(arrow.velocity, level)
        if (outgoing.lengthSquared() <= 1e-6) return

        // The native shield deflection runs after the damage event. Adjust the
        // surviving arrow afterward so it keeps its payload and speed.
        arrow.scheduler.run(Odyssey.instance, {
            if (!arrow.isValid || !blocker.isValid || arrow.world != blocker.world) return@run
            arrow.shooter = blocker
            arrow.setHasLeftShooter(false)
            arrow.velocity = outgoing
        }, null)
    }

    fun reflectedVelocity(incoming: Vector, level: Int): Vector = incoming.clone().multiply(-0.4 * level)
}
