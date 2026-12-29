@file:Suppress("UnstableApiUsage")

package me.shadowalzazel.mcodyssey.common.listeners

import io.papermc.paper.datacomponent.DataComponentTypes
import io.papermc.paper.datacomponent.item.SwingAnimation
import me.shadowalzazel.mcodyssey.common.combat.SwingStyle
import me.shadowalzazel.mcodyssey.common.combat.WeaponStats
import me.shadowalzazel.mcodyssey.util.DataTagManager
import me.shadowalzazel.mcodyssey.util.constants.ItemDataTags
import org.bukkit.event.EventHandler
import org.bukkit.event.EventPriority
import org.bukkit.event.Listener
import org.bukkit.event.player.PlayerItemHeldEvent
import org.bukkit.event.player.PlayerJoinEvent
import org.bukkit.inventory.ItemStack

/**
 * 26.3 replaced swing_animation with attack_animation + interact_animation and
 * migrated every existing swing_animation to `whack`. Thrusting weapons made before
 * that (spears, pikes, rapiers, daggers, ...) therefore whack in game. Re-apply the
 * stab animation from WeaponStats when a player joins or holds such an item.
 */
object WeaponAnimationListeners : Listener, DataTagManager {

    // Claymores are left alone: some exotics (Abzu Blade) intentionally whack.
    private const val SKIPPED_TYPE = "claymore"

    @EventHandler(priority = EventPriority.MONITOR)
    fun playerJoinHandler(event: PlayerJoinEvent) {
        val inventory = event.player.inventory
        for (slot in 0 until inventory.size) {
            val item = inventory.getItem(slot) ?: continue
            if (refreshAnimation(item)) inventory.setItem(slot, item)
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    fun itemHeldHandler(event: PlayerItemHeldEvent) {
        val inventory = event.player.inventory
        val item = inventory.getItem(event.newSlot) ?: return
        if (refreshAnimation(item)) inventory.setItem(event.newSlot, item)
    }

    /** Returns true if the stack was changed. */
    fun refreshAnimation(item: ItemStack): Boolean {
        if (item.isEmpty) return false
        val weaponType = item.getStringTag(ItemDataTags.TOOL_TYPE) ?: return false
        if (weaponType == SKIPPED_TYPE) return false
        val duration = WeaponStats.of(weaponType).swing?.takeIf { it.style == SwingStyle.STAB }?.ticks ?: return false
        val attack = item.getData(DataComponentTypes.ATTACK_ANIMATION)
        val interact = item.getData(DataComponentTypes.INTERACT_ANIMATION)
        if (attack?.type() == SwingAnimation.Animation.STAB && interact?.type() == SwingAnimation.Animation.STAB) return false
        val stab = SwingAnimation.swingAnimation()
            .type(SwingAnimation.Animation.STAB)
            .duration(attack?.takeIf { it.type() == SwingAnimation.Animation.STAB }?.duration() ?: duration)
            .build()
        item.setData(DataComponentTypes.ATTACK_ANIMATION, stab)
        item.setData(DataComponentTypes.INTERACT_ANIMATION, stab)
        return true
    }
}
