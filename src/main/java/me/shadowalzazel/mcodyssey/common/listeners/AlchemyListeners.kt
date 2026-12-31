package me.shadowalzazel.mcodyssey.common.listeners

import com.destroystokyo.paper.event.player.PlayerLaunchProjectileEvent
import me.shadowalzazel.mcodyssey.common.alchemy.BrewingManager
import me.shadowalzazel.mcodyssey.common.alchemy.CauldronManager
import me.shadowalzazel.mcodyssey.common.alchemy.EngulfingManager
import me.shadowalzazel.mcodyssey.common.alchemy.PotionVial
import org.bukkit.Material
import org.bukkit.entity.EntityType
import org.bukkit.entity.Player
import org.bukkit.entity.ThrownPotion
import org.bukkit.event.EventHandler
import org.bukkit.event.EventPriority
import org.bukkit.event.Listener
import org.bukkit.event.block.CauldronLevelChangeEvent
import org.bukkit.event.entity.EntityCombustByBlockEvent
import org.bukkit.event.inventory.BrewEvent
import org.bukkit.event.player.PlayerItemConsumeEvent

object AlchemyListeners : Listener, EngulfingManager {
    @EventHandler
    fun engulfingListener(event: EntityCombustByBlockEvent) {
        if (event.entityType != EntityType.ITEM) return
        engulfingHandler(event)
    }

    @EventHandler(ignoreCancelled = true)
    fun brewingPotionListener(event: BrewEvent) {
        BrewingManager.complete(event)
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    fun cauldronWaterListener(event: CauldronLevelChangeEvent) {
        if (event.entity !is Player || event.newState.type != Material.WATER_CAULDRON) return
        if (event.reason != CauldronLevelChangeEvent.ChangeReason.BOTTLE_EMPTY &&
            event.reason != CauldronLevelChangeEvent.ChangeReason.BUCKET_EMPTY
        ) return
        CauldronManager.start(event.block)
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    fun discardSavedVialRemainder(event: PlayerItemConsumeEvent) {
        // On Paper the adjusted item goes through the same native finish-use path,
        // including potion effects and the original stack count.
        PotionVial.discardSavedRemainder(event.item)?.let(event::setItem)
    }

    @EventHandler(ignoreCancelled = true)
    fun potionThrowHandler(event: PlayerLaunchProjectileEvent) {
        val potion = event.projectile as? ThrownPotion ?: return
        if (PotionVial.isThrown(event.itemStack)) potion.velocity = potion.velocity.multiply(2.0)
    }
}
