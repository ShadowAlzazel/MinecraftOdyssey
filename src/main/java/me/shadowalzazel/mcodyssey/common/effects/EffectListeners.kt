package me.shadowalzazel.mcodyssey.common.effects

import io.papermc.paper.datacomponent.DataComponentTypes
import me.shadowalzazel.mcodyssey.Odyssey
import me.shadowalzazel.mcodyssey.common.effects.tasks.AuraPotionEffect
import org.bukkit.Color
import org.bukkit.GameRules
import org.bukkit.Material
import org.bukkit.entity.Arrow
import org.bukkit.entity.LivingEntity
import org.bukkit.entity.Player
import org.bukkit.event.EventHandler
import org.bukkit.event.EventPriority
import org.bukkit.event.Listener
import org.bukkit.event.entity.AreaEffectCloudApplyEvent
import org.bukkit.event.entity.PotionSplashEvent
import org.bukkit.event.entity.ProjectileHitEvent
import org.bukkit.event.player.PlayerInteractEvent
import org.bukkit.event.player.PlayerItemConsumeEvent
import org.bukkit.inventory.EquipmentSlot
import org.bukkit.inventory.ItemStack

@Suppress("UnstableApiUsage")
object EffectListeners : Listener, EffectsManager {
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    fun potionConsumeHandler(event: PlayerItemConsumeEvent) {
        val item = event.item
        if (item.type != Material.POTION) return

        HemorrhagePotion.effectOf(item)?.let { HemorrhagePotion.apply(it, event.player) }
        if (item.getItemNameFromData() != "aura_potion") return
        val contents = item.getData(DataComponentTypes.POTION_CONTENTS) ?: return
        val effects = contents.potion()?.potionEffects.orEmpty() + contents.customEffects()
        if (effects.isNotEmpty()) {
            AuraPotionEffect(event.player, effects, 20, Color.GREEN).runTaskTimer(Odyssey.instance, 0, 20)
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    fun splashHemorrhage(event: PotionSplashEvent) {
        val effect = HemorrhagePotion.effectOf(event.potion.item) ?: return
        val thrower = event.potion.shooter as? Player
        val team = thrower?.scoreboard?.getEntityTeam(thrower)
        for (target in event.affectedEntities) {
            if (thrower != null && target is Player && target != thrower &&
                (target.world.getGameRuleValue(GameRules.PVP) == false || team?.let { !it.allowFriendlyFire() && it.hasEntity(target) } == true)
            ) continue
            HemorrhagePotion.apply(effect, target, event.getIntensity(target))
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    fun effectCloudApplyHandler(event: AreaEffectCloudApplyEvent) {
        val effect = event.entity.readOdysseyEffect() ?: return
        for (entity in event.affectedEntities) {
            entity.addOdysseyEffect(effect.id, effect.durationTicks, effect.amplifier)
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    fun tippedArrowApplyHandler(event: ProjectileHitEvent) {
        val arrow = event.entity as? Arrow ?: return
        val target = event.hitEntity as? LivingEntity ?: return
        val item = arrow.itemStack
        if (item.type != Material.TIPPED_ARROW) return
        val effect = item.readOdysseyEffect() ?: return
        target.addOdysseyEffect(effect.id, effect.durationTicks, effect.amplifier)
    }

    @EventHandler(ignoreCancelled = true)
    fun fletchingTableTippedArrowHandler(event: PlayerInteractEvent) {
        if (!event.action.isLeftClick || event.hand != EquipmentSlot.HAND ||
            event.clickedBlock?.type != Material.FLETCHING_TABLE
        ) return
        val inventory = event.player.inventory
        val arrow = inventory.itemInMainHand
        val potion = inventory.itemInOffHand
        if (arrow.type != Material.ARROW || potion.type != Material.LINGERING_POTION) return
        val effect = potion.readOdysseyEffect() ?: return

        val tippedArrow = ItemStack(Material.TIPPED_ARROW).apply {
            itemMeta = potion.itemMeta
            writeOdysseyEffect(effect)
        }

        inventory.setItemInMainHand(if (arrow.amount == 1) null else arrow.clone().apply { amount-- })
        for (leftover in inventory.addItem(tippedArrow).values) {
            event.player.world.dropItemNaturally(event.player.location, leftover)
        }
    }
}
