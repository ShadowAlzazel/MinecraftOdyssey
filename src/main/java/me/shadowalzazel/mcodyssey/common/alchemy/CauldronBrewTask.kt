@file:Suppress("UnstableApiUsage")

package me.shadowalzazel.mcodyssey.common.alchemy

import io.papermc.paper.datacomponent.DataComponentTypes
import me.shadowalzazel.mcodyssey.api.AdvancementManager
import org.bukkit.Material
import org.bukkit.Particle
import org.bukkit.Sound
import org.bukkit.block.Block
import org.bukkit.block.data.Levelled
import org.bukkit.entity.Item
import org.bukkit.inventory.ItemStack
import org.bukkit.scheduler.BukkitRunnable

internal class CauldronBrewTask(
    private val cauldron: Block,
    private val heat: Material,
    private val inputs: List<Input>,
    private val result: ItemStack,
    private val release: () -> Unit,
) : BukkitRunnable(), AdvancementManager {
    data class Input(val entity: Item, val stack: ItemStack)

    private val location = cauldron.location.toCenterLocation().add(0.0, 0.15, 0.0)
    private val reserved = mutableListOf<ItemStack>()
    private var elapsedTicks = 0L
    private var stopped = false

    override fun run() {
        try {
            if (!isHeatedWaterCauldron()) {
                abort()
                return
            }
            if (elapsedTicks == 0L && !reserveIngredients()) {
                abort()
                return
            }
            if (elapsedTicks >= BREW_TICKS) {
                finish()
                return
            }

            cauldron.world.spawnParticle(Particle.BUBBLE, location.clone().add(0.0, 0.25, 0.0), 5, 0.45, 0.25, 0.45)
            cauldron.world.spawnParticle(Particle.BUBBLE_POP, location, 1, 0.25, 0.18, 0.25)
            elapsedTicks += PERIOD_TICKS
        } catch (failure: RuntimeException) {
            abort()
            throw failure
        }
    }

    fun abort() {
        if (stopped) return
        stop()
        for (stack in reserved) cauldron.world.dropItem(location.clone().add(0.0, 0.65, 0.0), stack)
        reserved.clear()
    }

    private fun reserveIngredients(): Boolean {
        val current = CauldronManager.dropsIn(cauldron)
        if (current.map(Item::getUniqueId) != inputs.map { it.entity.uniqueId } ||
            current.zip(inputs).any { (entity, input) -> entity.itemStack != input.stack }
        ) return false

        for (input in inputs) {
            input.entity.remove()
            reserved.add(input.stack)
        }
        return true
    }

    private fun isHeatedWaterCauldron(): Boolean =
        cauldron.type == Material.WATER_CAULDRON && CauldronManager.heatAt(cauldron) == heat

    private fun finish() {
        val world = cauldron.world
        val output = world.dropItem(location.clone().add(0.0, 0.5, 0.0), result)
        val level = cauldron.blockData as? Levelled
        if (!output.isValid || level == null || !isHeatedWaterCauldron()) {
            if (output.isValid) output.remove()
            abort()
            return
        }

        try {
            if (level.level > 1) {
                level.level -= 1
                cauldron.blockData = level
            } else {
                cauldron.type = Material.CAULDRON
            }
        } catch (failure: RuntimeException) {
            output.remove()
            throw failure
        }
        reserved.clear()
        stop()

        rewardAdvancement(cauldron.location.getNearbyPlayers(3.0).toList(), "odyssey/cauldron_alchemy")
        world.playSound(location, Sound.BLOCK_BREWING_STAND_BREW, 2.5F, 0.5F)
        world.spawnParticle(Particle.WITCH, location, 15, 0.25, 0.25, 0.25)
        result.getData(DataComponentTypes.POTION_CONTENTS)?.customColor()?.let { color ->
            world.spawnParticle(Particle.ENTITY_EFFECT, location, 20, 0.03, 0.1, 0.03, color)
        }
    }

    private fun stop() {
        stopped = true
        cancel()
        release()
    }

    companion object {
        const val PERIOD_TICKS = 2L
        private const val BREW_TICKS = 10L * 20L
    }
}
