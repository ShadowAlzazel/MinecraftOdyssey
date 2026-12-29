package me.shadowalzazel.mcodyssey.common.listeners.enchantment_listeners

import me.shadowalzazel.mcodyssey.api.RegistryTagManager
import org.bukkit.Bukkit
import org.bukkit.Material
import org.bukkit.Particle
import org.bukkit.Sound
import org.bukkit.Tag
import org.bukkit.entity.LivingEntity
import org.bukkit.entity.Player
import org.bukkit.event.EventHandler
import org.bukkit.event.EventPriority
import org.bukkit.event.Listener
import org.bukkit.event.entity.EntityDamageByEntityEvent
import org.bukkit.event.entity.EntityDamageEvent
import org.bukkit.event.entity.EntityShootBowEvent
import org.bukkit.inventory.EquipmentSlot
import org.bukkit.inventory.ItemStack
import java.util.UUID

/**
 * Disarm puts the target's main hand weapon on cooldown. The weapon stays in the hand.
 *   Players  the vanilla item cooldown stops right click use (bows, throwing, spear charges). It doesn't stop
 *            left click attacks, so those are cancelled here. Other weapon types still work.
 *   Mobs     have no item cooldowns, so their attacks and shots with that weapon are cancelled here.
 * What counts as a weapon is the item tag `odyssey:disarmable` (datapack).
 */
object DisarmListeners : Listener, RegistryTagManager {

    private const val IMMUNITY_TICKS = 20 * 10

    private class Disarmed(val weapon: Material, val untilTick: Int, val immuneUntilTick: Int)

    private val disarmedEntities = mutableMapOf<UUID, Disarmed>()

    private val disarmableItems
        get() = Bukkit.getTag(Tag.REGISTRY_ITEMS, createOdysseyKey("disarmable"), Material::class.java)

    fun disarm(victim: LivingEntity, ticks: Int) {
        val weapon = victim.equipment?.itemInMainHand ?: return
        if (disarmableItems?.isTagged(weapon.type) != true) return

        val now = Bukkit.getCurrentTick()
        disarmedEntities.values.removeIf { it.immuneUntilTick <= now }
        if (victim.uniqueId in disarmedEntities) return
        disarmedEntities[victim.uniqueId] = Disarmed(weapon.type, now + ticks, now + IMMUNITY_TICKS)

        if (victim is Player) victim.setCooldown(weapon, maxOf(ticks, victim.getCooldown(weapon)))
        if (victim.hasActiveItem() && victim.activeItemHand == EquipmentSlot.HAND) victim.clearActiveItem()

        val center = victim.location.add(0.0, victim.height * 0.6, 0.0)
        victim.world.spawnParticle(Particle.CRIT, center, 20, 0.3, 0.3, 0.3, 0.2)
        victim.world.playSound(center, Sound.ITEM_SHIELD_BREAK, 1.0F, 1.4F)
    }

    private fun LivingEntity.isDisarmedOf(weapon: ItemStack?): Boolean {
        val disarmed = disarmedEntities[uniqueId] ?: return false
        return Bukkit.getCurrentTick() < disarmed.untilTick && weapon?.type == disarmed.weapon
    }

    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    fun disarmedAttackHandler(event: EntityDamageByEntityEvent) {
        if (event.cause != EntityDamageEvent.DamageCause.ENTITY_ATTACK &&
            event.cause != EntityDamageEvent.DamageCause.ENTITY_SWEEP_ATTACK) return
        val attacker = event.damager as? LivingEntity ?: return
        if (attacker.isDisarmedOf(attacker.equipment?.itemInMainHand)) event.isCancelled = true
    }

    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    fun disarmedShotHandler(event: EntityShootBowEvent) {
        if (event.entity.isDisarmedOf(event.bow)) event.isCancelled = true
    }

}
