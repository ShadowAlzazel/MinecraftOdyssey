package me.shadowalzazel.mcodyssey.common.items.custom

import me.shadowalzazel.mcodyssey.common.items.Item
import me.shadowalzazel.mcodyssey.util.DataTagManager
import org.bukkit.FluidCollisionMode
import org.bukkit.GameMode
import org.bukkit.NamespacedKey
import org.bukkit.attribute.Attribute
import org.bukkit.entity.BlockDisplay
import org.bukkit.entity.Player
import org.bukkit.event.Event
import org.bukkit.event.EventHandler
import org.bukkit.event.EventPriority
import org.bukkit.event.Listener
import org.bukkit.event.block.Action
import org.bukkit.event.block.BlockDropItemEvent
import org.bukkit.event.player.PlayerInteractEvent
import org.bukkit.inventory.EquipmentSlot
import org.bukkit.persistence.PersistentDataType
import org.bukkit.util.BoundingBox

internal object SpectreglassChisel : Listener, DataTagManager {
    private val imprintKey = NamespacedKey("odyssey", "spectreglass_imprint")

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    fun leaveImprint(event: BlockDropItemEvent) {
        val player = event.player
        if (player.inventory.itemInMainHand.getItemNameFromData() != Item.SPECTREGLASS_CHISEL.name) return

        val block = event.block
        val original = event.blockState.blockData
        if (original.material.isAir || original.material == block.type || (!block.isEmpty && !block.isLiquid)) return

        val anchor = block.location
        val world = block.world
        val existing = world.getNearbyEntities(anchor.clone().add(0.5, 0.5, 0.5), 0.75, 0.75, 0.75)
            .filterIsInstance<BlockDisplay>()
            .firstOrNull { it.isImprint() && it.location.distanceSquared(anchor) < 0.01 }

        if (existing != null) {
            existing.block = original
        } else {
            val display = world.spawn(anchor, BlockDisplay::class.java) {
                it.block = original
                it.isPersistent = true
                it.persistentDataContainer.set(imprintKey, PersistentDataType.BYTE, 1.toByte())
            }
            if (!display.isValid) return
        }
        if (player.gameMode != GameMode.CREATIVE) player.damageItemStack(EquipmentSlot.HAND, 1)
    }

    @EventHandler(priority = EventPriority.HIGH)
    fun removeImprint(event: PlayerInteractEvent) {
        if (event.hand != EquipmentSlot.HAND || !event.player.isSneaking ||
            event.item?.getItemNameFromData() != Item.SPECTREGLASS_CHISEL.name
        ) return
        when (event.action) {
            Action.RIGHT_CLICK_AIR -> Unit
            Action.RIGHT_CLICK_BLOCK -> if (event.useInteractedBlock() == Event.Result.DENY) return
            else -> return
        }

        val imprint = targetImprint(event.player) ?: return
        event.setUseInteractedBlock(Event.Result.DENY)
        event.setUseItemInHand(Event.Result.DENY)
        imprint.remove()
    }

    private fun targetImprint(player: Player): BlockDisplay? {
        val eye = player.eyeLocation
        val start = eye.toVector()
        val direction = eye.direction
        val world = player.world
        val reach = player.getAttribute(Attribute.BLOCK_INTERACTION_RANGE)?.value ?: 4.5
        val obstruction = world.rayTraceBlocks(eye, direction, reach, FluidCollisionMode.NEVER, true)
        val visibleReach = obstruction?.hitPosition?.distance(start)?.coerceAtMost(reach) ?: reach
        val search = visibleReach + 1.0

        // Display entities have no hitbox. Target the occupied block cell without adding collision.
        return world.getNearbyEntities(eye, search, search, search)
            .asSequence()
            .filterIsInstance<BlockDisplay>()
            .filter { it.isImprint() }
            .mapNotNull { display ->
                val pos = display.location
                val cell = BoundingBox(pos.x, pos.y, pos.z, pos.x + 1, pos.y + 1, pos.z + 1)
                cell.rayTrace(start, direction, visibleReach)?.let { display to it.hitPosition.distanceSquared(start) }
            }
            .minByOrNull { it.second }
            ?.first
    }

    private fun BlockDisplay.isImprint(): Boolean =
        persistentDataContainer.has(imprintKey, PersistentDataType.BYTE)
}
