@file:Suppress("UnstableApiUsage")

package me.shadowalzazel.mcodyssey.common.enchantments.effects.armor

import com.destroystokyo.paper.event.player.PlayerJumpEvent
import me.shadowalzazel.mcodyssey.Odyssey
import me.shadowalzazel.mcodyssey.common.enchantments.effects.tasks.SpeedySpursTask
import me.shadowalzazel.mcodyssey.util.constants.EntityTags
import me.shadowalzazel.mcodyssey.util.constants.EntityTags.getIntTag
import me.shadowalzazel.mcodyssey.util.constants.EntityTags.setIntTag
import org.bukkit.Material
import org.bukkit.Particle
import org.bukkit.Sound
import org.bukkit.Vibration
import org.bukkit.Vibration.Destination.EntityDestination
import org.bukkit.block.data.type.Leaves
import org.bukkit.entity.ArmorStand
import org.bukkit.entity.LivingEntity
import org.bukkit.entity.Player
import org.bukkit.event.player.PlayerInputEvent
import org.bukkit.event.player.PlayerToggleSneakEvent
import org.bukkit.event.vehicle.VehicleEnterEvent
import org.bukkit.util.Vector

internal object ArmorMovementEffects {
    fun miscArmorVehicleHandler(event: VehicleEnterEvent) {
        val rider = event.entered as? LivingEntity ?: return
        val mount = event.vehicle as? LivingEntity ?: return
        rider.forEachArmorEnchant { id, level ->
            when (id) {
                "speedy_spurs" -> speedySpursEnchantment(rider, mount, level)
            }
        }
    }

    fun sneakHandler(event: PlayerToggleSneakEvent) {
        val sneaker = event.player
        sneaker.forEachArmorEnchant { id, level ->
            when (id) {
                "sculk_sensitive" -> sculkSensitiveSneakEnchantment(sneaker, level, event.isSneaking)
                "leap_frog"       -> leapFrogSneakEnchantment(sneaker, event.isSneaking)
                "root_boots"      -> rootBootsSneakEnchantment(sneaker, level, event.isSneaking)
                "static_socks"    -> staticSocksSneakEnchantment(sneaker, level)
                "cloud_strider"   -> cloudStriderEnchantment(sneaker, level)
            }
        }
    }

    fun jumpHandler(event: PlayerJumpEvent) {
        val jumper = event.player
        jumper.forEachArmorEnchant { id, level ->
            when (id) {
                "leap_frog"     -> leapFrogEnchantment(event, level)
                "cloud_strider" -> cloudStriderEnchantment(jumper, level)
            }
        }
    }

    fun playerInputHandler(event: PlayerInputEvent) {
        val player = event.player
        player.forEachArmorEnchant { id, level ->
            when (id) {
                "cloud_strider" -> cloudStriderEnchantment(player, level)
            }
        }
    }

    private fun speedySpursEnchantment(rider: LivingEntity, mount: LivingEntity, level: Int) {
        val someSpeedySpursTask = SpeedySpursTask(rider, mount, level)
        someSpeedySpursTask.runTaskTimer(Odyssey.instance, 0, 10 * 20)
    }

    private fun sculkSensitiveSneakEnchantment(
        sneaker: LivingEntity,
        level: Int,
        sneaking: Boolean
    ) {
        if (!sneaking) return
        val nearby = sneaker.world.getNearbyLivingEntities(sneaker.location, 5.0 + (level * 5))
            .filter { it != sneaker }
            .filter { it !is ArmorStand }
        nearby.forEach {
            val destination = EntityDestination(sneaker)
            val distance = it.location.distance(sneaker.location)
            val vibration = Vibration(destination, 7 + (0.3 * distance).toInt())
            it.world.spawnParticle(Particle.VIBRATION, it.location, 2, vibration)
        }
    }

    private fun leapFrogSneakEnchantment(
        defender: LivingEntity,
        isSneak: Boolean
    ) {
        if (isSneak) {
            if (!defender.scoreboardTags.contains(EntityTags.LEAP_FROG_READY)) {
                defender.scoreboardTags.add(EntityTags.LEAP_FROG_READY)
            }
        } else {
            if (defender.scoreboardTags.contains(EntityTags.LEAP_FROG_READY)) {
                defender.scoreboardTags.remove(EntityTags.LEAP_FROG_READY)
            }
        }
    }

    private fun rootBootsSneakEnchantment(
        defender: LivingEntity,
        level: Int,
        sneaking: Boolean
    ) {
        if (defender.isSwimming) return
        if (defender.isRiptiding) return

        if (sneaking) {
            defender.scoreboardTags.add(EntityTags.ROOT_BOOTS_ROOTED)
            defender.world.playSound(defender.location, Sound.BLOCK_MANGROVE_ROOTS_PLACE, 2.5F, 1.5F)
        }
        else {
            defender.scoreboardTags.remove(EntityTags.ROOT_BOOTS_ROOTED)
        }
    }

    private fun staticSocksSneakEnchantment(
        defender: LivingEntity,
        level: Int
    ) {
        if (defender.scoreboardTags.contains(EntityTags.STATIC_SOCKS_CHARGING)) {
            val charge = defender.getIntTag(EntityTags.STATIC_SOCKS_CHARGE)!!
            if (charge < 2 * level) {
                defender.setIntTag(EntityTags.STATIC_SOCKS_CHARGE, charge + 1)
            }
            defender.world.spawnParticle(Particle.ELECTRIC_SPARK, defender.location, 5 + (charge * 1), 0.4, 0.3, 0.4)
        } else {
            defender.addScoreboardTag(EntityTags.STATIC_SOCKS_CHARGING)
            defender.setIntTag(EntityTags.STATIC_SOCKS_CHARGE, 0)
        }
    }

    private fun cloudStriderEnchantment(jumper: Player, level: Int): Boolean {
        val cloudJumpSpeed = 0.75
        val maxJumps = level.coerceAtLeast(0)
        if (maxJumps == 0) return false

        val currentJumps = jumper.getIntTag(EntityTags.CLOUD_STRIDER_JUMPS) ?: 0

        if (jumper.isOnGround) {
            if (currentJumps != 0) {
                jumper.setIntTag(EntityTags.CLOUD_STRIDER_JUMPS, 0)
            }
            return false
        }

        if (currentJumps >= maxJumps) return false

        jumper.velocity = jumper.velocity.setY(0.0).add(Vector(0.0, cloudJumpSpeed, 0.0))
        jumper.setIntTag(EntityTags.CLOUD_STRIDER_JUMPS, currentJumps + 1)
        return true
    }

    private fun leapFrogEnchantment(
        event: PlayerJumpEvent,
        level: Int
    ) {
        val jumper = event.player
        val location = jumper.location.clone().toBlockLocation().apply {
            y -= 0.75
        }
        val block = location.block
        val jumpBlocks = listOf(
            Material.LILY_PAD,
            Material.BIG_DRIPLEAF,
            Material.MUD,
            Material.MUDDY_MANGROVE_ROOTS,
        )
        val isWaterLeaf = block.blockData is Leaves && (block.blockData as Leaves).isWaterlogged
        val validBlock = jumper.location.block.type in jumpBlocks || isWaterLeaf

        if (validBlock) {
            jumper.velocity = jumper.velocity.multiply(1.0 + (1.0 * level))
        }
        if (jumper.scoreboardTags.contains(EntityTags.LEAP_FROG_READY) || jumper.isSneaking) {
            jumper.velocity.add(Vector(0.0, (1.0 * level), 0.0))
            jumper.scoreboardTags.remove(EntityTags.LEAP_FROG_READY)
        }

    }
}
