package me.shadowalzazel.mcodyssey.common.listeners

import io.papermc.paper.entity.LookAnchor
import me.shadowalzazel.mcodyssey.Odyssey
import me.shadowalzazel.mcodyssey.common.tasks.mob_tasks.PiglinRallyTask
import me.shadowalzazel.mcodyssey.util.DataTagManager
import me.shadowalzazel.mcodyssey.util.constants.EntityTags
import org.bukkit.Material
import org.bukkit.MusicInstrument
import org.bukkit.Sound
import org.bukkit.entity.Boat
import org.bukkit.entity.EntityType
import org.bukkit.entity.LivingEntity
import org.bukkit.entity.Monster
import org.bukkit.entity.Piglin
import org.bukkit.entity.PiglinBrute
import org.bukkit.entity.Player
import org.bukkit.event.EventHandler
import org.bukkit.event.Listener
import org.bukkit.event.entity.EntityDamageByEntityEvent
import org.bukkit.event.entity.EntityDamageEvent
import org.bukkit.event.entity.EntityTargetLivingEntityEvent
import org.bukkit.event.entity.PiglinBarterEvent
import org.bukkit.inventory.ItemStack
import org.bukkit.inventory.meta.MusicInstrumentMeta
import org.bukkit.potion.PotionEffect
import org.bukkit.potion.PotionEffectType

@Suppress("UnstableApiUsage")
object MobListeners : Listener, DataTagManager {
    fun piglinTargetHandler(event: EntityTargetLivingEntityEvent) {
        if (event.target == null) { return }
        if (event.entity !is Piglin) { return }
        if (event.target !is Player) { return }
        if (event.entity.scoreboardTags.contains("${EntityTags.HIRED_BY}${event.target!!.uniqueId}")) {
        }
        (event.entity as Piglin)
    }


    fun piglinHireHandler(event: PiglinBarterEvent) {
        if (!event.input.itemMeta.hasCustomModelData()) { return }
        if (!event.input.matchItem("crying_gold")) { return }
        if (event.entity.scoreboardTags.contains(EntityTags.IS_HIRED)) return

        val first = event.entity.getNearbyEntities(5.0, 3.0, 5.0).first { it is Player }

        if (1 >= (1..4).random()) {
            event.outcome.removeAll(event.outcome)
            event.entity.addScoreboardTag("${EntityTags.HIRED_BY}${first.uniqueId}")
            event.entity.addScoreboardTag(EntityTags.IS_HIRED)
            event.entity.pathfinder.moveTo(first as Player)
        }
    }

    @EventHandler
    fun entityTargetHandler(event: EntityDamageByEntityEvent) {
        if (event.damager !is Player) return
        val entity = event.entity as? LivingEntity ?: return
        if (entity.scoreboardTags.isEmpty()) return

        for (tag in entity.scoreboardTags) {
            when (tag) {
                "in.knight" -> {
                    if (event.entity !is PiglinBrute) return
                    if (event.cause != EntityDamageEvent.DamageCause.PROJECTILE) return
                    val brute = event.entity as PiglinBrute
                    val damager = event.damager as? LivingEntity ?: return
                    brute.target = damager

                    val top = event.damager.location.clone().add(0.0, 10.0, 0.0)
                    top.getNearbyLivingEntities(5.0).forEach { if (it is PiglinBrute) { it.target = brute.target } }
                }

                EntityTags.SHADOW_MOB -> {
                    val damager = event.damager as? LivingEntity ?: return
                    val mob = event.entity as? LivingEntity ?: return
                    val vehicle = mob.vehicle
                    val inBoat = vehicle is Boat
                }

            }
        }

    }

    @EventHandler
    private fun runningPig(event: EntityTargetLivingEntityEvent) {
        if (event.entity !is PiglinBrute) return
        if (event.entity.scoreboardTags.contains(EntityTags.RUNNING_PIG)) { event.isCancelled = true }
    }

    @EventHandler
    private fun piglinReinforcements(event: EntityDamageByEntityEvent) {
        if (event.damager !is Player) return
        if (event.entity !is PiglinBrute) return
        val brute = event.entity as PiglinBrute
        if (brute.scoreboardTags.contains(EntityTags.STARTED_RALLYING)) return
        if (event.cause == EntityDamageEvent.DamageCause.PROJECTILE) return
        if (brute.scoreboardTags.contains(EntityTags.GILDED_MARAUDER)) return
        if (brute.scoreboardTags.contains(EntityTags.HOG_RIDER)) return

        val roll = (2 > (0..100).random())
        if (!roll) { return }

        brute.also {
            val maxDistance = 16.0
            var foundHelp = false
            var retreatLocation = brute.location
            it.getNearbyEntities(22.0, 6.0, 22.0).filterIsInstance<PiglinBrute>().forEach { helper ->
                val helperDistance = helper.location.distance(it.location)
                if (helperDistance < maxDistance) {
                    foundHelp = true
                    helper.target = brute.target
                }
                if (retreatLocation.distance(it.location) < helperDistance) {
                    retreatLocation = helper.location
                }
            }
            if (!foundHelp) return
            it.world.playSound(it.location, Sound.ITEM_GOAT_HORN_SOUND_5, 5.5F, 0.95F)
            val horn = ItemStack(Material.GOAT_HORN)
            val musicMeta = horn.itemMeta as MusicInstrumentMeta
            musicMeta.instrument = MusicInstrument.CALL_GOAT_HORN
            horn.itemMeta = musicMeta
            it.equipment.setItemInOffHand(horn)
            it.swingOffHand()
            it.addScoreboardTag(EntityTags.STARTED_RALLYING)
            it.addScoreboardTag(EntityTags.RUNNING_PIG)
            it.target = null
            it.pathfinder.stopPathfinding()
            it.pathfinder.moveTo(retreatLocation, 1.2)
            it.addPotionEffect(PotionEffect(PotionEffectType.GLOWING, 20 * 8, 0))
        }

        val rallyTask = PiglinRallyTask(brute)
        rallyTask.runTaskLater(Odyssey.instance, 20 * 8)
    }


}