package me.shadowalzazel.mcodyssey.common.mobs.neutral

import me.shadowalzazel.mcodyssey.common.mobs.base.OdysseyMob
import me.shadowalzazel.mcodyssey.common.mobs.gearNode
import net.kyori.adventure.text.Component
import org.bukkit.Location
import org.bukkit.World
import org.bukkit.attribute.Attribute
import org.bukkit.entity.EntityType
import org.bukkit.entity.WanderingTrader
import org.bukkit.potion.PotionEffect
import org.bukkit.potion.PotionEffectType

internal object DubiousDealer : OdysseyMob(
    "Dubious Dealer",
    "dubious_dealer",
    EntityType.WANDERING_TRADER
) {

    private val dropChances = gearNode { mob, _ ->
        mob.equipment?.also {
            it.helmetDropChance = 0F
            it.chestplateDropChance = 0F
            it.leggingsDropChance = 0F
            it.bootsDropChance = 0F
        }
    }

    override fun spawn(world: World, location: Location): WanderingTrader =
        spawnBase(world, location, gear = dropChances) { mob ->
            mob.addPotionEffect(PotionEffect(PotionEffectType.SPEED, 99999, 2))
            mob.getAttribute(Attribute.MAX_HEALTH)?.baseValue = 40.0
            mob.health = 40.0
            mob.canPickupItems = false
            mob.clearActiveItem()
            mob.customName(Component.text(displayName))
        } as WanderingTrader
}
