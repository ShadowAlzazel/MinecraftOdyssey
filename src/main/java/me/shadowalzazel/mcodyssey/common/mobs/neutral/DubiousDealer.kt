package me.shadowalzazel.mcodyssey.common.mobs.neutral

import me.shadowalzazel.mcodyssey.common.mobs.base.OdysseyMob
import net.kyori.adventure.text.Component
import org.bukkit.Location
import org.bukkit.World
import org.bukkit.attribute.Attribute
import org.bukkit.entity.EntityType
import org.bukkit.entity.WanderingTrader
import org.bukkit.potion.PotionEffect
import org.bukkit.potion.PotionEffectType

object DubiousDealer : OdysseyMob(
    "Dubious Dealer",
    "dubious_dealer",
    EntityType.WANDERING_TRADER
) {

    override fun spawn(world: World, location: Location): WanderingTrader {
        return (spawnBase(world, location) as WanderingTrader).apply {
            addPotionEffects(listOf(
                PotionEffect(PotionEffectType.SPEED, 99999, 2)
            ))
            getAttribute(Attribute.MAX_HEALTH)?.baseValue = 40.0
            health = 40.0
            canPickupItems = false
            clearActiveItem()
            customName(Component.text(this@DubiousDealer.displayName))
            equipment.also {
                it.helmetDropChance = 0F
                it.chestplateDropChance = 0F
                it.leggingsDropChance = 0F
                it.bootsDropChance = 0F
            }
        }
    }

}