@file:Suppress("UnstableApiUsage")

package me.shadowalzazel.mcodyssey.common.enchantments.effects.armor

import io.papermc.paper.datacomponent.DataComponentTypes
import me.shadowalzazel.mcodyssey.common.effects.EffectsManager
import me.shadowalzazel.mcodyssey.common.enchantments.registry.EnchantmentManager
import me.shadowalzazel.mcodyssey.util.constants.EntityTags
import org.bukkit.Material
import org.bukkit.Particle
import org.bukkit.Sound
import org.bukkit.attribute.Attribute
import org.bukkit.entity.LivingEntity
import org.bukkit.entity.Player
import org.bukkit.event.entity.EntityDamageEvent
import org.bukkit.event.entity.EntityRegainHealthEvent
import org.bukkit.event.entity.ProjectileHitEvent
import org.bukkit.event.player.PlayerItemConsumeEvent
import org.bukkit.inventory.ItemStack
import org.bukkit.inventory.meta.PotionMeta
import org.bukkit.potion.PotionEffect
import org.bukkit.potion.PotionEffectType
import org.bukkit.entity.EntityType
import org.bukkit.entity.AreaEffectCloud
import org.bukkit.event.entity.CreatureSpawnEvent

internal object ArmorUtilityEffects : EnchantmentManager, EffectsManager {
    fun mainArmorProjectileHandler(event: ProjectileHitEvent) {
        val defender = event.entity as? LivingEntity ?: return
        defender.forEachArmorEnchant { id, level ->
            when (id) {
                "styx_rose" -> styxRoseProjectileEnchantment(event, defender, level)
            }
        }
    }

    fun mainArmorHitHandler(event: EntityDamageEvent) {
        if (event.cause != EntityDamageEvent.DamageCause.FALL) return
        val defender = event.entity as? LivingEntity ?: return
        defender.forEachArmorEnchant { id, level ->
            when (id) {
                "devastating_drop" -> devastatingDropEnchantment(defender, event.damage, level)
            }
        }
    }

    fun mainArmorConsumingHandler(event: PlayerItemConsumeEvent) {
        val player = event.player
        player.forEachArmorEnchant { id, level ->
            when (id) {
                "brewful_breath" -> brewfulBreathEnchantment(player, event.item, level)
                "fairy_fare"  -> fairyFareEnchantment(player, event.item, level)
                "potion_barrier" -> potionBarrierEnchantment(player, event.item, level)
            }
        }
    }

    fun passiveRegenHandler(event: EntityRegainHealthEvent) {
        val defender = event.entity as? LivingEntity ?: return
        val originalAmount = event.amount
        defender.forEachArmorEnchant { id, level ->
            when (id) {
                "revitalize" -> event.amount += revitalizeEnchant(originalAmount, level)
            }
        }
    }

    private fun styxRoseProjectileEnchantment(
        event: ProjectileHitEvent,
        defender: LivingEntity,
        level: Int
    ) {
        val maxHealth = defender.getAttribute(Attribute.MAX_HEALTH)?.value ?: return
        val currentHealth = defender.health
        val percentHealth = currentHealth / maxHealth
        if (percentHealth < (0.2 * level)) {
            event.isCancelled = true
        }
    }

    private fun devastatingDropEnchantment(
        dropper: LivingEntity,
        receivedDamage: Double,
        level: Int
    ) {
        if (!dropper.isSneaking) return
        dropper.location.getNearbyLivingEntities(4.0).forEach {
            if (it != dropper) {
                it.damage(receivedDamage * (0.25 * level))
            }
        }
    }

    private fun brewfulBreathEnchantment(
        player: Player,
        potion: ItemStack,
        level: Int
    ) {
        if (potion.type != Material.POTION) { return }
        if (potion.itemMeta !is PotionMeta) { return }
        val potency = 0.15
        val potionMeta = (potion.itemMeta as PotionMeta).also {
            val newEffects = mutableListOf<PotionEffect>()
            for (x in it.customEffects) {
                newEffects.add(PotionEffect(x.type, (x.duration * potency).toInt(), x.amplifier, x.isAmbient))
                it.removeCustomEffect(x.type)
            }
            for (y in newEffects) {
                it.addCustomEffect(y, true)
            }
        }

        val cloud = player.world.spawnEntity(
            player.location,
            EntityType.AREA_EFFECT_CLOUD,
            CreatureSpawnEvent.SpawnReason.CUSTOM
        ) as AreaEffectCloud
        cloud.apply {
            basePotionType = potionMeta.basePotionType
            duration = 5 * 20
            durationOnUse = 5
            radiusOnUse = 0.05F
            if (potionMeta.color != null) {
                setColor(potionMeta.color!!)
            }
            radius = 0.5F + (0.5F * level)
            radiusPerTick = -0.05F
            reapplicationDelay = 20
            addScoreboardTag(EntityTags.BREATH_CLOUD)
            addScoreboardTag(EntityTags.BREATH_BY + player.uniqueId)
        }

        player.setCooldown(potion.type, 20 * 6)
    }

    private fun fairyFareEnchantment(
        player: Player,
        food: ItemStack,
        level: Int): Double {
        val fairyFareCooldown = 20 * 2
        if (level <= 0) return 0.0

        val nutrition = food.getData(DataComponentTypes.FOOD)?.nutrition() ?: return 0.0
        if (nutrition <= 0) return 0.0

        if (player.getCooldown(food.type) > 0) return 0.0

        val maxHealth = player.getAttribute(Attribute.MAX_HEALTH)?.value ?: return 0.0

        val healAmount = nutrition * (level * 0.25F)
        val newHealth = (player.health + healAmount).coerceAtMost(maxHealth)
        val healed = newHealth - player.health
        if (healed <= 0.0) return 0.0

        player.heal(healAmount.toDouble(), EntityRegainHealthEvent.RegainReason.REGEN)
        player.setCooldown(food.type, fairyFareCooldown)

        with(player.world) {
            spawnParticle(Particle.HAPPY_VILLAGER, player.location, 15, 0.5, 0.5, 0.5)
            spawnParticle(Particle.COMPOSTER, player.location, 15, 0.5, 0.5, 0.5)
            playSound(player.location, Sound.ENTITY_ALLAY_AMBIENT_WITH_ITEM, 0.5f, 0.5f)
        }
        return healed
    }

    private fun potionBarrierEnchantment(
        player: Player,
        potion: ItemStack,
        level: Int
    ) {
        if (potion.type != Material.POTION) { return }
        if (!potion.hasItemMeta()) { return }

        player.addPotionEffect(PotionEffect(PotionEffectType.RESISTANCE, 10 * 20, 0))
        player.setCooldown(potion.type, (2 + (level * 2)) * 20)
        with(player.world) {
            spawnParticle(Particle.DAMAGE_INDICATOR, player.location, 15, 0.5, 0.5, 0.5)
            playSound(player.location, Sound.ITEM_SHIELD_BLOCK, 1.5F, 0.5F)
            playSound(player.location, Sound.ENTITY_WANDERING_TRADER_DRINK_POTION, 1.5F, 0.8F)
        }
    }

    private fun revitalizeEnchant(
        amount: Double,
        level: Int,
    ): Double {
        return amount * (level * 0.05)
    }
}
