@file:Suppress("UnstableApiUsage")

package me.shadowalzazel.mcodyssey.common.enchantments.effects.melee

import com.destroystokyo.paper.event.entity.EntityKnockbackByEntityEvent
import kotlin.math.pow
import me.shadowalzazel.mcodyssey.common.combat.AttackHelper
import me.shadowalzazel.mcodyssey.common.enchantments.registry.EnchantmentManager
import org.bukkit.Material
import org.bukkit.Particle
import org.bukkit.Sound
import org.bukkit.Tag
import org.bukkit.damage.DamageSource
import org.bukkit.damage.DamageType
import org.bukkit.entity.LivingEntity
import org.bukkit.entity.Player
import org.bukkit.event.entity.EntityDeathEvent
import org.bukkit.event.entity.EntityRegainHealthEvent.RegainReason
import org.bukkit.inventory.ItemStack
import org.bukkit.util.Vector
import org.bukkit.SoundCategory
import org.bukkit.HeightMap
import org.bukkit.entity.Creature
import org.bukkit.entity.HumanEntity

internal object MeleeAftermathEffects : EnchantmentManager, AttackHelper {
    fun onDeath(event: EntityDeathEvent) {
        if (event.entity.killer !is LivingEntity) return
        val killer = event.entity.killer as LivingEntity
        if (killer.equipment?.itemInMainHand?.hasItemMeta() == false) return
        val victim: LivingEntity = event.entity
        val weapon = killer.equipment?.itemInMainHand ?: return
        for (enchant in weapon.enchantments) {
            when (enchant.key.getNameId()) {
                "exploding" -> {
                    explodingEnchantment(killer, victim, enchant.value)
                }
                "fearful_finisher" -> {
                    fearfulFinisherEnchantment(victim, enchant.value)
                }
                "plunder" -> {
                    plunderEnchantment(event)
                }
                "midas_curse" -> {
                    midasCurseEnchantment(event)
                }
            }
        }
    }

    fun reaperKill(event: EntityDeathEvent) {
        val killer = event.entity.killer ?: return
        if (event.damageSource.directEntity != killer || event.damageSource.damageType != DamageType.PLAYER_ATTACK) return
        val hoe = killer.inventory.itemInMainHand
        if (!Tag.ITEMS_HOES.isTagged(hoe.type)) return

        val reaper = getOdysseyEnchantmentFromString("reaper") ?: return
        val level = hoe.getEnchantmentLevel(reaper)
        if (level > 0) killer.heal(level.toDouble(), RegainReason.MAGIC)
    }

    fun onKnockback(event: EntityKnockbackByEntityEvent) {
        if (event.hitBy !is LivingEntity) return
        val attacker = event.hitBy as LivingEntity
        val hitWeapon = attacker.equipment?.itemInMainHand ?: return
        val originalKnockback = event.knockback.clone()
        for (enchant in hitWeapon.enchantments) {
            when (enchant.key.getNameId()) {
                "gust" -> {
                    event.knockback = gustEnchantment(originalKnockback, enchant.value)
                }
                "thunderous" -> {
                    thunderousEnchantment(attacker, event.entity, originalKnockback, enchant.value)
                }
            }
        }
    }

    private fun explodingEnchantment(killer: LivingEntity, victim: LivingEntity, level: Int) {
        val location = victim.location
        location.world.spawnParticle(Particle.EXPLOSION, location, 1, 0.0, 0.04, 0.0)
        location.world.playSound(location, Sound.ENTITY_GENERIC_EXPLODE, SoundCategory.BLOCKS, 0.8F, 1.2F)
        val radius = level * 1.0
        for (entity in location.getNearbyLivingEntities(radius)) {
            if (entity == killer) return
            val distance = entity.location.distance(location)
            val power = (maxOf(radius - distance, 0.1 * level)).pow(2.0) + (maxOf(radius - distance, 0.1 * level)).times(1) + (radius / 2)
            val damageSource = DamageSource.builder(DamageType.EXPLOSION).build()
            entity.damage(power + level, damageSource)
        }
    }

    private fun fearfulFinisherEnchantment(victim: LivingEntity, level: Int) {
        val killer = victim.killer ?: return
        val vector = killer.eyeLocation.direction.clone().normalize()
        vector.y = 0.0
        vector.normalize().multiply(level * 4)
        val newLocation = victim.location.clone().add(vector).toHighestLocation(HeightMap.MOTION_BLOCKING_NO_LEAVES)
        with(victim) {
            world.playSound(location, Sound.ENTITY_VEX_CHARGE, 2.5F, 0.5F)
            world.spawnParticle(Particle.WITCH, newLocation, 35, 0.05, 0.5, 0.05)
        }
        victim.getNearbyEntities(3.5, 2.0, 3.5).filterIsInstance<Creature>().forEach {
            it.noDamageTicks -= (level * 0.1).toInt()
            it.world.spawnParticle(Particle.WITCH, it.location, 10, 0.05, 0.5, 0.05)
            it.pathfinder.stopPathfinding()
            it.pathfinder.moveTo(newLocation)
        }
    }

    private fun plunderEnchantment(event: EntityDeathEvent) {
        val items = event.drops
        val killer = event.entity.killer as LivingEntity
        val dropsToRemove = mutableListOf<ItemStack>()
        for (drop in items) {
            if (killer is Player) {
                val overflow = killer.inventory.addItem(drop.clone())
                if (overflow.isEmpty()) dropsToRemove.add(drop)
            }
            else {
            }
        }
        for (plunderedDrop in dropsToRemove) {
            items.remove(plunderedDrop)
        }

    }

    private fun midasCurseEnchantment(event: EntityDeathEvent) {
        val items = event.drops
        val victim = event.entity
        if (victim is HumanEntity) return
        if (items.isEmpty()) return

        for (x in 0..<items.size) {
            val item = items[x]
            val newDrop = ItemStack(Material.GOLD_NUGGET, item.amount)
            items[x] = newDrop
        }

    }

    private fun gustEnchantment(
        vector: Vector,
        level: Int
    ): Vector {
        val magnitude = vector.length() * (0.5 * level)
        val oldVector = vector.normalize().clone()
        val newVector = oldVector.setX(0.0).setY(1.0).setZ(0.0).normalize().multiply(magnitude)

        return newVector
    }

    private fun thunderousEnchantment(
        attacker: LivingEntity,
        victim: LivingEntity,
        knockback: Vector,
        level: Int
    ) {
        val newKnockback = knockback.clone().normalize().multiply(level * 0.4)
        val entitiesInCone = getEntitiesBehindConeFromAttack(
            attacker = attacker,
            target = victim,
            halfAngleDeg = 45.0,
            length = 4.0
        )
        entitiesInCone.forEach {
            it.velocity = newKnockback.clone()
        }
        if (entitiesInCone.isNotEmpty()) {
            attacker.world.playSound(victim.location, Sound.BLOCK_HEAVY_CORE_BREAK, 0.5F, 0.3F)
        }

    }
}
