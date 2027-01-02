@file:Suppress("UnstableApiUsage")

package me.shadowalzazel.mcodyssey.common.enchantments.effects.melee

import java.util.UUID
import me.shadowalzazel.mcodyssey.common.combat.AttackHelper
import me.shadowalzazel.mcodyssey.common.enchantments.registry.EnchantmentManager
import me.shadowalzazel.mcodyssey.util.AttributeManager
import me.shadowalzazel.mcodyssey.util.constants.AttributeTags
import org.bukkit.Material
import org.bukkit.Particle
import org.bukkit.Sound
import org.bukkit.attribute.Attribute
import org.bukkit.damage.DamageSource
import org.bukkit.damage.DamageType
import org.bukkit.entity.Entity
import org.bukkit.entity.LivingEntity
import org.bukkit.entity.Player
import org.bukkit.inventory.EquipmentSlot
import org.bukkit.inventory.ItemStack
import org.bukkit.potion.PotionEffect
import org.bukkit.potion.PotionEffectType

internal object MeleeBlockEffects : AttackHelper, AttributeManager, EnchantmentManager {
    private data class BlockCharge(val timeMillis: Long, val shield: Boolean)

    private val successfulBlocks = mutableMapOf<UUID, BlockCharge>()

    fun recordBlock(blocker: LivingEntity, item: ItemStack) {
        successfulBlocks[blocker.uniqueId] = BlockCharge(System.currentTimeMillis(), item.type == Material.SHIELD)
    }

    fun onBlock(blocker: LivingEntity, aggressor: LivingEntity, item: ItemStack) {
        recordBlock(blocker, item)
        for ((enchantment, level) in item.enchantments) {
            when (enchantment.key.key) {
                "counterattack" -> counterattackOnBlockEnchantment(blocker, aggressor, item, level)
                "blowback" -> blowbackEnchantment(blocker, aggressor, item, level)
                "frostbite" -> frostbiteEnchantment(blocker, aggressor, level)
                "riposte" -> riposteOnBlockEnchantment(blocker, aggressor, item, level)
            }
        }
    }

    fun onConfirmedShieldBlock(blocker: Entity, aggressor: LivingEntity, shield: ItemStack) {
        val spikes = getOdysseyEnchantmentFromString("spikes") ?: return
        val level = shield.getEnchantmentLevel(spikes)
        if (level <= 0) return

        val source = DamageSource.builder(DamageType.THORNS)
            .withCausingEntity(blocker)
            .withDirectEntity(blocker)
            .build()
        aggressor.damage(level.toDouble(), source)
    }

    fun finishAttack(attacker: LivingEntity) {
        if (attacker is Player) successfulBlocks.remove(attacker.uniqueId)
    }

    private val COUNTERATTACK_USERS = mutableMapOf<UUID, Double>()

    private val RIPOSTE_USERS = mutableMapOf<UUID, Double>()

    private const val GUARDING_STRIKE_READY_WINDOW = 5_000L

    private fun counterattackOnBlockEnchantment(blocker: LivingEntity, aggressor: LivingEntity, shield: ItemStack, level: Int) {
        val ready = if (blocker is Player) blocker.attackCooldown >= 1.0 else true
        if (!ready) return

        if (blocker.equipment == null) return
        val weaponHand = if (shield == blocker.equipment!!.itemInOffHand) EquipmentSlot.HAND else EquipmentSlot.OFF_HAND
        val weapon = blocker.equipment!!.getItem(weaponHand)
        if (blocker is Player && blocker.getCooldown(weapon) > 0) return

        val entityBaseRange = blocker.getAttribute(Attribute.ENTITY_INTERACTION_RANGE)?.baseValue ?: 3.0
        val attackRange = weapon.getFinalAttributeValue(Attribute.ENTITY_INTERACTION_RANGE, entityBaseRange)

        val eyeLocation = blocker.eyeLocation
        val direction = eyeLocation.direction
        val rayTraceResult = blocker.world.rayTraceEntities(
            eyeLocation,
            direction,
            attackRange,
            0.07
        ) { entity -> entity.uniqueId == aggressor.uniqueId }
        if (rayTraceResult?.hitEntity == null) return

        val attackSpeedAttribute = weapon.getAttributeTotal(Attribute.ATTACK_SPEED) { ex ->
            ex.key.key == AttributeTags.ITEM_RESET_ATTACK_SPEED
        }
        val attackSpeed = attackSpeedAttribute.applyTo(0.0)

        val cooldownTicks = if (attackSpeed > 0.0) {
            ((1.0 / attackSpeed) * 20.0).toInt() * 1.5
        } else {
            40
        }

        val potency = minOf((0.2 * level) + 0.2, 1.0)
        COUNTERATTACK_USERS[blocker.uniqueId] = potency
        with(blocker) {
            if (this is Player) {
                clearActiveItem()
                swingHand(weaponHand)
                if (weaponHand == EquipmentSlot.HAND) {
                    attack(aggressor)
                } else {
                    attackWithOffHand(this, aggressor)
                }
                resetCooldown()
                setCooldown(weapon, cooldownTicks.toInt())
                if (saturation > 0) {
                    saturation = maxOf(saturation - 1.5, 0.0).toFloat()
                } else {
                    foodLevel = maxOf(foodLevel - 1, 0)
                }

            } else {
                attack(aggressor)
                swingHand(weaponHand)
            }
        }
    }

    fun counterattackModifyEnchantment(attacker: LivingEntity, level: Int): Double {
        val potency = COUNTERATTACK_USERS[attacker.uniqueId] ?: return 1.0
        COUNTERATTACK_USERS.remove(attacker.uniqueId)
        return potency
    }

    private fun riposteOnBlockEnchantment(blocker: LivingEntity, aggressor: LivingEntity, weapon: ItemStack, level: Int) {
        val ready = if (blocker is Player) blocker.attackCooldown >= 1.0 else true
        if (!ready) return
        val equipment = blocker.equipment ?: return
        val weaponHand = if (weapon == equipment.itemInMainHand) EquipmentSlot.HAND else EquipmentSlot.OFF_HAND
        if (blocker is Player && blocker.getCooldown(weapon) > 0) return

        val attackRange = blocker.getAttribute(Attribute.ENTITY_INTERACTION_RANGE)?.value ?: 3.0
        if (blocker.location.distance(aggressor.location) > attackRange) return

        val eyeLocation = blocker.eyeLocation
        val direction = eyeLocation.direction
        val rayTraceResult = blocker.world.rayTraceEntities(
            eyeLocation,
            direction,
            attackRange,
            0.04
        ) { entity -> entity.uniqueId == aggressor.uniqueId }

        if (rayTraceResult?.hitEntity == null) return

        val attackSpeed = blocker.getAttribute(Attribute.ATTACK_SPEED)?.value ?: 1.0
        val cooldownTicks = if (attackSpeed > 0.0) {
            ((1.0 / attackSpeed) * 20.0).toInt()
        } else {
            40
        }

        val potency = minOf((0.25 * level) + 0.25, 1.0)
        RIPOSTE_USERS[blocker.uniqueId] = potency
        with(blocker) {
            if (this is Player) {
                clearActiveItem()
                swingHand(weaponHand)
                if (weaponHand == EquipmentSlot.HAND) {
                    attack(aggressor)
                } else {
                    attackWithOffHand(this, aggressor)
                }
                resetCooldown()
                setCooldown(weapon, cooldownTicks.toInt())
                if (saturation > 0) {
                    saturation = maxOf(saturation - 1.0, 0.0).toFloat()
                } else {
                    foodLevel = maxOf(foodLevel - 1, 0)
                }

            } else {
                attack(aggressor)
                swingHand(weaponHand)
            }
        }

    }

    fun riposteAttackModifyEnchantment(attacker: LivingEntity, level: Int): Double {
        val potency = RIPOSTE_USERS[attacker.uniqueId] ?: return 1.0
        RIPOSTE_USERS.remove(attacker.uniqueId)
        return potency
    }

    fun guardingStrikeEnchantment(attacker: LivingEntity, level: Int): Float {
        val charge = successfulBlocks[attacker.uniqueId] ?: return 0.0f
        return if (System.currentTimeMillis() - charge.timeMillis <= GUARDING_STRIKE_READY_WINDOW) {
            level * if (charge.shield) 0.20f else 0.10f
        } else 0.0f
    }

    private fun blowbackEnchantment(blocker: LivingEntity, aggressor: LivingEntity, item: ItemStack, level: Int) {
        val dir = aggressor.location.toVector().subtract(blocker.location.toVector())
        if (dir.lengthSquared() < 1e-6) return
        val hasShield = item.type == Material.SHIELD
        val force = if (hasShield) level * 1.0 else level * 0.5

        dir.setY(0.0).normalize().multiply(0.8).setY(0.35).multiply(force)
        aggressor.velocity = aggressor.velocity.add(dir)
    }

    private fun frostbiteEnchantment(
        blocker: LivingEntity,
        aggressor: LivingEntity,
        level: Int
    ) {
        val duration = (level + 2) * 20
        aggressor.world.playSound(aggressor.location, Sound.ENTITY_PLAYER_HURT_FREEZE, 1.5F, 0.4F)
        aggressor.world.spawnParticle(Particle.SNOWFLAKE, aggressor.location, 25, 1.0, 0.5, 1.0)
        aggressor.addPotionEffect(PotionEffect(PotionEffectType.FREEZING, duration, 0))
    }
}

internal fun LivingEntity.getShield(): ItemStack? {
    val eq = equipment ?: return null
    eq.itemInOffHand.let { if (it.type == Material.SHIELD) return it }
    eq.itemInMainHand.let { if (it.type == Material.SHIELD) return it }
    return null
}
