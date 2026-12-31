package me.shadowalzazel.mcodyssey.common.enchantments.effects

import me.shadowalzazel.mcodyssey.common.enchantments.registry.EnchantmentManager
import org.bukkit.Location
import org.bukkit.Material
import org.bukkit.Particle
import org.bukkit.Sound
import org.bukkit.entity.*
import org.bukkit.event.EventHandler
import org.bukkit.event.Listener
import org.bukkit.event.entity.ProjectileLaunchEvent

object OtherListeners : Listener, EnchantmentManager {
    @EventHandler
    fun voidJumpHandler(event: ProjectileLaunchEvent) {
        if (event.entity !is EnderPearl) return
        if (event.entity.shooter !is Player) return
        val player = event.entity.shooter as? Player ?: return
        if (player.equipment.chestplate.type != Material.ELYTRA) return
        val elytra = player.equipment.chestplate
        if (!elytra.hasEnchantment("void_jump")) return
        val activeItem = player.equipment.itemInMainHand
        if (activeItem.type != Material.ENDER_PEARL) return
        if (player.velocity.length() < 0.3) return
        val jumpLevel = elytra.enchantments[getNamedEnchantment("void_jump")] ?: return
        val unitVector = player.eyeLocation.direction.clone().normalize()
        val momentum = player.location.direction.clone()
        val oldVelocity = player.velocity.clone()
        val jumpLocation = player.location.clone().add(unitVector.clone().multiply((jumpLevel * 5) + 5))
        voidJumpParticles(player.location)
        player.teleport(jumpLocation)
        player.velocity = oldVelocity
        player.location.direction = momentum
        voidJumpParticles(jumpLocation)
        player.setCooldown(activeItem.type, 4 * 20)
        activeItem.subtract()
        event.entity.remove()
    }

    private fun voidJumpParticles(location: Location) {
        with(location.world) {
            spawnParticle(Particle.SONIC_BOOM, location, 5, 0.0, 0.0, 0.0)
            spawnParticle(Particle.PORTAL, location, 35, 1.5, 1.5, 1.5)
            playSound(location, Sound.BLOCK_BEACON_DEACTIVATE, 2.5F, 2.5F)
        }
    }
}
