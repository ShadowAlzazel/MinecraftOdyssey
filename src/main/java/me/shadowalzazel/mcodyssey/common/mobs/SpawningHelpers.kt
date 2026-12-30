package me.shadowalzazel.mcodyssey.common.mobs

import me.shadowalzazel.mcodyssey.util.constants.EntityTags
import org.bukkit.entity.Illager
import org.bukkit.entity.LivingEntity
import org.bukkit.entity.Mob
import org.bukkit.entity.PiglinBrute
import org.bukkit.inventory.meta.trim.ArmorTrim
import org.bukkit.inventory.meta.trim.TrimMaterial
import org.bukkit.inventory.meta.trim.TrimPattern

private fun cloneEntity(source: LivingEntity, finish: (LivingEntity) -> Unit = {}) =
    EntityNode(type = source.type, prepare = { clone ->
        clone.isPersistent = true
        clone.removeWhenFarAway = false
        clone.scoreboardTags.addAll(source.scoreboardTags)
        clone.addScoreboardTag(EntityTags.CLONED)
    }, finish = finish)

internal fun cloneIllagerSanctum(illager: Illager): Illager {
    val gear = gearNode { clone, _ -> MobEquipment.copyAndSetEquipment(clone, illager) }
    return MobDefinition(cloneEntity(illager), gear).resolve().spawn(illager.world, illager.location) as Illager
}

internal fun clonePiglinBrute(brute: PiglinBrute): PiglinBrute {
    val promotion = when ((0..110).random()) {
        in 0..9 -> 4 to TrimMaterial.NETHERITE
        in 10..29 -> 3 to TrimMaterial.DIAMOND
        in 30..59 -> 2 to TrimMaterial.GOLD
        in 60..100 -> 1 to TrimMaterial.COPPER
        else -> null
    }
    val entity = cloneEntity(brute) { clone ->
        promotion?.let { (rank, _) ->
            MobEquipment.setHealthAttribute(clone, rank * 4.0)
            MobEquipment.addAttackAttribute(clone, rank.toDouble())
        }
        clone.server.scoreboardManager.mainScoreboard.getEntityTeam(brute)?.addEntity(clone)
        clone.customName(brute.customName())
    }
    val gear = gearNode { clone, _ ->
        MobEquipment.copyAndSetEquipment(clone, brute)
        promotion?.let { (_, material) -> MobEquipment.trimMobArmor(clone, ArmorTrim(material, TrimPattern.SNOUT)) }
        val maxLevel = promotion?.let { (rank, _) -> rank * 5 } ?: 1
        MobEquipment.enchantMobWornArmorRandomly(clone, 1..maxLevel)
    }
    return MobDefinition(entity, gear).resolve().spawn(brute.world, brute.location) as PiglinBrute
}
