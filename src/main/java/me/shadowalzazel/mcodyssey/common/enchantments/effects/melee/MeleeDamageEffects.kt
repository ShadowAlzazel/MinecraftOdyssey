@file:Suppress("UnstableApiUsage")

package me.shadowalzazel.mcodyssey.common.enchantments.effects.melee

import java.util.UUID
import kotlin.math.absoluteValue
import me.shadowalzazel.mcodyssey.Odyssey
import me.shadowalzazel.mcodyssey.util.constants.EffectTags
import me.shadowalzazel.mcodyssey.util.constants.EntityTags
import me.shadowalzazel.mcodyssey.util.constants.EntityTags.getIntTag
import me.shadowalzazel.mcodyssey.util.constants.EntityTags.removeTag
import me.shadowalzazel.mcodyssey.util.constants.EntityTags.setIntTag
import org.bukkit.Material
import org.bukkit.Particle
import org.bukkit.Sound
import org.bukkit.attribute.Attribute
import org.bukkit.damage.DamageSource
import org.bukkit.damage.DamageType
import org.bukkit.entity.Blaze
import org.bukkit.entity.Enderman
import org.bukkit.entity.LivingEntity
import org.bukkit.entity.MagmaCube
import org.bukkit.entity.Player
import org.bukkit.potion.PotionEffectType
import org.bukkit.scheduler.BukkitTask

internal object MeleeDamageEffects {
    private val meleeDamageEnchantmentsMap: Map<String, (MeleeEnchantContext) -> Unit> = mapOf(
        // base multipliers
        "counterattack"    to { c -> c.mods.multiplier *= MeleeBlockEffects.counterattackModifyEnchantment(c.attacker, c.level) },
        "riposte"          to { c -> c.mods.multiplier *= MeleeBlockEffects.riposteAttackModifyEnchantment(c.attacker, c.level) },

        // percent (summed, applied as 1 + percent)
        "backstabber"      to { c -> c.mods.percent += backstabberEnchantment(c.attacker, c.victim, c.level) },
        "besiege"          to { c -> c.mods.percent += besiegeEnchantment(c.attacker, c.level) },
        "brutality_curse"  to { c -> c.mods.percent += brutalityCurseEnchantment(c.attacker, c.level) },
        "committed"        to { c -> c.mods.percent += committedEnchantment(c.victim, c.level) },
        "cull_the_weak"    to { c -> c.mods.percent += cullTheWeakEnchantment(c.victim, c.level) },
        "danger_close"     to { c -> c.mods.percent += dangerCloseEnchantment(c.attacker, c.victim, c.level) },
        "douse"            to { c -> c.mods.percent += douseEnchantment(c.victim, c.level) },
        "guarding_strike"  to { c -> c.mods.percent += MeleeBlockEffects.guardingStrikeEnchantment(c.attacker, c.level) },
        "impetus"          to { c -> c.mods.percent += impetusEnchantment(c.attacker, c.level) },
        "illucidation"     to { c -> c.mods.percent += illucidationEnchantment(c.victim, c.level, c.isCritical) },
        "press_the_attack" to { c -> c.mods.percent += pressTheAttackEnchantment(c.victim, c.level) },
        "unyielding"       to { c -> c.mods.percent += unyieldingEnchantment(c.attacker, c.level) },
        "vital"            to { c -> c.mods.percent += vitalEnchantment(c.isCritical, c.level) },
        "void_strike"      to { c -> c.mods.percent += voidStrikeEnchantment(c.attacker, c.victim, c.level) },
        "vengeful"         to { c -> c.mods.percent += vengefulEnchantment(c.attacker, c.victim, c.level) },

        // flat (added before percent)
        "life_force"       to { c -> c.mods.flat += lifeForceEnchantment(c.attacker, c.level) },

        // post-percent multipliers (applied last)
        "flame_edge"       to { c -> c.mods.postPercent -= flameEdgeEnchantment(c.attacker, c.victim, c.eventDamage, c.level) },
        "magic_aspect"     to { c -> c.mods.postPercent -= magicAspectEnchantment(c.attacker, c.victim, c.eventDamage, c.level) },
        "rupture"          to { c -> c.mods.postPercent -= ruptureEnchantment(c.attacker, c.victim, c.eventDamage, c.level) },
    )

    fun handlerFor(id: String): ((MeleeEnchantContext) -> Unit)? = meleeDamageEnchantmentsMap[id]

    private val PTA_TASKS = mutableMapOf<UUID, BukkitTask>()

    private fun backstabberEnchantment(
        attacker: LivingEntity,
        victim: LivingEntity,
        level: Int
    ): Float {
        val victimTarget = victim.getTargetEntity(4)
        val isInvisible = attacker.isInvisible || attacker.hasPotionEffect(PotionEffectType.INVISIBILITY)
        val behindTarget = attacker.eyeLocation.direction.angle(victim.eyeLocation.direction) < 1.5708
        if ((isInvisible && victimTarget != attacker) || behindTarget) {
            with(victim.world) {
                spawnParticle(Particle.CRIMSON_SPORE, victim.location, 15, 0.25, 0.25, 0.25)
                playSound(victim.location, Sound.BLOCK_HONEY_BLOCK_FALL, 2.5F, 0.9F)
            }
            return level * 0.2F
        }
        return 0.0F

    }

    private fun besiegeEnchantment(
        attacker: LivingEntity,
        level: Int): Float {

        val isCrouching = attacker is Player && attacker.isSneaking
        val isNotMoving = attacker.velocity.length() < 0.095 || attacker.forwardsMovement.absoluteValue < 0.01
        if (isCrouching || isNotMoving) {
            attacker.world.playSound(attacker.location, Sound.ITEM_SPEAR_ATTACK, 0.7F, 0.7F)
            val blockData = Material.DEEPSLATE_BRICKS.createBlockData()
            attacker.world.spawnParticle(Particle.BLOCK, attacker.location, 20, 0.45, 0.5, 0.35, blockData)
            return 0.10F * level
        }
        return 0.0F
    }

    private fun brutalityCurseEnchantment(
        attacker: LivingEntity,
        level: Int,
    ) : Float {
        val damageSource = DamageSource.builder(DamageType.GENERIC).build()
        val feedbackDamage = level * 1.0
        attacker.damage(feedbackDamage, damageSource)
        return 0.1F * level
    }

    private fun committedEnchantment(victim: LivingEntity, level: Int): Float {
        val maxHealth = victim.getAttribute(Attribute.MAX_HEALTH)?.value ?: 20.0
        return if (victim.health < maxHealth * 0.4) {
            victim.world.spawnParticle(Particle.TRIAL_SPAWNER_DETECTION, victim.location, 15, 0.25, 0.25, 0.25)
            level * 0.15F
        } else {
            0.0F
        }
    }

    private fun cullTheWeakEnchantment(victim: LivingEntity, level: Int): Float {
        var modifier = 0.0F
        val hasSlowness = victim.hasPotionEffect(PotionEffectType.SLOWNESS)
        val hasWeakness = victim.hasPotionEffect(PotionEffectType.WEAKNESS)
        val hasFatigue = victim.hasPotionEffect(PotionEffectType.MINING_FATIGUE)
        val hasNausea = victim.hasPotionEffect(PotionEffectType.NAUSEA)

        if (hasSlowness || hasWeakness || hasFatigue || hasNausea) {
            victim.world.spawnParticle(Particle.TRIAL_SPAWNER_DETECTION_OMINOUS, victim.location, 10, 0.25, 0.25, 0.25)
            if (hasSlowness) modifier += (0.1F * level)
            if (hasWeakness) modifier += (0.1F * level)
            if (hasFatigue) modifier += (0.1F * level)
            if (hasNausea) modifier += (0.1F * level)
        }
        return modifier
    }

    private fun dangerCloseEnchantment(attacker: LivingEntity, victim: LivingEntity, level: Int): Float {
        val isClose = victim.location.distance(attacker.location) <= 2.1
        if (!isClose) return 0.0F
        return level * 0.10F
    }

    private fun douseEnchantment(victim: LivingEntity, level: Int): Float {
        if (victim.fireTicks > 0 || victim is Blaze || victim is MagmaCube || victim is Enderman) {
            victim.fireTicks = 0
            return 0.2F * level
        }
        victim.fireTicks = 0
        return 0.0F
    }

    private fun impetusEnchantment(
        attacker: LivingEntity,
        level: Int): Float {

        val isMoving = attacker.velocity.length() > 0.105 || attacker.forwardsMovement.absoluteValue > 0.04
        if (isMoving) {
            attacker.world.playSound(attacker.location, Sound.BLOCK_COPPER_PLACE, 0.7F, 0.7F)
            val blockData = Material.CYAN_STAINED_GLASS.createBlockData()
            attacker.world.spawnParticle(Particle.BLOCK, attacker.location, 15, 0.45, 0.8, 0.35, blockData)
            return 0.1F * level
        }
        return 0.0F
    }

    private fun illucidationEnchantment(
        victim: LivingEntity,
        level: Int,
        isCrit: Boolean): Float {
        var damageBonus = 0.0F
        val isGlowing = victim.hasPotionEffect(PotionEffectType.GLOWING)

        if (victim.isGlowing) {
            damageBonus += (level * 0.15F)
            victim.world.playSound(victim.location, Sound.BLOCK_AMETHYST_CLUSTER_PLACE, 2.5F, 1.5F)
            victim.world.spawnParticle(Particle.END_ROD, victim.location, 25, 1.0, 0.5, 1.0)
        }

        if (isCrit && isGlowing) {
            victim.removePotionEffect(PotionEffectType.GLOWING)
            damageBonus *= 2.0F
        }
        return damageBonus
    }

    private fun pressTheAttackEnchantment(
        victim: LivingEntity,
        level: Int): Float {
        val bonusMultiplier = 0.15F * level
        val blockData = Material.GOLD_BLOCK.createBlockData()

        with(victim) {
            PTA_TASKS[uniqueId]?.cancel()
            PTA_TASKS[uniqueId] = Odyssey.instance.server.scheduler.runTaskLater(
                Odyssey.instance,
                Runnable {
                    removeScoreboardTag(EffectTags.PRESS_THE_ATTACK_HIT_1)
                    removeScoreboardTag(EffectTags.PRESS_THE_ATTACK_HIT_2)
                    PTA_TASKS.remove(uniqueId)
                },
                400L
            )

            if (this.isDead || this.health <= 0.0) {
                PTA_TASKS[uniqueId]?.cancel()
                PTA_TASKS.remove(uniqueId)
                removeScoreboardTag(EffectTags.PRESS_THE_ATTACK_HIT_1)
                removeScoreboardTag(EffectTags.PRESS_THE_ATTACK_HIT_2)
            }

            return when {
                scoreboardTags.contains(EffectTags.PRESS_THE_ATTACK_HIT_2) -> {
                    removeScoreboardTag(EffectTags.PRESS_THE_ATTACK_HIT_2)
                    PTA_TASKS[uniqueId]?.cancel()
                    PTA_TASKS.remove(uniqueId)

                    world.spawnParticle(Particle.BLOCK, location, 25, 0.45, 0.8, 0.35, blockData)

                    bonusMultiplier
                }
                scoreboardTags.contains(EffectTags.PRESS_THE_ATTACK_HIT_1) -> {
                    world.spawnParticle(Particle.BLOCK, location, 15, 0.45, 0.8, 0.35, blockData)

                    removeScoreboardTag(EffectTags.PRESS_THE_ATTACK_HIT_1)
                    addScoreboardTag(EffectTags.PRESS_THE_ATTACK_HIT_2)
                    bonusMultiplier
                }
                else -> {
                    world.spawnParticle(Particle.BLOCK, location, 10, 0.45, 0.8, 0.35, blockData)

                    addScoreboardTag(EffectTags.PRESS_THE_ATTACK_HIT_1)
                    bonusMultiplier
                }
            }
        }
    }

    private fun unyieldingEnchantment(attacker: LivingEntity, level: Int): Float {
        val maxHealth = attacker.getAttribute(Attribute.MAX_HEALTH)?.value ?: 20.0
        return if (attacker.health < maxHealth * 0.4) {
            attacker.world.spawnParticle(Particle.TRIAL_SPAWNER_DETECTION_OMINOUS, attacker.location, 15, 0.25, 0.25, 0.25)
            level * 0.15F
        } else {
            0.0F
        }
    }

    private fun vitalEnchantment(isCrit: Boolean, level: Int): Float {
        if (isCrit) {
            return 0.1F * level
        }
        return 0.0F
    }

    private fun voidStrikeEnchantment(
        attacker: LivingEntity,
        victim: LivingEntity,
        level: Int
    ): Float {
        val voidStruckBy = victim.getIntTag(EntityTags.VOID_STRUCK_BY)
        if (voidStruckBy == null) {
            victim.setIntTag(EntityTags.VOID_STRUCK_BY, attacker.entityId)
        }
        else if (voidStruckBy != attacker.entityId) {
            victim.setIntTag(EntityTags.VOID_STRUCK_BY, attacker.entityId)
            return 0.0F
        }
        val stacks = victim.getIntTag(EntityTags.VOID_STRIKE_STACKS) ?: 0
        victim.setIntTag(EntityTags.VOID_STRIKE_STACKS, stacks + 1)
        val voidDamageModifier = stacks * (level * 0.1F)
        if (stacks > 10) {
            victim.setIntTag(EntityTags.VOID_STRIKE_STACKS, 0)
            victim.removeTag(EntityTags.VOID_STRUCK_BY)
        }
        with(victim.world) {
            val location = victim.location
            spawnParticle(Particle.PORTAL, location, (stacks + 1) * 8, 1.15, 0.85, 1.15)
            spawnParticle(Particle.WITCH, location, (stacks + 1) * 5, 1.0, 0.75, 1.0)
            playSound(location, Sound.BLOCK_BEACON_DEACTIVATE, 1.5F, 0.5F)
            playSound(location, Sound.ENTITY_ENDER_EYE_DEATH, 3.5F, 0.4F)
        }
        return voidDamageModifier
    }

    private fun vengefulEnchantment(
        attacker: LivingEntity,
        victim: LivingEntity,
        level: Int
    ) : Float {
        val attackerId = attacker.entityId

        victim.setIntTag(EntityTags.VENGEFUL_MARK, attackerId)


        return 0.0F
    }

    private fun lifeForceEnchantment(
        attacker: LivingEntity,
        level: Int
    ): Float {
        val maxHealth = attacker.getAttribute(Attribute.MAX_HEALTH)?.value ?: 20.0
        val isBelowHalf = attacker.health / maxHealth < 0.5
        val flatDamage = maxHealth * (0.05F * level)
        if (isBelowHalf) return (flatDamage * 2.0F).toFloat()
        return (flatDamage).toFloat()
    }

    private fun flameEdgeEnchantment(
        attacker: LivingEntity,
        victim: LivingEntity,
        damage: Double,
        level: Int): Float {
        val modifier = 0.06F * level
        val damageSource = DamageSource.builder(DamageType.ON_FIRE).build()
        val fireDamage = damage * modifier
        victim.damage(fireDamage, damageSource)
        victim.world.spawnParticle(Particle.FLAME, victim.location, 10, 0.02, 0.02, 0.02)

        return modifier
    }

    private fun magicAspectEnchantment(
        attacker: LivingEntity,
        victim: LivingEntity,
        damage: Double,
        level: Int): Float {
        val modifier = 0.05F * level
        val damageSource = DamageSource.builder(DamageType.MAGIC).build()
        val magicDamage = damage * modifier
        victim.damage(magicDamage, damageSource)
        victim.world.spawnParticle(Particle.WITCH, victim.location, 10, 0.25, 0.25, 0.25)
        return modifier
    }

    private fun ruptureEnchantment(
        attacker: LivingEntity,
        victim: LivingEntity,
        damage: Double,
        level: Int): Float {
        if (victim.isDead) return 0.0F

        val rupturingModifier = 0.1F * level
        with(victim) {
            if (scoreboardTags.contains(EffectTags.FULLY_RUPTURED)) {
                removeScoreboardTag(EffectTags.FULLY_RUPTURED)
                if (damage > level) {
                    val trueDamage = damage * rupturingModifier
                    health -= minOf(health, trueDamage)
                }
                world.playSound(victim.location, Sound.ITEM_SPEAR_HIT, 1.2F, 1.3F)
                val blockData = Material.IRON_BLOCK.createBlockData()
                world.spawnParticle(Particle.BLOCK, victim.location, 15, 0.45, 0.8, 0.35, blockData)
                return rupturingModifier
            }
            else if (scoreboardTags.contains(EffectTags.PARTLY_RUPTURED)) {
                removeScoreboardTag(EffectTags.PARTLY_RUPTURED)
                addScoreboardTag(EffectTags.FULLY_RUPTURED)
            }
            else {
                addScoreboardTag(EffectTags.PARTLY_RUPTURED)
            }
        }
        return 0.0F
    }
}
