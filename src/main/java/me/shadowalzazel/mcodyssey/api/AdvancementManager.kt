package me.shadowalzazel.mcodyssey.api

import me.shadowalzazel.mcodyssey.Odyssey
import me.shadowalzazel.mcodyssey.util.NamedKeys
import org.bukkit.NamespacedKey
import org.bukkit.entity.HumanEntity
import org.bukkit.entity.Player

interface AdvancementManager {

    fun rewardAdvancement(viewers: List<HumanEntity>, advancement: String) {
        val key = NamedKeys.newKey(advancement)
        viewers.filterIsInstance<Player>().forEach { rewardAdvancement(it, key) }
    }

    fun rewardAdvancement(player: Player, key: NamespacedKey, criterion: String = "requirement") {
        val advancement = Odyssey.instance.server.getAdvancement(key) ?: return
        player.getAdvancementProgress(advancement).awardCriteria(criterion)
    }
}