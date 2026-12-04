package me.shadowalzazel.mcodyssey.common.tasks.weapon_tasks

import me.shadowalzazel.mcodyssey.util.constants.EntityTags
import org.bukkit.entity.LivingEntity
import org.bukkit.entity.Projectile
import org.bukkit.inventory.ItemStack
import org.bukkit.scheduler.BukkitRunnable

class GrapplingHookShot(
    private val hooker: LivingEntity,
    private val hook: Projectile,
    val grapplingHook: ItemStack,
) : BukkitRunnable() {

    override fun run() {
        if (!hooker.scoreboardTags.contains(EntityTags.HAS_SHOT_GRAPPLE)) {
            cancelShot("Not shot tag")
            return
        }
        val hookerActive = !hooker.isDead && hooker.isTicking
        if (!hookerActive || hook.isDead) {
            cancelShot("Not Active")
            return
        }
        val mainHand = hooker.equipment?.itemInMainHand
        if (mainHand != grapplingHook) {
            cancelShot("Item Not Matching [shot]")
            return
        }
        val isGrappling = hooker.scoreboardTags.contains(EntityTags.IS_GRAPPLING)
        if (isGrappling) {
            cancelShot("Successful grapple")
            return
        }

    }

    private fun cancelShot(reason: String) {
        hooker.removeScoreboardTag(EntityTags.HAS_SHOT_GRAPPLE)
        hook.removeScoreboardTag(EntityTags.GRAPPLE_HOOK)
        this.cancel()
        return
    }

}