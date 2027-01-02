package me.shadowalzazel.mcodyssey.common.listeners

import me.shadowalzazel.mcodyssey.api.RegistryTagManager
import me.shadowalzazel.mcodyssey.util.DataTagManager
import org.bukkit.Bukkit
import org.bukkit.Material
import org.bukkit.Particle
import org.bukkit.Sound
import org.bukkit.Tag
import org.bukkit.entity.Entity
import org.bukkit.entity.EntityType
import org.bukkit.entity.Mob
import org.bukkit.event.EventHandler
import org.bukkit.event.EventPriority
import org.bukkit.event.Listener
import org.bukkit.event.entity.EntityDamageByEntityEvent
import org.bukkit.event.entity.EntityTargetLivingEntityEvent
import org.bukkit.event.player.PlayerItemBreakEvent
import org.bukkit.potion.PotionEffect
import org.bukkit.potion.PotionEffectType
import java.util.UUID

/**
 * Spectreglass armor hides its wearer in two ways:
 *   Worn     each piece carries a `mob_visibility` component (datapack), so mobs notice the wearer from closer.
 *   Shatter  a piece that breaks turns the wearer invisible for a moment. Mobs in the same tag lose track of them
 *            and can't target them again until it ends. A mob the wearer hits meanwhile finds them again.
 */
object SpectreglassListeners : Listener, DataTagManager, RegistryTagManager {

    private val armorIds = setOf(
        "spectreglass_helmet", "spectreglass_chestplate", "spectreglass_leggings", "spectreglass_boots",
    )

    private const val SHATTER_RADIUS = 16.0
    private const val SHATTER_INVISIBILITY_TICKS = 20 * 5

    private val fooledMobs
        get() = Bukkit.getTag(Tag.REGISTRY_ENTITY_TYPES, createOdysseyKey("fooled_by_spectreglass"), EntityType::class.java)

    private class Hiding(val untilTick: Int, val provokedMobs: MutableSet<UUID> = mutableSetOf())

    private val hidingPlayers = mutableMapOf<UUID, Hiding>()

    private fun activeHiding(entity: Entity?): Hiding? =
        hidingPlayers[entity?.uniqueId]?.takeIf { Bukkit.getCurrentTick() < it.untilTick }

    private fun Entity.isFooled() = fooledMobs?.isTagged(type) == true

    @EventHandler
    fun shatterHandler(event: PlayerItemBreakEvent) {
        if (event.brokenItem.getItemNameId() !in armorIds) return
        val player = event.player

        hidingPlayers.values.removeIf { it.untilTick <= Bukkit.getCurrentTick() }
        hidingPlayers[player.uniqueId] = Hiding(Bukkit.getCurrentTick() + SHATTER_INVISIBILITY_TICKS)
        player.addPotionEffect(PotionEffect(PotionEffectType.INVISIBILITY, SHATTER_INVISIBILITY_TICKS, 0))
        player.getNearbyEntities(SHATTER_RADIUS, SHATTER_RADIUS, SHATTER_RADIUS)
            .filterIsInstance<Mob>()
            .filter { it.target == player && it.isFooled() }
            .forEach { it.target = null }

        val center = player.location.add(0.0, 1.0, 0.0)
        player.world.spawnParticle(Particle.BLOCK, center, 60, 0.4, 0.6, 0.4, Material.LIGHT_BLUE_STAINED_GLASS.createBlockData())
        player.world.spawnParticle(Particle.SOUL, center, 12, 0.4, 0.6, 0.4, 0.03)
        player.world.playSound(center, Sound.BLOCK_GLASS_BREAK, 1.2F, 0.8F)
        player.world.playSound(center, Sound.PARTICLE_SOUL_ESCAPE, 2.0F, 1.0F)
    }

    @EventHandler
    fun hiddenTargetHandler(event: EntityTargetLivingEntityEvent) {
        val hiding = activeHiding(event.target) ?: return
        if (event.entity.uniqueId in hiding.provokedMobs) return
        if (event.entity.isFooled()) event.isCancelled = true
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    fun provokeHandler(event: EntityDamageByEntityEvent) {
        activeHiding(event.damageSource.causingEntity)?.provokedMobs?.add(event.entity.uniqueId)
    }

}
