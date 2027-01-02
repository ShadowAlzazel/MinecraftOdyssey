package me.shadowalzazel.mcodyssey.common.listeners

import io.papermc.paper.event.server.ServerResourcesReloadedEvent
import me.shadowalzazel.mcodyssey.api.AdvancementManager
import me.shadowalzazel.mcodyssey.common.recipes.RecipeUnlocks
import me.shadowalzazel.mcodyssey.common.recipes.UnlockContext
import me.shadowalzazel.mcodyssey.common.recipes.UnlockTrigger
import me.shadowalzazel.mcodyssey.datagen.RecipeLoader
import org.bukkit.Keyed
import org.bukkit.NamespacedKey
import org.bukkit.entity.Player
import org.bukkit.event.EventHandler
import org.bukkit.event.EventPriority
import org.bukkit.event.Listener
import org.bukkit.event.entity.EntityPickupItemEvent
import org.bukkit.event.inventory.CraftItemEvent
import org.bukkit.event.inventory.FurnaceExtractEvent
import org.bukkit.event.inventory.InventoryAction
import org.bukkit.event.player.PlayerJoinEvent
import org.bukkit.event.player.PlayerRecipeDiscoverEvent
import org.bukkit.inventory.ItemStack

object RecipeListeners : Listener, AdvancementManager {
    private val spectreglassRecipe = NamespacedKey("odyssey", "spectreglass")
    private val spectreglassAdvancement = NamespacedKey("odyssey", "odyssey/craft_spectreglass")


    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    fun onRecipeDiscover(event: PlayerRecipeDiscoverEvent) {
        RecipeUnlocks.onRecipe(event.player, event.recipe, UnlockTrigger.DISCOVER)
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    fun onCraft(event: CraftItemEvent) {
        val player = event.whoClicked as? Player ?: return
        RecipeUnlocks.onItem(player, event.recipe.result, UnlockTrigger.CRAFT, event.recipe)
        if ((event.recipe as? Keyed)?.key != spectreglassRecipe) return
        val result = event.currentItem ?: return
        if (result.isEmpty) return
        val takesResult = when (event.action) {
            InventoryAction.PICKUP_ALL, InventoryAction.PICKUP_HALF, InventoryAction.PICKUP_SOME,
            InventoryAction.PICKUP_ONE, InventoryAction.HOTBAR_SWAP, InventoryAction.HOTBAR_MOVE_AND_READD,
            InventoryAction.DROP_ALL_SLOT, InventoryAction.DROP_ONE_SLOT -> true
            InventoryAction.MOVE_TO_OTHER_INVENTORY -> player.inventory.storageContents.any { slot ->
                slot == null || slot.isEmpty || (slot.isSimilar(result) && slot.amount < slot.maxStackSize)
            }
            else -> false
        }
        if (!takesResult) return

        val ectoplasm = player.server.getAdvancement(LootListeners.ectoplasmAdvancement) ?: return
        if (player.getAdvancementProgress(ectoplasm).isDone) rewardAdvancement(player, spectreglassAdvancement)
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    fun onSmelt(event: FurnaceExtractEvent) {
        RecipeUnlocks.onItem(
            event.player,
            ItemStack(event.itemType, event.itemAmount),
            UnlockTrigger.SMELT,
        )
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    fun onPickup(event: EntityPickupItemEvent) {
        val player = event.entity as? Player ?: return
        if (!RecipeUnlocks.hasRulesFor(UnlockTrigger.PICKUP)) return
        RecipeUnlocks.onItem(player, event.item.itemStack, UnlockTrigger.PICKUP)
    }

    @EventHandler
    fun onResourcesReloaded(event: ServerResourcesReloadedEvent) {
        RecipeLoader().registerMissingRecipes()
    }

    @EventHandler
    fun onJoin(event: PlayerJoinEvent) {
        RecipeUnlocks.dispatch(
            UnlockContext(event.player, UnlockTrigger.JOIN, id = "join", namespace = "odyssey")
        )
    }
}