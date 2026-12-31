@file:Suppress("UnstableApiUsage")

package me.shadowalzazel.mcodyssey.common.enchantments.effects.armor

import io.papermc.paper.entity.LookAnchor
import kotlin.math.absoluteValue
import me.shadowalzazel.mcodyssey.Odyssey
import me.shadowalzazel.mcodyssey.common.combat.DamageMods
import me.shadowalzazel.mcodyssey.util.constants.EntityTags
import me.shadowalzazel.mcodyssey.util.constants.EntityTags.getIntTag
import me.shadowalzazel.mcodyssey.util.constants.EntityTags.removeTag
import org.bukkit.Material
import org.bukkit.Particle
import org.bukkit.Sound
import org.bukkit.attribute.Attribute
import org.bukkit.damage.DamageSource
import org.bukkit.damage.DamageType
import org.bukkit.entity.LivingEntity
import org.bukkit.entity.Mob
import org.bukkit.entity.Player
import org.bukkit.event.entity.EntityDamageByEntityEvent
import org.bukkit.event.entity.EntityDamageEvent
import org.bukkit.potion.PotionEffect
import org.bukkit.potion.PotionEffectType
import org.bukkit.entity.Creature

internal object ArmorCombatEffects {
    private data class ArmorEnchantContext(
        val event: EntityDamageByEntityEvent,
        val holder: LivingEntity,
        val opponent: LivingEntity,
        val level: Int,
        val mods: DamageMods,
        val bonusImmunityTime: MutableList<Int>,
    )

    private val armorDefenseEnchantmentsMap: Map<String, (ArmorEnchantContext) -> Unit> = mapOf(
        "antibonk"   to { c -> c.mods.percent -= antibonkEnchantment(c.event.isCritical, c.level) },
        "relentless" to { c -> c.mods.percent -= relentlessEnchantment(c.holder, c.level) },
        "blurcise"   to { c -> c.mods.percent -= blurciseEnchantment(c.holder, c.level) },
        "brawler"    to { c -> c.mods.percent -= brawlerArmorEnchantment(c.holder, c.level) },

        "reckless"   to { c -> c.mods.percent += recklessDefenderEnchantment(c.level) },

        "root_boots" to { c -> c.mods.flat -= rootBootsDefenseHandler(c.holder, c.level).toFloat() },

        "illumineye"       to { c -> illumineyeEnchantment(c.opponent, c.holder, c.level) },
        "opticalization"   to { c -> opticalizationHitEnchantment(c.holder, c.opponent, c.level) },
        "sslither_ssight"  to { c -> sslitherSsightEnchantment(c.opponent, c.holder, c.level) },
        "veiled_in_shadow" to { c -> veiledInShadowEnchantment(c.holder, c.level, c.bonusImmunityTime) },
        "black_rose"       to { c -> stxRoseHitEnchantment(c.opponent, c.level) },
        "ignore_pain"      to { c -> ignorePainEnchantment(c.holder, c.level) },
        "molten_core"      to { c -> moltenCoreEnchantment(c.holder, c.opponent, c.level) },
        "untouchable"      to { c -> untouchableEnchantment(c.holder, c.bonusImmunityTime) },
        "cowardice"        to { c -> cowardiceEnchantment(c.opponent, c.holder, c.level) },
        "sporeful"         to { c -> sporefulEnchantment(c.holder, c.level) },
        "squidify"         to { c -> squidifyEnchantment(c.holder, c.level) },
    )

    private val armorAttackEnchantmentsMap: Map<String, (ArmorEnchantContext) -> Unit> = mapOf(
        "vigor"            to { c -> c.mods.percent += vigorEnchantment(c.holder, c.level) },
        "reckless"         to { c -> c.mods.percent += recklessAttackerEnchantment(c.level) },

        "mandiblemania"    to { c -> mandiblemaniaEnchantment(c.holder, c.level) },
        "opticalization"   to { c -> opticalizationHitEnchantment(c.opponent, c.holder, c.level) },
        "illumineye"       to { c -> illumineyeEnchantment(c.opponent, c.holder, c.level) },
        "static_socks"     to { c -> staticSocksAttackEnchantment(c.holder, c.opponent, c.level)}
    )


    private fun processArmor(
        holder: LivingEntity,
        opponent: LivingEntity,
        event: EntityDamageByEntityEvent,
        map: Map<String, (ArmorEnchantContext) -> Unit>,
        mods: DamageMods,
        bonusImmunityTime: MutableList<Int>,
    ) {
        holder.forEachArmorEnchant { id, level ->
            map[id]?.invoke(ArmorEnchantContext(event, holder, opponent, level, mods, bonusImmunityTime))
        }
    }

    fun apply(event: EntityDamageByEntityEvent) {
        if (event.damager !is LivingEntity) return
        if (event.entity !is LivingEntity) return
        if (event.cause != EntityDamageEvent.DamageCause.ENTITY_ATTACK) return

        val attacker = event.damager as LivingEntity
        val defender = event.entity as LivingEntity
        val bonusImmunityTime = mutableListOf(0)
        defender.maximumNoDamageTicks = 20

        val atkMods = DamageMods()
        val defMods = DamageMods()

        processArmor(attacker, defender, event, armorAttackEnchantmentsMap, atkMods, bonusImmunityTime)
        processArmor(defender, attacker, event, armorDefenseEnchantmentsMap, defMods, bonusImmunityTime)

        if (bonusImmunityTime[0] > 0) {
            val immunityTicks = bonusImmunityTime[0]
            defender.maximumNoDamageTicks = 20 + immunityTicks
            defender.noDamageTicks = 10 + immunityTicks
        }

        event.damage = defMods.applyTo(atkMods.applyTo(event.damage))
    }


    private fun antibonkEnchantment(
        isCrit: Boolean,
        level: Int,
    ): Float {
        return if (isCrit) {
            (level * 0.1F)
        } else {
            0.0F
        }
    }

    private fun relentlessEnchantment(
        defender: LivingEntity,
        level: Int): Float {
        val maxHealth = defender.getAttribute(Attribute.MAX_HEALTH)?.value ?: 20.0
        val currentHealthPercent = defender.health / maxHealth
        if (currentHealthPercent <= 0.4) {
            return (level * 0.05).toFloat()
        }
        return 0.0F
    }

    private fun blurciseEnchantment(
        defender: LivingEntity,
        level: Int,
    ): Float {
        val isMoving = defender.velocity.length() > 0.105 || defender.forwardsMovement.absoluteValue > 0.04
        if (isMoving) {
            return (level * 0.08).toFloat()
        }
        return 0.0F
    }

    private fun brawlerArmorEnchantment(
        defender: LivingEntity,
        level: Int
    ) : Float {
        return if (defender.location.getNearbyLivingEntities(4.0).size >= 4) {
            (0.03F * level)
        } else {
            0.0F
        }
    }

    private fun recklessDefenderEnchantment(
        level: Int
    ): Float {
        return (level * 0.05).toFloat()
    }

    private fun rootBootsDefenseHandler(defender: LivingEntity, level: Int): Double {
        if (defender.isSwimming) return 1.0
        if (defender.isRiptiding) return 1.0

        val rootBlocks = listOf(Material.DIRT, Material.ROOTED_DIRT, Material.COARSE_DIRT,
            Material.MANGROVE_ROOTS, Material.MUDDY_MANGROVE_ROOTS, Material.MUD,
            Material.FARMLAND, Material.GRASS_BLOCK, Material.MYCELIUM)

        val blockUnder = defender.location.clone().add(0.0, -1.0, 0.0).block
        val blockValue = if (blockUnder.type in rootBlocks) { level.toDouble() } else { 0.0 }
        val shiftValue = if (defender.scoreboardTags.contains(EntityTags.ROOT_BOOTS_ROOTED)) { level.toDouble() } else { 0.0 }

        return blockValue + shiftValue
    }

    private fun illumineyeEnchantment(
        attacker: LivingEntity,
        defender: LivingEntity,
        level: Int) {
        if (!attacker.hasLineOfSight(defender)) return
        if (!defender.hasLineOfSight(attacker)) return
        attacker.addPotionEffect(
            PotionEffect(PotionEffectType.GLOWING, (3 + (level * 2)) * 20, 0))
    }

    private fun opticalizationHitEnchantment(
        defender: LivingEntity,
        attacker: LivingEntity,
        level: Int) {
        if (defender.location.distance(attacker.location) > (level * 2.0)) return
        when (defender) {
            is Mob -> {
                defender.lookAt(attacker)
            }
            is Player -> {
                defender.lookAt(attacker, LookAnchor.EYES, LookAnchor.EYES)
            }
        }
        when (attacker) {
            is Mob -> {
                attacker.lookAt(defender)
            }
            is Player -> {
            }
        }

    }

    private fun sslitherSsightEnchantment(
        attacker: LivingEntity,
        defender: LivingEntity,
        level: Int) {
        if (!attacker.hasLineOfSight(defender)) return
        if (!defender.hasLineOfSight(attacker)) return
        if (!defender.hasLineOfSight(attacker.eyeLocation)) return
        val inFrontOfTarget = attacker.eyeLocation.direction.angle(defender.eyeLocation.direction) > 1.5708
        if (!inFrontOfTarget) return
        attacker.addPotionEffect(PotionEffect(PotionEffectType.SLOWNESS, (level) * 10, 6))
    }

    private fun veiledInShadowEnchantment(
        defender: LivingEntity,
        level: Int,
        bonusImmunityTime: MutableList<Int>) {
        val location = defender.location
        val shadowLevelBlock = 10 + level - defender.location.block.lightFromBlocks
        val shadowLevelSky = 10 + level - defender.location.block.lightFromSky

        val lightLevel = if (location.world == Odyssey.instance.overworld) {
            if (location.world.isDayTime) {
                minOf(shadowLevelSky, shadowLevelBlock)
            } else {
                shadowLevelBlock
            }
        } else {
            shadowLevelBlock
        }

        val shadowTicks = maxOf(lightLevel, 0)
        if (shadowTicks > 0) {
            bonusImmunityTime[0] += shadowTicks
        }
    }

    private fun stxRoseHitEnchantment(
        attacker: LivingEntity,
        level: Int
    ) {
        attacker.addPotionEffect(
            PotionEffect(
                PotionEffectType.WITHER,
                (4 * level) * 20,
                1
            )
        )
    }

    private fun ignorePainEnchantment(
        defender: LivingEntity,
        level: Int) {

        defender.noDamageTicks = 11 - (level * 2)
        if (!defender.hasPotionEffect(PotionEffectType.ABSORPTION)) {
            defender.addPotionEffect(
                PotionEffect(
                    PotionEffectType.ABSORPTION,
                    (5 - level) * 20,
                    0
                )
            )
        }
    }

    private fun moltenCoreEnchantment(
        defender: LivingEntity,
        attacker: LivingEntity,
        level: Int
    ) {
        if (defender.fireTicks > 20 && defender.fireTicks <= (20 * 20)) {
            attacker.fireTicks += ((level * 4) * 20) * 2
        } else {
            attacker.fireTicks += (level * 4) * 20
        }
    }

    private fun untouchableEnchantment(
        defender: LivingEntity,
        bonusImmunityTime: MutableList<Int>
    ) {
        bonusImmunityTime[0] += 10
    }

    private fun cowardiceEnchantment(
        attacker: LivingEntity,
        defender: LivingEntity,
        enchantmentStrength: Int
    ) {
        defender.addPotionEffect(
            PotionEffect(
                PotionEffectType.SPEED,
                6 * 20,
                enchantmentStrength
            )
        )
        if (attacker.location.distance(defender.location) <= 5.0) {
            defender.location.clone().subtract(attacker.location).toVector().normalize().multiply(1.6)
        }
    }

    private fun sporefulEnchantment(defender: LivingEntity, level: Int) {
        defender.world.getNearbyLivingEntities(defender.location, level.toDouble() * 0.75)
            .forEach {
                if (it != defender) {
                    it.addPotionEffects(
                        listOf(
                            PotionEffect(PotionEffectType.POISON, ((level * 2) + 2) * 20, 0),
                            PotionEffect(PotionEffectType.NAUSEA, ((level * 2) + 2) * 20, 0),
                        )
                    )
                }
            }
        with(defender.world) {
            spawnParticle(Particle.FALLING_SPORE_BLOSSOM, defender.location, 45, 1.0, 0.5, 1.0)
        }
    }

    private fun squidifyEnchantment(defender: LivingEntity, level: Int) {
        defender.world.getNearbyLivingEntities(defender.location, level.toDouble() * 0.75)
            .forEach {
                if (it != defender) {
                    it.addPotionEffects(
                        listOf(
                            PotionEffect(PotionEffectType.BLINDNESS, (1 + level) * 20, 1),
                            PotionEffect(PotionEffectType.SLOWNESS, (1 + level) * 20, 0)
                        )
                    )
                    if (it is Creature) {
                        it.pathfinder.stopPathfinding()
                        it.target = null
                    }
                }
            }
        with(defender.world) {
            spawnParticle(Particle.SQUID_INK, defender.location, 85, 0.75, 0.5, 0.75)
            spawnParticle(Particle.LARGE_SMOKE, defender.location, 85, 1.0, 0.5, 1.0)
        }
    }

    private fun vigorEnchantment(
        attacker: LivingEntity,
        level: Int): Float {
        val maxHealth = attacker.getAttribute(Attribute.MAX_HEALTH)?.value ?: 20.0
        val currentHealthPercent = attacker.health / maxHealth
        if (currentHealthPercent >= 0.60) {
            return (level * 0.04).toFloat()
        }
        return 0.0F
    }

    private fun recklessAttackerEnchantment(
        level: Int
    ): Float {
        return (level * 0.05).toFloat()
    }

    private fun mandiblemaniaEnchantment(
        entity: LivingEntity,
        level: Int
    ) {
        if (entity is Player) {
            entity.saturation += (20.0 * (level * 0.02)).toFloat()
        }
    }

    private fun staticSocksAttackEnchantment(
        attacker: LivingEntity,
        victim: LivingEntity,
        level: Int
    ) {
        if (!attacker.scoreboardTags.contains(EntityTags.STATIC_SOCKS_CHARGING)) return
        val charge = attacker.getIntTag(EntityTags.STATIC_SOCKS_CHARGE)!!
        attacker.removeTag(EntityTags.STATIC_SOCKS_CHARGE)
        attacker.removeScoreboardTag(EntityTags.STATIC_SOCKS_CHARGING)
        attacker.world.spawnParticle(Particle.ELECTRIC_SPARK, attacker.location, charge * 3, 0.7, 0.5, 0.7)
        attacker.world.playSound(attacker.location, Sound.ENTITY_LIGHTNING_BOLT_THUNDER, 1.5F, 4.5F)
        val damageSource = DamageSource.builder(DamageType.LIGHTNING_BOLT).build()
        victim.damage(level * 1.0, damageSource)
    }
}
