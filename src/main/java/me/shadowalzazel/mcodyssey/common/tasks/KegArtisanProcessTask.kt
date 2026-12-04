package me.shadowalzazel.mcodyssey.common.tasks

import org.bukkit.Material
import org.bukkit.block.Barrel
import org.bukkit.block.Block
import org.bukkit.scheduler.BukkitRunnable

class KegArtisanProcessTask(private val kegBlock: Block) : BukkitRunnable() {

    override fun run() {
        kegFinishedHandler()
        this.cancel()
    }

    private fun kegFinishedHandler() {
        kegBlock.run {
            if (type != Material.BARREL) return
            val kegBottom = location.clone().add(0.0, -1.0, 0.0).block
            if (kegBottom.type != Material.SCAFFOLDING) return
            for (item in (this as Barrel).inventory) {
                if (item.type != Material.SWEET_BERRIES) continue
                if (item.amount != 1) continue
            }


        }
    }

}