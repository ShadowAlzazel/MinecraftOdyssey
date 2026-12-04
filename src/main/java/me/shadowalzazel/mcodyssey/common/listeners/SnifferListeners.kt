package me.shadowalzazel.mcodyssey.common.listeners

import me.shadowalzazel.mcodyssey.util.DataTagManager
import me.shadowalzazel.mcodyssey.util.constants.EntityTags
import me.shadowalzazel.mcodyssey.util.constants.ItemDataTags
import org.bukkit.Material
import org.bukkit.Particle
import org.bukkit.Sound
import org.bukkit.entity.EntityType
import org.bukkit.entity.Sniffer
import org.bukkit.event.EventHandler
import org.bukkit.event.Listener
import org.bukkit.event.block.BlockPlaceEvent
import org.bukkit.event.entity.EntityDropItemEvent
import org.bukkit.event.player.PlayerInteractAtEntityEvent

object SnifferListeners : Listener, DataTagManager {
    @EventHandler
    fun enableSnifferDigArchaic(event: PlayerInteractAtEntityEvent) {
        if (event.rightClicked.type != EntityType.SNIFFER) return
        val hand = event.player.equipment!!.itemInMainHand
        val snifferFood = listOf(Material.BEETROOT_SEEDS, Material.BROWN_MUSHROOM)
        if (hand.type !in snifferFood) return
        val sniffer = event.rightClicked as Sniffer
        val biome = sniffer.world.getBiome(sniffer.location)
        println("Key: " + biome.key)
        println("T-Key: " + biome.translationKey())
        println("State:" + sniffer.state)
        if (sniffer.canDig() && sniffer.state != Sniffer.State.FEELING_HAPPY) {
            sniffer.state = Sniffer.State.FEELING_HAPPY
            with(sniffer.world) {
                spawnParticle(Particle.HEART, sniffer.location, 10, 0.5, 0.5, 0.5)
                spawnParticle(Particle.COMPOSTER, sniffer.location, 10, 0.5, 0.5, 0.5)
                playSound(sniffer.location, Sound.ENTITY_SNIFFER_HAPPY, 1.2F, 0.5F)
            }
            sniffer.addScoreboardTag(EntityTags.CAN_DIG_BIOME_SEEDS)

        }
    }

    @EventHandler
    fun snifferDigDrop(event: EntityDropItemEvent) {
        if (event.entity.type != EntityType.SNIFFER) return
        val sniffer = event.entity as Sniffer
        if (!sniffer.scoreboardTags.contains(EntityTags.CAN_DIG_BIOME_SEEDS)) return
    }

    @EventHandler
    fun placeSeed(event: BlockPlaceEvent) {
        if (event.player.equipment!!.itemInMainHand.type != Material.WHEAT_SEEDS) return
        val archaicSeed = event.player.equipment!!.itemInMainHand
        if (!archaicSeed.hasItemMeta()) return
        if (!archaicSeed.hasTag(ItemDataTags.IS_ARCHAIC_SEED)) return
        if (event.blockAgainst.type != Material.FARMLAND) return
        println("PASSED EVENT CHECK")
        event.player.performCommand("place_feature_archaic_seed")
    }

}