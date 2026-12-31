@file:Suppress("UnstableApiUsage")

package me.shadowalzazel.mcodyssey.common.enchantments.effects

import io.papermc.paper.datacomponent.DataComponentTypes
import me.shadowalzazel.mcodyssey.common.combat.AttackHelper
import me.shadowalzazel.mcodyssey.common.enchantments.registry.EnchantmentManager
import me.shadowalzazel.mcodyssey.common.items.Item as OdysseyItem
import org.bukkit.Material
import org.bukkit.entity.Item
import org.bukkit.entity.LivingEntity
import org.bukkit.entity.Player
import org.bukkit.event.EventHandler
import org.bukkit.event.Listener
import org.bukkit.event.player.PlayerFishEvent
import org.bukkit.inventory.EquipmentSlot
import org.bukkit.inventory.ItemStack
import org.bukkit.potion.PotionType
import org.bukkit.util.Vector

internal object FishingEnchantments : Listener, EnchantmentManager, AttackHelper {
    private val junk = setOf(
        Material.BAMBOO, Material.BONE, Material.BOWL, Material.INK_SAC, Material.LEATHER,
        Material.LEATHER_BOOTS, Material.LILY_PAD, Material.ROTTEN_FLESH,
        Material.STICK, Material.STRING, Material.TRIPWIRE_HOOK,
    )
    private val customGems by lazy {
        listOf(
            OdysseyItem.ALEXANDRITE, OdysseyItem.JOVIANITE, OdysseyItem.NEPTUNIAN,
            OdysseyItem.JADE, OdysseyItem.KUNZITE, OdysseyItem.RUBY,
        )
    }

    @EventHandler(ignoreCancelled = true)
    fun onFish(event: PlayerFishEvent) {
        val inventory = event.player.inventory
        val hand = event.hand
        val rod = when (hand) {
            EquipmentSlot.HAND -> inventory.itemInMainHand
            EquipmentSlot.OFF_HAND -> inventory.itemInOffHand
            null -> listOf(inventory.itemInMainHand, inventory.itemInOffHand).singleOrNull {
                it.type == Material.FISHING_ROD
            } ?: return
            else -> return
        }
        if (rod.type != Material.FISHING_ROD) return

        when (event.state) {
            PlayerFishEvent.State.FISHING -> {
                getNamedEnchantment("lengthy_line")?.let { enchantment ->
                    val level = rod.getEnchantmentLevel(enchantment)
                    if (level > 0) event.hook.velocity = event.hook.velocity.multiply(1.0 + 0.5 * level)
                }
            }
            PlayerFishEvent.State.CAUGHT_FISH -> {
                val caught = event.caught as? Item ?: return
                for ((enchantment, level) in rod.enchantments) {
                    when (enchantment.getNameId()) {
                        "scourer" -> if (isJunk(caught.itemStack)) caught.itemStack = gem(level)
                        "wisdom_of_the_deep" -> event.expToDrop *= level + 1
                    }
                }
            }
            PlayerFishEvent.State.CAUGHT_ENTITY -> {
                val caught = event.caught as? LivingEntity ?: return
                for ((enchantment, level) in rod.enchantments) {
                    when (enchantment.getNameId()) {
                        "bomb_ob" -> bombOb(caught, level)
                        "hook_shot" -> hookShot(event.player, caught, level)
                        "yank" -> {
                            val pull = event.player.location.toVector().subtract(event.hook.location.toVector())
                            caught.velocity = caught.velocity.add(extraPull(pull, level))
                        }
                    }
                }
            }
            else -> Unit
        }
    }

    private fun isJunk(item: ItemStack): Boolean = when (item.type) {
        Material.FISHING_ROD -> item.enchantments.isEmpty()
        Material.POTION -> item.getData(DataComponentTypes.POTION_CONTENTS)?.let {
            it.potion() == PotionType.WATER && it.customEffects().isEmpty()
        } == true
        else -> item.type in junk || item.getItemNameId() == "fish_bones"
    }

    private fun gem(level: Int): ItemStack {
        val amount = (1..level).random()
        return when (val index = (0 until customGems.size + 2).random()) {
            0 -> ItemStack(Material.EMERALD, amount)
            1 -> ItemStack(Material.DIAMOND, amount)
            else -> customGems[index - 2].newItemStack(amount)
        }
    }

    private fun hookShot(player: Player, entity: LivingEntity, level: Int) {
        val difference = entity.eyeLocation.subtract(player.location).toVector()
        if (difference.lengthSquared() == 0.0) return
        val speed = player.location.distance(entity.location) * (0.1 * level)
        player.velocity = difference.normalize().multiply(speed)
    }

    private fun bombOb(victim: LivingEntity, level: Int) {
        val location = victim.location
        val radius = level * 0.75
        explosionHandler(location.getNearbyLivingEntities(radius), location, radius)
    }

    // Vanilla adds 10% of the hook-to-owner displacement after the event.
    // Yank adds only its bonus so existing velocity is left alone.
    fun extraPull(hookToOwner: Vector, level: Int): Vector = hookToOwner.clone().multiply(0.05 * level)
}
