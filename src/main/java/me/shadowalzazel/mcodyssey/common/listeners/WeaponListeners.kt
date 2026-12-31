package me.shadowalzazel.mcodyssey.common.listeners

import io.papermc.paper.event.entity.EntityLoadCrossbowEvent
import me.shadowalzazel.mcodyssey.Odyssey
import me.shadowalzazel.mcodyssey.common.tasks.weapon_tasks.*
import me.shadowalzazel.mcodyssey.common.combat.AttackTracker
import me.shadowalzazel.mcodyssey.common.combat.ThrowStats
import me.shadowalzazel.mcodyssey.common.combat.WeaponProjectileHandler
import me.shadowalzazel.mcodyssey.common.combat.WeaponStats
import me.shadowalzazel.mcodyssey.common.enchantments.registry.EnchantmentManager
import me.shadowalzazel.mcodyssey.util.constants.EntityTags
import me.shadowalzazel.mcodyssey.util.constants.EntityTags.getIntTag
import me.shadowalzazel.mcodyssey.util.constants.EntityTags.setIntTag
import me.shadowalzazel.mcodyssey.util.constants.ItemDataTags
import org.bukkit.damage.DamageType
import org.bukkit.entity.*
import org.bukkit.event.EventHandler
import org.bukkit.event.EventPriority
import org.bukkit.event.Listener
import org.bukkit.event.entity.EntityShootBowEvent
import org.bukkit.event.entity.ProjectileHitEvent
import org.bukkit.event.player.PlayerInteractEvent
import org.bukkit.inventory.ItemStack
import java.util.*


object WeaponListeners : Listener, WeaponProjectileHandler, EnchantmentManager {

    private val markedVoidTargets = mutableMapOf<UUID, Entity>()
    private val currentGrappleShotTasks = mutableMapOf<UUID, GrapplingHookShot>()
    private val currentGrapplePullTasks = mutableMapOf<UUID, GrapplingHookPull>()

    private fun throwWeapon(player: Player, weapon: ItemStack, stats: ThrowStats) {
        if (player.getCooldown(weapon.type) > 0) return

        val projectile = (player.world.spawnEntity(player.eyeLocation, EntityType.SNOWBALL) as Snowball).also {
            it.item = weapon
            it.setIntTag(EntityTags.THROWABLE_DAMAGE, getWeaponAttack(weapon).toInt())
            it.addScoreboardTag(stats.tag)
            it.velocity = player.eyeLocation.direction.clone().normalize().multiply(stats.speed)
            it.setGravity(stats.hasGravity)
            it.shooter = player
            it.setHasLeftShooter(false)
        }

        player.setCooldown(weapon.type, stats.cooldownTicks)
        if (stats.usesUpItem) weapon.subtract(1) else weapon.damage(1, player)
        if (stats.returns) {
            ChakramReturn(player, projectile, weapon).runTaskLater(Odyssey.instance, 15)
            ProjectileDelete(projectile).runTaskLater(Odyssey.instance, 20 * 10)
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    fun mainWeaponInteractionHandler(event: PlayerInteractEvent) {
        if (event.action.isLeftClick) {
            leftClickHandler(event)
        }
        else if (event.action.isRightClick) {
            rightClickHandler(event)
        }
    }

    private fun rightClickHandler(event: PlayerInteractEvent) {
        val player = event.player
        val mainWeapon = player.equipment.itemInMainHand
        val offHand = player.equipment.itemInOffHand

        val offHandType = offHand.getStringTag(ItemDataTags.TOOL_TYPE)
        WeaponStats.of(offHandType).offHandReach?.let { reach ->
            val target = getRayTraceTarget(player, reach)
            if (target is LivingEntity) dualWieldAttack(player, target) else player.swingOffHand()
        }

        val mainType = mainWeapon.getStringTag(ItemDataTags.TOOL_TYPE)
        WeaponStats.of(mainType).throwing?.let { stats ->
            throwWeapon(player, mainWeapon, stats)
            if (stats.throwsBothHands && offHandType == mainType) {
                throwWeapon(player, offHand, stats)
            }
        }
    }

    private fun leftClickHandler(event: PlayerInteractEvent) {
        val player = event.player
        val mainWeapon = player.equipment.itemInMainHand
    }

    @EventHandler(priority = EventPriority.LOWEST)
    fun mainWeaponProjectileHitHandler(event: ProjectileHitEvent) {
        val projectile: Projectile = event.entity
        if (event.hitEntity is LivingEntity) {
            if (projectile.scoreboardTags.isEmpty()) return
            val tags = projectile.scoreboardTags.toSet()
            for (tag in tags) {
                when (tag) {
                    EntityTags.THROWN_KUNAI -> {
                        kunaiHitEntityHandler(event)
                    }
                    EntityTags.THROWN_CHAKRAM -> {
                        chakramHitEntityHandler(event)
                    }
                    EntityTags.EXPLOSIVE_ARROW -> {
                        explosiveArrowHitHandler(event)
                    }
                    EntityTags.THROWN_SHURIKEN -> {
                        shurikenHitEntityHandler(event)
                    }
                }
            }
        }
        else if (event.hitBlock != null) {
            if (projectile.scoreboardTags.isEmpty()) return
            val tags = projectile.scoreboardTags.toSet()
            for (tag in tags) {
                when (tag) {
                    EntityTags.THROWN_CHAKRAM -> {
                        chakramHitBlockHandler(event)
                    }
                    EntityTags.EXPLOSIVE_ARROW -> {
                        explosiveArrowHitHandler(event)
                    }
                    EntityTags.GRAPPLE_HOOK -> {
                        grapplingHookHitHandler(event)
                    }
                }
            }
        }
    }

    private fun kunaiHitEntityHandler(event: ProjectileHitEvent) {
        val projectile: Projectile = event.entity
        if (projectile !is ThrowableProjectile) return
        val damage = projectile.getIntTag(EntityTags.THROWABLE_DAMAGE) ?: return
        val victim = event.hitEntity ?: return
        if (victim !is LivingEntity) return
        if (projectile.shooter != null) {
            val thrower = projectile.shooter ?: return
            if (thrower is HumanEntity && thrower.equipment.itemInMainHand.getItemNameId() == projectile.item.getItemNameId()) {
                thrower.attack(victim)
                victim.damage(damage * 1.0, createEntityDamageSource(thrower, projectile, DamageType.PLAYER_ATTACK))

            } else {
                AttackTracker.dealDirectHit(victim, damage * 1.0, thrownDamageSource(thrower as LivingEntity))
            }
        } else {
            victim.damage(damage * 1.0)
        }
    }

    private fun thrownDamageSource(thrower: LivingEntity) = createEntityDamageSource(
        thrower,
        type = if (thrower is Player) DamageType.PLAYER_ATTACK else DamageType.MOB_ATTACK,
    )

    private fun chakramHitEntityHandler(event: ProjectileHitEvent) {
        val projectile: Projectile = event.entity
        if (projectile !is ThrowableProjectile) return
        val damage = projectile.getIntTag(EntityTags.THROWABLE_DAMAGE) ?: return
        val target = event.hitEntity ?: return
        if (target !is LivingEntity) return
        val targetIsThrower = target == projectile.shooter
        var returnChakram = false
        if (projectile.shooter != null && !targetIsThrower) {
            val thrower = projectile.shooter ?: return
            if (thrower !is LivingEntity) return
            thrower.attack(target)
            target.damage(damage * 1.0, createEntityDamageSource(thrower, projectile, DamageType.PLAYER_ATTACK))
            returnChakram = true
        }
        else if (targetIsThrower) {
            if (target is HumanEntity) {
                target.setCooldown(projectile.item.type, 0)
            }
            event.isCancelled = true
            projectile.remove()
            return
        }
        else {
            target.damage(damage * 1.0)
        }
        if (returnChakram) {
            respawnChakramProjectile(projectile, damage)
        }
    }

    private fun shurikenHitEntityHandler(event: ProjectileHitEvent) {
        val projectile: Projectile = event.entity
        if (projectile !is ThrowableProjectile) return
        val damage = projectile.getIntTag(EntityTags.THROWABLE_DAMAGE) ?: return
        val victim = event.hitEntity ?: return
        if (victim !is LivingEntity) return
        if (projectile.shooter != null) {
            val thrower = projectile.shooter ?: return
            AttackTracker.dealDirectHit(victim, damage * 1.0, thrownDamageSource(thrower as LivingEntity))
        } else {
            victim.damage(damage * 1.0)
        }
    }

    private fun chakramHitBlockHandler(event: ProjectileHitEvent) {
        val projectile: Projectile = event.entity
        if (projectile !is ThrowableProjectile) return
        if (projectile.shooter !is LivingEntity) return
        if (projectile.scoreboardTags.contains(EntityTags.CHAKRAM_HAS_BOUNCED)) return
        val damage = projectile.getIntTag(EntityTags.THROWABLE_DAMAGE) ?: return
        respawnChakramProjectile(projectile, damage)
    }

    private fun respawnChakramProjectile(projectile: ThrowableProjectile, damage: Int) {
        val thrower = projectile.shooter as LivingEntity
        val weapon = projectile.item
        (thrower.world.spawnEntity(projectile.location, EntityType.SNOWBALL) as Snowball).also {
            it.item = weapon
            it.setIntTag(EntityTags.THROWABLE_DAMAGE, damage)
            it.addScoreboardTag(EntityTags.THROWN_CHAKRAM)
            it.addScoreboardTag(EntityTags.CHAKRAM_HAS_BOUNCED)
            it.velocity = projectile.velocity.multiply(-0.7)
            it.setGravity(false)
            it.shooter = thrower
            it.setHasLeftShooter(false)
            val deleteTask = ProjectileDelete(it)
            deleteTask.runTaskLater(Odyssey.instance, 20 * 10)
        }
    }

    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    fun bowShootHandler(event: EntityShootBowEvent) {
        val bow = event.bow ?: return
        if (event.consumable != null) {
            val consumable = event.consumable!!
            if (consumable.getItemNameFromData() == "explosive_arrow") {
                explosiveArrowShootHandler(event)
            }
        }
        when(val itemName = bow.getItemNameFromData()) {
            "crossbolter" -> crossbolterShooting(event)
            "auto_crossbow" -> autoCrossbowShooting(event)
            "warped_bow" -> return
            "tinkered_musket" -> tinkeredMusketShooting(event)
            "tinkered_bow" -> return
            "alchemical_driver" -> alchemicalWeaponShooting(event, itemName)
            "alchemical_diffuser" -> alchemicalWeaponShooting(event, itemName)
            "alchemical_bolter" -> alchemicalWeaponShooting(event, itemName)
            "chain_hook" -> grapplingHookShooting(event)
        }
    }

    @EventHandler
    fun crossbowLoadHandler(event: EntityLoadCrossbowEvent) {
        val crossbow = event.crossbow
        if (!crossbow.hasItemMeta()) return
        when(val itemName = crossbow.getItemNameFromData()) {
            "crossbolter" -> crossbolterLoading(event)
            "compact_crossbow" -> compactCrossbowLoading(event)
            "tinkered_musket" -> tinkeredMusketLoading(event)
            "alchemical_driver" -> event.isCancelled = alchemicalWeaponLoading(event.entity, crossbow, itemName)
            "alchemical_diffuser" -> event.isCancelled = alchemicalWeaponLoading(event.entity, crossbow, itemName)
            "alchemical_bolter" -> event.isCancelled = alchemicalWeaponLoading(event.entity, crossbow, itemName)
        }
    }

    private fun grapplingHookShooting(event: EntityShootBowEvent, power: Double = 0.2) {
        if (event.entity.scoreboardTags.contains(EntityTags.HAS_SHOT_GRAPPLE)) {
            event.entity.removeScoreboardTag(EntityTags.HAS_SHOT_GRAPPLE)
            event.entity.removeScoreboardTag(EntityTags.IS_GRAPPLING)
            return
        }
        val grapplingHook = event.bow ?: return
        val projectile = event.projectile
        if (projectile !is Projectile) return
        val hookerId = event.entity.uniqueId
        val task = GrapplingHookShot(event.entity, projectile, grapplingHook)
        if (currentGrappleShotTasks[hookerId] != null) {
            currentGrappleShotTasks[hookerId]?.cancel()
        }
        event.entity.addScoreboardTag(EntityTags.HAS_SHOT_GRAPPLE)
        projectile.addScoreboardTag(EntityTags.GRAPPLE_HOOK)
        projectile.velocity = projectile.velocity.multiply(2.0)
        currentGrappleShotTasks[hookerId] = task
        task.runTaskTimer(Odyssey.instance, 1, 1)
    }

    private fun grapplingHookHitHandler(event: ProjectileHitEvent) {
        val projectile = event.entity
        val hooker = projectile.shooter
        if (hooker !is LivingEntity) return
        if (!hooker.scoreboardTags.contains(EntityTags.HAS_SHOT_GRAPPLE)) return
        val hookerId = hooker.uniqueId
        if (currentGrappleShotTasks[hookerId] == null) {
            return
        }
        val mainHand = hooker.equipment?.itemInMainHand ?: return
        if (currentGrappleShotTasks[hookerId]?.grapplingHook != mainHand) {
            return
        }
        val task = GrapplingHookPull(hooker, projectile, mainHand)
        if (currentGrapplePullTasks[hookerId] != null) {
            currentGrapplePullTasks[hookerId]?.cancel()
        }
        val maxPullDistance = 50
        val distance = projectile.location.distance(hooker.location)
        if (distance > maxPullDistance) return

        hooker.addScoreboardTag(EntityTags.IS_GRAPPLING)
        currentGrapplePullTasks[hookerId] = task
        task.runTaskTimer(Odyssey.instance, 1, 1)
    }


}
