package me.shadowalzazel.mcodyssey.common.mobs

import me.shadowalzazel.mcodyssey.util.constants.EntityTags
import org.bukkit.entity.Illager
import org.bukkit.entity.PiglinBrute
import org.bukkit.event.entity.CreatureSpawnEvent
import org.bukkit.inventory.meta.trim.ArmorTrim
import org.bukkit.inventory.meta.trim.TrimMaterial
import org.bukkit.inventory.meta.trim.TrimPattern

internal fun cloneIllagerSanctum(illager: Illager) : Illager {
    return (illager.world.spawnEntity(
        illager.location,
        illager.type,
        CreatureSpawnEvent.SpawnReason.CUSTOM) as Illager).apply {
        isPersistent = true
        removeWhenFarAway = false
        scoreboardTags.addAll(illager.scoreboardTags)
        scoreboardTags.add(EntityTags.CLONED)
        MobFactory.factory.copyAndSetEquipment(this, illager)
    }
}

internal fun clonePiglinBrute(brute: PiglinBrute) : PiglinBrute {
    return (brute.world.spawnEntity(
        brute.location,
        brute.type,
        CreatureSpawnEvent.SpawnReason.CUSTOM) as PiglinBrute).apply {
        isPersistent = true
        removeWhenFarAway = false
        scoreboardTags.addAll(brute.scoreboardTags)
        scoreboardTags.add(EntityTags.CLONED)
        server.scoreboardManager.mainScoreboard.getEntityTeam(brute)?.addEntity(this)
        customName(brute.customName())

        MobFactory.factory.copyAndSetEquipment(this, brute)

        var promoted = true
        var rank = 0
        var trimMaterial: TrimMaterial? = null
        when((0..110).random()) {
            in 0..9 -> {
                trimMaterial = TrimMaterial.NETHERITE
                rank = 4
            }
            in 10..29 -> {
                trimMaterial = TrimMaterial.DIAMOND
                rank = 3
            }
            in 30..59 -> {
                trimMaterial = TrimMaterial.GOLD
                rank = 2
            }
            in 60..100 -> {
                trimMaterial = TrimMaterial.COPPER
                rank = 1
            }
            else -> promoted = false
        }
        if (promoted) {
            val newTrim = ArmorTrim(trimMaterial!!, TrimPattern.SNOUT)
            MobFactory.factory.trimMobArmor(this, newTrim)
            val bonusHealth = (rank * 4.0)
            val bonusDamage = (rank * 1.0)
            MobFactory.factory.setHealthAttribute(this, bonusHealth)
            MobFactory.factory.addAttackAttribute(this, bonusDamage)
        }
        val eMax = maxOf((rank * 5), 1)
        MobFactory.factory.enchantMobWornArmorRandomly(this, 1..eMax)

    }
}