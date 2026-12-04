package me.shadowalzazel.mcodyssey.common.listeners

import io.papermc.paper.datacomponent.DataComponentTypes
import me.shadowalzazel.mcodyssey.Odyssey
import me.shadowalzazel.mcodyssey.common.effects.EffectsManager
import me.shadowalzazel.mcodyssey.common.tasks.item_tasks.AuraPotionEffect
import me.shadowalzazel.mcodyssey.util.constants.EffectTags
import me.shadowalzazel.mcodyssey.util.constants.EntityTags
import org.bukkit.Color
import org.bukkit.Material
import org.bukkit.entity.Arrow
import org.bukkit.entity.LivingEntity
import org.bukkit.event.EventHandler
import org.bukkit.event.Listener
import org.bukkit.event.entity.*
import org.bukkit.event.player.PlayerInteractEvent
import org.bukkit.event.player.PlayerItemConsumeEvent
import org.bukkit.inventory.ItemStack
import org.bukkit.inventory.meta.PotionMeta
import org.bukkit.potion.PotionEffect

@Suppress("UnstableApiUsage")
object EffectListeners : Listener, EffectsManager {





    fun healthRegenHandler(event: EntityRegainHealthEvent) {
        if (event.entity.scoreboardTags.contains(EffectTags.IRRADIATED)) {
            event.isCancelled = true
            return
        }
    }

    @EventHandler
    fun potionConsumeHandler(event: PlayerItemConsumeEvent) {
        if (!event.item.hasItemMeta()) return
        if (event.item.itemMeta !is PotionMeta) return
        when(event.item.type) {
            Material.POTION -> {
                auraPotionDrinking(event)
            }
            else -> {
                return
            }
        }
        return
    }

    fun getPotionEffects(item: ItemStack): List<PotionEffect>? {
        val potionData = item.getData(DataComponentTypes.POTION_CONTENTS) ?: return null
        return (potionData.potion()?.potionEffects ?: listOf<PotionEffect>()) + potionData.customEffects()
    }


    private fun auraPotionDrinking(event: PlayerItemConsumeEvent) {
        if (event.item.type != Material.POTION) return
        val item = event.item
        if (item.getItemNameFromData() != "aura_potion") return
        if (item.getData(DataComponentTypes.POTION_CONTENTS) == null) return
        val effects = getPotionEffects(item) ?: return
        val task = AuraPotionEffect(event.player, effects, 20, Color.GREEN)
        task.runTaskTimer(Odyssey.instance, 0, 20)
    }



    @EventHandler
    fun effectCloudApplyHandler(event: AreaEffectCloudApplyEvent) {
        if (!event.entity.scoreboardTags.contains(EntityTags.CUSTOM_EFFECT_CLOUD)) return
        val effect = event.entity.getCloudEffectTag()
        val duration = event.entity.getCloudEffectTimeInTicks()
        val amplifier = event.entity.getCloudEffectAmplifier()
        for (entity in event.affectedEntities) {
            entity.addOdysseyEffect(effect, duration, amplifier)
        }
    }

    @EventHandler
    fun tippedArrowApplyHandler(event: ProjectileHitEvent) {
        if (event.entity !is Arrow) return
        if (event.hitEntity == null) return
        if (event.hitEntity !is LivingEntity) return
        val arrow = event.entity as Arrow
        if (arrow.itemStack.type != Material.TIPPED_ARROW) return
        val item = arrow.itemStack
        if (!item.hasOdysseyEffectTag()) return
        val effect = item.getCustomEffectTag()
        val duration = item.getCustomEffectTimeInTicks()
        val amplifier = item.getCustomEffectAmplifier()
        (event.hitEntity as LivingEntity).addOdysseyEffect(effect, duration, amplifier)
    }

    @EventHandler
    fun fletchingTableTippedArrowHandler(event: PlayerInteractEvent) {
        if (event.clickedBlock == null) return
        if (!event.action.isLeftClick) return
        if (event.clickedBlock!!.type != Material.FLETCHING_TABLE) return
        val equipment = event.player.equipment!!
        if (equipment.itemInMainHand.type != Material.ARROW) return
        if (equipment.itemInMainHand.amount < 1) return
        if (equipment.itemInOffHand.type != Material.LINGERING_POTION) return
        val potion = equipment.itemInOffHand
        val effect = potion.getCustomEffectTag()
        val duration = potion.getCustomEffectTimeInTicks()
        val amplifier = potion.getCustomEffectAmplifier()

        val arrows = ItemStack(Material.TIPPED_ARROW, 1).apply {
            itemMeta = (equipment.itemInOffHand.itemMeta as PotionMeta)
            setCustomEffectTag(effect)
            setCustomEffectTime(duration)
            setCustomEffectAmplifier(amplifier)
        }

        equipment.itemInMainHand.subtract(1)
        event.player.inventory.addItem(arrows)
    }



}