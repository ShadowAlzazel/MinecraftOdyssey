package me.shadowalzazel.mcodyssey.common.alchemy

import me.shadowalzazel.mcodyssey.Odyssey
import me.shadowalzazel.mcodyssey.common.alchemy.utility.CauldronFuels
import org.bukkit.Material
import org.bukkit.block.Block
import org.bukkit.block.data.Lightable
import org.bukkit.entity.Item

internal object CauldronManager {
    private val active = mutableMapOf<Block, CauldronBrewTask>()

    fun start(cauldron: Block) {
        if (cauldron in active) return
        val heat = heatAt(cauldron) ?: return
        val drops = dropsIn(cauldron)
        val stacks = drops.map { it.itemStack.clone() }
        val result = CauldronRecipes.allRecipes.firstNotNullOfOrNull { it.resolve(stacks, heat) } ?: return
        val inputs = drops.zip(stacks).map { (entity, stack) -> CauldronBrewTask.Input(entity, stack) }

        val brew = CauldronBrewTask(cauldron, heat, inputs, result) { active.remove(cauldron) }
        brew.runTaskTimer(Odyssey.instance, 1L, CauldronBrewTask.PERIOD_TICKS)
        active[cauldron] = brew
    }

    fun shutdown() {
        active.values.toList().forEach(CauldronBrewTask::abort)
    }

    fun dropsIn(cauldron: Block): List<Item> =
        cauldron.world.getNearbyEntities(cauldron.boundingBox)
            .filterIsInstance<Item>()
            .filter { it.isValid }
            .sortedBy { it.uniqueId }

    fun heatAt(cauldron: Block): Material? {
        val heat = cauldron.getRelative(0, -1, 0)
        if (heat.type !in CauldronFuels.ALL_FUELS || (heat.blockData as? Lightable)?.isLit == false) return null
        return heat.type
    }
}
