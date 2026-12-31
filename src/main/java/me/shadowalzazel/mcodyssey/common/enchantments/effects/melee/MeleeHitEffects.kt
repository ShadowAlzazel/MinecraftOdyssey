@file:Suppress("UnstableApiUsage")

package me.shadowalzazel.mcodyssey.common.enchantments.effects.melee

import java.util.UUID
import me.shadowalzazel.mcodyssey.Odyssey
import me.shadowalzazel.mcodyssey.common.combat.AttackHelper
import me.shadowalzazel.mcodyssey.common.effects.EffectsManager
import me.shadowalzazel.mcodyssey.common.effects.StatusEffect
import me.shadowalzazel.mcodyssey.common.effects.StatusEffectManager.applyOdysseyEffect
import me.shadowalzazel.mcodyssey.common.enchantments.effects.DisarmListeners
import me.shadowalzazel.mcodyssey.common.enchantments.effects.tasks.ArcaneCellTask
import me.shadowalzazel.mcodyssey.common.enchantments.effects.tasks.ConflagrateTask
import me.shadowalzazel.mcodyssey.common.enchantments.effects.tasks.FrogFrightTask
import me.shadowalzazel.mcodyssey.common.enchantments.effects.tasks.FrostyFuseTask
import me.shadowalzazel.mcodyssey.common.enchantments.effects.tasks.GravitySingularityTask
import me.shadowalzazel.mcodyssey.util.VectorParticles
import me.shadowalzazel.mcodyssey.util.constants.EffectTags
import me.shadowalzazel.mcodyssey.util.constants.EntityTags
import org.bukkit.Particle
import org.bukkit.Sound
import org.bukkit.attribute.Attribute
import org.bukkit.damage.DamageSource
import org.bukkit.damage.DamageType
import org.bukkit.entity.ArmorStand
import org.bukkit.entity.Bee
import org.bukkit.entity.LivingEntity
import org.bukkit.potion.PotionEffect
import org.bukkit.potion.PotionEffectType
import org.bukkit.scheduler.BukkitRunnable
import org.bukkit.scheduler.BukkitTask
import org.bukkit.entity.EntityType

internal object MeleeHitEffects : EffectsManager, AttackHelper, VectorParticles {
    private val invocativeLastTarget: MutableMap<UUID, UUID> = mutableMapOf()
    private val voidDotStates = mutableMapOf<UUID, VoidDotState>()

    private data class VoidDotState(
        val task: BukkitTask,
        val perTick: Double,
        var ticksRemaining: Int
    )

    private val meleeEffectEnchantmentsMap: Map<String, (MeleeEnchantContext) -> Unit> = mapOf(
        "aerosion_aspect"  to { c -> aerosionAspectEnchantment(c.victim, c.level) },
        "arcane_cell"      to { c -> arcaneCellEnchantment(c.victim, c.level) },
        "asphyxiate"       to { c -> asphyxiateEnchantment(c.victim, c.level) },
        "budding"          to { c -> buddingEnchantment(c.victim, c.level) },
        "buzzy_bees"       to { c -> buzzyBeesEnchantment(c.victim, c.level) },
        "cleave"           to { c -> cleaveEnchantment(c.victim, c.level) },
        "conflagrate"      to { c -> conflagrateEnchantment(c.attacker, c.victim, c.level, c.eventDamage) },
        "decay"            to { c -> decayEnchantment(c.victim, c.level) },
        "dematerialize"    to { c -> dematerializeEnchantment(c.attacker, c.victim, c.eventDamage, c.level) },
        "disarm"           to { c -> disarmEnchantment(c.victim, c.attackPower, c.level) },
        "echo"             to { c -> echoEnchantment(c.attacker, c.victim, c.level) },
        "execution"        to { c -> executionEnchantment(c.attacker, c.victim, c.level) },
        "chain_lightning"  to { c -> chainLightningEnchantment(c.attacker, c.victim, c.eventDamage, c.level) },
        "freezing_aspect"  to { c -> freezingAspectEnchantment(c.victim, c.level) },
        "frog_fright"      to { c -> frogFrightEnchantment(c.attacker, c.victim, c.level) },
        "frosty_fuse"      to { c -> frostyFuseEnchantment(c.victim, c.level) },
        "gravity_well"     to { c -> gravityWellEnchantment(c.attacker, c.victim, c.level) },
        "hemorrhage"       to { c -> hemorrhageEnchantment(c.victim, c.eventDamage, c.level) },
        "invocative"       to { c -> invocativeEnchantment(c.attacker, c.victim, c.eventDamage, c.level) },
        "miscalibrate"     to { c -> miscalibrateEnchantment(c.victim, c.level) },
        "pestilence"       to { c -> pestilenceEnchantment(c.attacker, c.victim, c.level) },
        "swap"             to { c -> swapEnchantment(c.attacker, c.victim, c.level) },
        "whirlwind"        to { c -> whirlwindEnchantment(c.attacker, c.victim, c.eventDamage, c.level) },
    )

    fun handlerFor(id: String): ((MeleeEnchantContext) -> Unit)? = meleeEffectEnchantmentsMap[id]

    private const val VOID_DOT_TICKS = 2 * 10

    private const val VOID_DOT_PERIOD = 10L

    private fun aerosionAspectEnchantment(
        victim: LivingEntity,
        level: Int) {
        with(victim.world) {
            playSound(victim.location, Sound.ENTITY_WIND_CHARGE_THROW, 2.5F, 0.9F)
            spawnParticle(Particle.SMALL_GUST, victim.location, 25, 1.0, 0.5, 1.0)
        }
        victim.applyOdysseyEffect(StatusEffect.AEROSION, 20 * 6, level * 1.0)
    }

    private fun arcaneCellEnchantment(victim: LivingEntity, level: Int) {
        if (victim.scoreboardTags.contains(EffectTags.ARCANE_JAILED)) return
        with(victim) {
            addScoreboardTag(EffectTags.ARCANE_JAILED)
            world.spawnParticle(Particle.WITCH, location, 5, 0.2, 0.2, 0.2)
            val task = ArcaneCellTask(victim, location, level, (2 + (2 * level)) * 20)
            task.runTaskTimer(Odyssey.instance, 5, 5)
        }
    }

    private fun asphyxiateEnchantment(
        victim: LivingEntity,
        level: Int
    ) {
        victim.remainingAir -= 20 * (level * 2)
        victim.world.spawnParticle(Particle.BUBBLE_POP, victim.location, 14, 0.25, 0.25, 0.25)
        victim.velocity = victim.velocity.multiply(0.0)
        if (victim.remainingAir < 20) {
            val damageSource = DamageSource.builder(DamageType.DROWN).build()
            val drownDamage = level * 1.0
            victim.damage(drownDamage, damageSource)
        }
    }

    private fun buddingEnchantment(
        victim: LivingEntity,
        level: Int) {
        with(victim) {
            addOdysseyEffect(EffectTags.ROTTING, 12 * 20, level * 1)
            world.playSound(location, Sound.BLOCK_BIG_DRIPLEAF_TILT_UP, 2.5F, 0.9F)
        }
    }

    private fun buzzyBeesEnchantment(
        victim: LivingEntity,
        level: Int) {
        with(victim) {
            if (!isDead) {
                (world.spawnEntity(victim.location.clone().add((-50..50).random() * 0.1, (30..80).random() * 0.1, (-50..50).random() * 0.1), EntityType.BEE) as Bee).also {
                    it.addPotionEffects(
                        listOf(
                            PotionEffect(PotionEffectType.SPEED, 10 * 20, level - 1),
                            PotionEffect(PotionEffectType.STRENGTH, 10 * 20, level - 1)
                        )
                    )
                    it.target = this@with
                    it.isPersistent = false
                }
            }
            victim.addPotionEffect(PotionEffect(PotionEffectType.FREEZING, 6 * 20, 0))
            world.playSound(location, Sound.BLOCK_HONEY_BLOCK_FALL, 2.5F, 0.9F)
        }
    }

    private fun cleaveEnchantment(victim: LivingEntity, level: Int) {
    }

    private fun conflagrateEnchantment(
        attacker: LivingEntity,
        victim: LivingEntity,
        level: Int,
        damage: Double,
    ) {
        val extraDamage = damage * (level * 0.2)
        val task = ConflagrateTask(victim, extraDamage)
        task.runTaskLater(Odyssey.instance, 30)
    }

    private fun decayEnchantment(victim: LivingEntity, level: Int) {
       victim.addPotionEffect(PotionEffect(PotionEffectType.WITHER, (20 * (level * 4)), 0))
    }

    private fun dematerializeEnchantment(
        attacker: LivingEntity,
        victim: LivingEntity,
        damage: Double,
        level: Int
    ) {
        if (level <= 0) return

        val conversionPct = (level * 0.02)
        val newDotDamage = damage * conversionPct
        if (newDotDamage <= 0.0) return

        val id = victim.uniqueId

        val carryOver = voidDotStates.remove(id)?.let { existing ->
            existing.task.cancel()
            existing.perTick * existing.ticksRemaining
        } ?: 0.0

        val damagePerTick = (carryOver / VOID_DOT_TICKS) + newDotDamage

        val damageSource = DamageSource.builder(DamageType.OUT_OF_WORLD).build()

        val task = object : BukkitRunnable() {
            override fun run() {
                val state = voidDotStates[id]
                if (state == null || victim.isDead || !victim.isValid) {
                    voidDotStates.remove(id)
                    cancel()
                    return
                }

                victim.damage(state.perTick, damageSource)
                with(victim.world) {
                    spawnParticle(Particle.REVERSE_PORTAL, victim.location, 12, 0.4, 0.6, 0.4, 0.02)
                }

                state.ticksRemaining -= 1
                if (state.ticksRemaining <= 0) {
                    voidDotStates.remove(id)
                    cancel()
                }
            }
        }.runTaskTimer(Odyssey.instance, VOID_DOT_PERIOD, VOID_DOT_PERIOD)

        voidDotStates[id] = VoidDotState(task, damagePerTick, VOID_DOT_TICKS)
    }

    private fun disarmEnchantment(victim: LivingEntity, attackPower: Double, level: Int) {
        if (attackPower < 0.9) return
        DisarmListeners.disarm(victim, 20 * (2 + level))
    }

    private fun echoEnchantment(attacker: LivingEntity, victim: LivingEntity, level: Int) {
        if (victim.scoreboardTags.contains(EntityTags.ECHO_STRUCK)) {
            victim.scoreboardTags.remove(EntityTags.ECHO_STRUCK)
            return
        }
        if ((0..100).random() < level * 20) {
            if (!victim.isDead) {
                victim.addScoreboardTag(EntityTags.ECHO_STRUCK)
                attacker.attack(victim)
                with(victim.world) {
                    spawnParticle(
                        Particle.SWEEP_ATTACK,
                        victim.location.clone().add(0.0, 0.25, 0.0),
                        22,
                        0.05,
                        0.05,
                        0.05
                    )
                    playSound(victim.location, Sound.ENTITY_PLAYER_ATTACK_SWEEP, 2.5F, 0.7F)
                }
            }
        }
    }

    private fun executionEnchantment(attacker: LivingEntity, victim: LivingEntity, level: Int) {
        val maxHealth = victim.getAttribute(Attribute.MAX_HEALTH)?.value ?: 20.0
        val threshHold = maxHealth * (0.03 * level)
        if (victim.health < threshHold) {
            victim.world.spawnParticle(Particle.TRIAL_SPAWNER_DETECTION, victim.location, 10, 0.25, 0.25, 0.25)
            victim.health = 0.0
            val damageSource = DamageSource.builder(DamageType.GENERIC_KILL)
                .withCausingEntity(attacker)
                .withDirectEntity(attacker)
                .withDamageLocation(victim.location)
                .build()
            victim.kill(damageSource)
            victim.world.spawnParticle(
                Particle.RAID_OMEN,
                victim.location.clone().add(0.0, 0.5, 0.0),
                20,
                0.05,
                0.05,
                0.05
            )
        }
    }

    private fun chainLightningEnchantment(
        attacker: LivingEntity,
        victim: LivingEntity,
        damage: Double,
        level: Int): Double {
        val maxTargets = 2 + level
        val chainDamage = damage * 0.25
        val chainRadius = 5.0

        val chainTargets = mutableListOf<LivingEntity>()
        chainTargets.add(victim)

        var lastTarget: LivingEntity = victim
        repeat(maxTargets - 1) {
            val nextTarget = lastTarget.world
                .getNearbyLivingEntities(lastTarget.location, chainRadius)
                .filter { entity ->
                    entity != attacker && entity !is ArmorStand && entity !in chainTargets
                }
                .minByOrNull { it.location.distanceSquared(lastTarget.location) }
                ?: return@repeat

            chainTargets.add(nextTarget)
            lastTarget = nextTarget
        }

        val damageSource = DamageSource.builder(DamageType.LIGHTNING_BOLT).build()
        for (i in 1 until chainTargets.size) {
            chainTargets[i].damage(chainDamage, damageSource)
        }

        for (i in 0 until chainTargets.size - 1) {
            val from = chainTargets[i].eyeLocation
            val to = chainTargets[i + 1].eyeLocation
            spawnZigZagLine(Particle.ELECTRIC_SPARK, from, to)
        }

        return chainDamage
    }

    private fun freezingAspectEnchantment(victim: LivingEntity, level: Int) {
        val duration = (20 * 4) * level
        victim.addPotionEffect(PotionEffect(PotionEffectType.FREEZING, duration, 0))
    }

    private fun frogFrightEnchantment(attacker: LivingEntity, victim: LivingEntity, level: Int) {
        victim.also {
            it.velocity.multiply(0.9)
            val pullVector = attacker.location.clone().subtract(it.location).toVector().normalize().multiply(1.1 + (level * 0.1))
            val frogFrightTask = FrogFrightTask(victim, pullVector.multiply(-1.0), level)
            frogFrightTask.runTaskLater(Odyssey.instance, 9)
            it.addPotionEffect(PotionEffect(PotionEffectType.SLOWNESS, 5, 1))
        }

        with(victim.world) {
            spawnParticle(Particle.COMPOSTER, victim.location, 15, 0.25, 0.25, 0.25)
            playSound(victim.location, Sound.ENTITY_FROG_EAT, 2.5F, 0.7F)
        }

    }

    private fun frostyFuseEnchantment(victim: LivingEntity, level: Int) {
        with(victim) {
            if (!scoreboardTags.contains(EffectTags.FROSTY_FUSED)) {
                addScoreboardTag(EffectTags.FROSTY_FUSED)
                val task = FrostyFuseTask(victim, level * 1, 5 * 4)
                task.runTaskTimer(Odyssey.instance, 5, 5)
            }
        }

    }

    private fun gravityWellEnchantment(
        attacker: LivingEntity,
        victim: LivingEntity,
        level: Int
    ) {
        victim.world.playSound(victim.location, Sound.BLOCK_RESPAWN_ANCHOR_CHARGE, 1.75F, 0.3F)
        victim.world.spawnParticle(Particle.WHITE_ASH, victim.location, 55, 1.0, 0.5, 1.0)
        victim.addScoreboardTag(EffectTags.GRAVITY_WELLED)
        val modifier = (level * 1) + 1
        val maxCount = ((level * 2) + 1) * 2
        val task = GravitySingularityTask(victim, attacker, modifier, maxCount)
        task.runTaskTimer(Odyssey.instance, 0, 10)
    }

    private fun hemorrhageEnchantment(
        victim: LivingEntity,
        damage: Double,
        level: Int) {
        victim.world.playSound(victim.location, Sound.BLOCK_NETHER_SPROUTS_PLACE, 2.5F, 0.9F)
        val hemorrhageDamage = damage * 0.03 * level
        victim.applyOdysseyEffect(StatusEffect.HEMORRHAGE, 8 * 20, hemorrhageDamage)
    }

    private fun invocativeEnchantment(
        attacker: LivingEntity,
        victim: LivingEntity,
        damage: Double,
        level: Int, ) {
        val lastTargetId = invocativeLastTarget[attacker.uniqueId]
        if (lastTargetId == null) {
            invocativeLastTarget[attacker.uniqueId] = victim.uniqueId
            return
        }
        else {
            invocativeLastTarget[attacker.uniqueId] = victim.uniqueId
        }

        val lastVictim = attacker.world.getEntity(lastTargetId)
        if (lastVictim != victim && lastVictim != null) {
            lastVictim.world.spawnParticle(Particle.ENCHANTED_HIT, lastVictim.location, 20, 0.02, 0.5, 0.02)
            if (lastVictim is LivingEntity && !lastVictim.isDead) {
                val damageSource = DamageSource.builder(DamageType.MAGIC).build()
                val voidDamage = damage * 0.15F * level
                lastVictim.damage(voidDamage, damageSource)
            }
        }
    }

    private fun miscalibrateEnchantment(victim: LivingEntity, level: Int) {
        victim.maximumNoDamageTicks
        victim.noDamageTicks = 10 - level
        victim.world.spawnParticle(Particle.ENCHANTED_HIT, victim.location, 10, 0.25, 0.25, 0.25)
    }

    private fun pestilenceEnchantment(attacker: LivingEntity, victim: LivingEntity, level: Int) {
        if (victim.activePotionEffects.isEmpty()) return
        val potionEffects = victim.activePotionEffects
        val location = victim.location
        val particle = Particle.ENTITY_EFFECT
        val potency = level * 0.2
        val spreadingEffects = mutableListOf<PotionEffect>()
        for (effect in potionEffects) {
            val color = effect.type.color
            location.world.spawnParticle(particle, location, 13, 0.03, 0.1, 0.03, color)
            val amplifier = effect.amplifier
            val timeInTicks = (effect.duration * potency).toInt()
            spreadingEffects.add(PotionEffect(effect.type, timeInTicks, amplifier))
        }
        val nearbyEntities = location.getNearbyLivingEntities(4.0).filter { it != attacker}
        for (entity in nearbyEntities) {
            entity.addPotionEffects(spreadingEffects)
        }
    }

    private fun swapEnchantment(
        attacker: LivingEntity,
        victim: LivingEntity,
        level: Int
    ) {
        val attackerLocation = attacker.location.clone()
        val oldAttackerDir= attackerLocation.direction.clone()
        val victimLocation = victim.location.clone()
        val oldVictimDir= victimLocation.direction.clone()
        val distance = attackerLocation.distance(victimLocation)

        attacker.teleport(victimLocation)
        attacker.location.direction = oldAttackerDir
        victim.teleport(attackerLocation)
        victim.location.direction = oldVictimDir
    }

    private fun whirlwindEnchantment(
        attacker: LivingEntity,
        victim: LivingEntity,
        damage: Double,
        level: Int
    ) {
        val nearbyEntities = attacker.world.getNearbyLivingEntities(attacker.location, 1.5).filter {
            it != attacker && it != victim
        }
        with(attacker.world) {
            spawnParticle(Particle.GUST, attacker.location, 20, 0.04, 0.04, 0.04)
            playSound(attacker.location, Sound.ENTITY_WIND_CHARGE_THROW, 1.2F, 0.6F)
        }

        val damageSource = DamageSource.builder(DamageType.WIND_CHARGE).build()
        val whirlDamage = damage * (level * 0.4)
        nearbyEntities.forEach {
            it.damage(whirlDamage, damageSource)
            val speed = 0.8 + (0.2 * level)
            val direction = it.location.clone().subtract(attacker.location).toVector().normalize()
            it.velocity = direction.multiply(speed)
        }
    }
}
