package me.shadowalzazel.mcodyssey.common.listeners

import org.bukkit.Material
import org.bukkit.entity.EntityType
import org.bukkit.event.EventHandler
import org.bukkit.event.Listener
import org.bukkit.event.player.PlayerFishEvent

object FishingListeners : Listener {

    @EventHandler
    fun fishingHandler(event: PlayerFishEvent) {
        when(event.state) {
            PlayerFishEvent.State.BITE -> {
            }
            PlayerFishEvent.State.CAUGHT_FISH -> {
                caughtFish(event)
            }
            PlayerFishEvent.State.CAUGHT_ENTITY -> {
                caughtEntity(event)
            }
            PlayerFishEvent.State.FISHING -> {
                castLine(event)
            }
            else -> {
            }
        }
    }

    private fun caughtEntity(event: PlayerFishEvent) {
        if (event.caught == null) { return }
        val rod = if (event.player.inventory.itemInMainHand.type == Material.FISHING_ROD) {
            event.player.inventory.itemInMainHand
        }
        else {
            event.player.inventory.itemInOffHand
        }
    }

    private fun caughtFish(event: PlayerFishEvent) {
        if (event.caught == null) { return }
        if (event.caught!!.type != EntityType.ITEM) { return }
        val rod = if (event.player.inventory.itemInMainHand.type == Material.FISHING_ROD) {
            event.player.inventory.itemInMainHand
        }
        else {
            event.player.inventory.itemInOffHand
        }
    }

    private fun castLine(event: PlayerFishEvent) {
        val rod = if (event.player.inventory.itemInMainHand.type == Material.FISHING_ROD) {
            event.player.inventory.itemInMainHand
        }
        else {
            event.player.inventory.itemInOffHand
        }

    }

}