@file:Suppress("UnstableApiUsage")

package me.shadowalzazel.mcodyssey.common.enchantments.effects.armor

import com.destroystokyo.paper.event.player.PlayerJumpEvent
import org.bukkit.entity.LivingEntity
import org.bukkit.event.EventHandler
import org.bukkit.event.Listener
import org.bukkit.event.entity.EntityDamageByEntityEvent
import org.bukkit.event.entity.EntityDamageEvent
import org.bukkit.event.entity.EntityRegainHealthEvent
import org.bukkit.event.entity.ProjectileHitEvent
import org.bukkit.event.player.PlayerInputEvent
import org.bukkit.event.player.PlayerItemConsumeEvent
import org.bukkit.event.player.PlayerToggleSneakEvent
import org.bukkit.event.vehicle.VehicleEnterEvent

internal inline fun LivingEntity.forEachArmorEnchant(action: (id: String, level: Int) -> Unit) {
    val eq = equipment ?: return
    for (piece in listOfNotNull(eq.helmet, eq.chestplate, eq.leggings, eq.boots)) {
        if (!piece.hasItemMeta()) continue
        for ((enchant, level) in piece.enchantments) {
            action(enchant.key.key, level)
        }
    }
}

object ArmorListeners : Listener {
    @EventHandler(ignoreCancelled = true)
    fun mainArmorHandler(event: EntityDamageByEntityEvent) = ArmorCombatEffects.apply(event)

    @EventHandler
    fun mainArmorProjectileHandler(event: ProjectileHitEvent) = ArmorUtilityEffects.mainArmorProjectileHandler(event)

    @EventHandler
    fun mainArmorHitHandler(event: EntityDamageEvent) = ArmorUtilityEffects.mainArmorHitHandler(event)

    @EventHandler
    fun mainArmorConsumingHandler(event: PlayerItemConsumeEvent) = ArmorUtilityEffects.mainArmorConsumingHandler(event)

    @EventHandler
    fun passiveRegenHandler(event: EntityRegainHealthEvent) = ArmorUtilityEffects.passiveRegenHandler(event)

    @EventHandler
    fun miscArmorVehicleHandler(event: VehicleEnterEvent) = ArmorMovementEffects.miscArmorVehicleHandler(event)

    @EventHandler
    fun sneakHandler(event: PlayerToggleSneakEvent) = ArmorMovementEffects.sneakHandler(event)

    @EventHandler
    fun jumpHandler(event: PlayerJumpEvent) = ArmorMovementEffects.jumpHandler(event)

    fun playerInputHandler(event: PlayerInputEvent) = ArmorMovementEffects.playerInputHandler(event)
}
