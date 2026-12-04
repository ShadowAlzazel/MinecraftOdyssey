package me.shadowalzazel.mcodyssey.common.listeners

import io.papermc.paper.registry.RegistryAccess
import io.papermc.paper.registry.RegistryKey
import me.shadowalzazel.mcodyssey.api.RegistryTagManager
import me.shadowalzazel.mcodyssey.datagen.RecipeManager
import org.bukkit.NamespacedKey
import org.bukkit.block.Biome
import org.bukkit.entity.Villager
import org.bukkit.event.EventHandler
import org.bukkit.event.Listener
import org.bukkit.event.entity.VillagerAcquireTradeEvent

@Suppress("UnstableApiUsage")
object VillagerListeners : Listener, RegistryTagManager {

    val IS_PLAINS_BIOMES: Collection<Biome>
    val IS_SWAMP_BIOMES: Collection<Biome>
    val IS_DESERT_BIOMES: Collection<Biome>
    val IS_JUNGLE_BIOMES: Collection<Biome>
    val IS_SAVANNA_BIOMES: Collection<Biome>
    val IS_TAIGA_BIOMES: Collection<Biome>
    val IS_SNOW_BIOMES: Collection<Biome>

    val VILLAGE_PARAMETERS = mapOf(
        "plains" to Pair(0.4, 0.8),
        "swamp" to Pair(0.9, 0.2),
        "desert" to Pair(-0.5, 2.0),
        "jungle" to Pair(0.9, 0.95),
        "savanna" to Pair(0.0, 2.0),
        "taiga" to Pair(0.8, 0.25),
        "snow" to Pair(0.4, 0.0)
    )

    init {
        val biomeRegistry = RegistryAccess.registryAccess().getRegistry(RegistryKey.BIOME)
        val getBiomesUsingTag : (String) -> Collection<Biome> = { x ->
            getCollectionFromTag(RegistryKey.BIOME, biomeRegistry.getTag(
                createTagKey(RegistryKey.BIOME, NamespacedKey("minecraft", x))
            ))
        }

        IS_SWAMP_BIOMES = getBiomesUsingTag("has_structure/swamp_hut").toMutableList().also { r ->
            biomeRegistry.get(createOdysseyKey("bayou"))?.let { biome -> r.add(biome) }
        }
        IS_PLAINS_BIOMES = getBiomesUsingTag("has_structure/village_plains")
        IS_DESERT_BIOMES = getBiomesUsingTag("has_structure/village_desert")
        IS_SNOW_BIOMES = getBiomesUsingTag("has_structure/village_snowy")
        IS_JUNGLE_BIOMES = getBiomesUsingTag("is_jungle")
        IS_SAVANNA_BIOMES = getBiomesUsingTag("is_savanna")
        IS_TAIGA_BIOMES = getBiomesUsingTag("is_taiga")

    }


    @EventHandler
    fun villagerLevelUpHandler(event: VillagerAcquireTradeEvent) {
        val villager = if (event.entity is Villager) event.entity as Villager else return
        when (villager.profession) {
            Villager.Profession.WEAPONSMITH -> weaponSmithVillagerHandler(event)
        }
    }


    private fun cartographerVillagerHandler(event: VillagerAcquireTradeEvent) {
        val villager = event.entity as Villager
        if (villager.villagerLevel == 1) {
        }

    }


    private fun weaponSmithVillagerHandler(event: VillagerAcquireTradeEvent) {
        val villager = event.entity as Villager
        if (villager.villagerLevel == 1) {
            if ((0..10).random() <= 3) {
                event.recipe = RecipeManager.merchantRecipes.createPartUpgradeTemplateTrade()
            }
        }

        if (villager.villagerLevel == 3) {
            if ((0..10).random() <= 3) {
                event.recipe = RecipeManager.merchantRecipes.createIronWeaponTrade()
            }
        }
        else if (villager.villagerLevel == 4) {
            if ((0..10).random() <= 4) {
                val viableParts = listOf(listOf("blade", "hilt").random())
                event.recipe = RecipeManager.merchantRecipes.createCustomizedIronWeaponTrade(viableParts)
            }
        }
        else if (villager.villagerLevel == 5) {
            if ((0..10).random() <= 5) {
                val viableParts = listOf("blade", "pommel", "hilt")
                event.recipe = RecipeManager.merchantRecipes.createCustomizedDiamondWeaponTrade(viableParts)
            }
        }

    }




}