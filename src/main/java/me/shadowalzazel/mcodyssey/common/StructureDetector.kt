package me.shadowalzazel.mcodyssey.common

import io.papermc.paper.registry.RegistryAccess
import io.papermc.paper.registry.RegistryKey
import me.shadowalzazel.mcodyssey.Odyssey
import me.shadowalzazel.mcodyssey.api.RegistryTagManager
import me.shadowalzazel.mcodyssey.util.StructureHelper
import org.bukkit.NamespacedKey
import org.bukkit.generator.structure.Structure
import org.bukkit.potion.PotionEffect
import org.bukkit.potion.PotionEffectType
import org.bukkit.scheduler.BukkitRunnable

class StructureDetector(val odyssey: Odyssey) : BukkitRunnable(), StructureHelper, RegistryTagManager {

    private val structures = RegistryAccess.registryAccess().getRegistry(RegistryKey.STRUCTURE)
    private val shadowChambers: Structure? = find("shadow_chambers")

    private fun find(name: String): Structure? =
        structures.get(NamespacedKey(odyssey, name)).also {
            if (it == null) odyssey.logger.warning("Structure odyssey:$name not found; is the datapack installed in the world?")
        }

    override fun run() {
        val shadowChambers = shadowChambers ?: return
        for (player in odyssey.edge.players) {
            if (entityInsideStructure(player, shadowChambers)) {
                player.addPotionEffect(PotionEffect(PotionEffectType.DARKNESS, 15 * 20, 0))
                player.addPotionEffect(PotionEffect(PotionEffectType.MINING_FATIGUE, 15 * 20, 1))
            }
        }
    }
}