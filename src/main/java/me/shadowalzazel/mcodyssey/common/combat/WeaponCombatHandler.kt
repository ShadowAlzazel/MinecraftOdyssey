package me.shadowalzazel.mcodyssey.common.combat

import me.shadowalzazel.mcodyssey.util.DataTagManager
import me.shadowalzazel.mcodyssey.util.constants.ItemDataTags
import me.shadowalzazel.mcodyssey.util.constants.WeaponMaps
import org.bukkit.Material
import org.bukkit.attribute.Attribute
import org.bukkit.entity.LivingEntity
import org.bukkit.entity.Player
import org.bukkit.event.entity.EntityDamageByEntityEvent

interface WeaponCombatHandler : AttackHelper, DataTagManager {
    fun weaponBonusEffectsHandler(event: EntityDamageByEntityEvent) {
        val player = event.damager
        if (player !is Player) return
        val victim = event.entity as LivingEntity
        val mainWeapon = player.equipment.itemInMainHand
        val offHandWeapon = player.equipment.itemInOffHand
        val mainWeaponType = mainWeapon.getStringTag(ItemDataTags.TOOL_TYPE)

        val baseCritMultiplier = 1.5
        var critBonus = 0.75  // 75% instead of vanilla 50%

        val isTwoHanding = offHandWeapon.type == Material.AIR
        val hasShield = offHandWeapon.type == Material.SHIELD
        val isMounted = (player.vehicle != null) && (player in player.vehicle!!.passengers)
        val isSneaking = player.isSneaking
        val isCrit = event.isCritical
        val fullAttack = player.attackCooldown > 0.99
        when(mainWeaponType) {
            "sickle" -> {
                val rads = (100 * Math.PI) / 180
            }
            "dagger" -> {
                val rads = (80 * Math.PI) / 180
            }
            "katana" -> {
                critBonus = 0.6
                if (isTwoHanding) {
                }
            }
            "claymore" -> {
                if (isSneaking) {
                    val rads = (90 * Math.PI) / 180
                }
            }
            "saber" -> {
                if (isMounted) event.damage += 2
            }
            "scythe" -> {
                val rads = (150 * Math.PI) / 180
                doWeaponAOESweep(player, victim, event.damage, rads, 4.0)
            }
            "chakram" -> {
                val rads = (175 * Math.PI) / 180
                doWeaponAOESweep(player, victim, event.damage, rads, 1.75)
            }
            "zweihander" -> {
                val rads = (120 * Math.PI) / 180
            }
            "poleaxe" -> {
                val rads = (25 * Math.PI) / 180
            }
            "glaive" -> {
                val rads = (65 * Math.PI) / 180
            }
            "warhammer" -> {
            }
            "spear" -> {
            }
            "halberd" -> {
            }
            "lance" -> {
                if (isMounted && fullAttack) event.damage *= 2.50
            }
            "longaxe" -> {
                if (isTwoHanding && isCrit) {
                    critBonus = 0.75
                }
            }

        }
        if (isCrit) {
            val desiredMultiplier = 1.0 + critBonus
            event.damage *= (desiredMultiplier / baseCritMultiplier)
        }

    }

    fun weaponBonusAttributesHandler(event: EntityDamageByEntityEvent, weapon: String?) {
        if (weapon == null) return
        val attackPower = minOf((event.damager as Player).attackCooldown, 1.0F)
        val victim = event.entity
        if (victim.isDead) return
        if (victim !is LivingEntity) return
        val armor = victim.getAttribute(Attribute.ARMOR)?.value ?: 0.0
        val health = victim.health
        val bludgeoningDamage = WeaponMaps.BLUNT_DAMAGE_MAP[weapon]?.let { minOf(it, armor.div(2))} ?: 0.0
        val laceratingDamage = WeaponMaps.LACERATE_DAMAGE_MAP[weapon]?.let { maxOf(it - armor, 0.0) } ?: 0.0
        val piercingDamage = WeaponMaps.PIERCE_TRUE_DAMAGE_MAP[weapon]?.let { minOf(armor, it) } ?: 0.0
        val cleavingDamage = WeaponMaps.CLEAVE_MAP[weapon] ?: 0.0
        val trueDamage = piercingDamage * attackPower
        if (health < trueDamage) {
            victim.health = 0.0
        } else {
            victim.health -= trueDamage
        }
        event.damage -= trueDamage
        val bonusDamage = attackPower * (laceratingDamage + bludgeoningDamage)
        event.damage += bonusDamage
    }
}