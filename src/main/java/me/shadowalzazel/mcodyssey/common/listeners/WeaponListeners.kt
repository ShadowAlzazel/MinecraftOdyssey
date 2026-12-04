package me.shadowalzazel.mcodyssey.common.listeners

import io.papermc.paper.event.entity.EntityLoadCrossbowEvent
import me.shadowalzazel.mcodyssey.Odyssey
import me.shadowalzazel.mcodyssey.common.tasks.weapon_tasks.*
import me.shadowalzazel.mcodyssey.common.combat.WeaponProjectileHandler
import me.shadowalzazel.mcodyssey.common.enchantments.EnchantmentManager
import me.shadowalzazel.mcodyssey.util.constants.EntityTags
import me.shadowalzazel.mcodyssey.util.constants.EntityTags.getIntTag
import me.shadowalzazel.mcodyssey.util.constants.EntityTags.setIntTag
import me.shadowalzazel.mcodyssey.util.constants.ItemDataTags
import me.shadowalzazel.mcodyssey.util.constants.WeaponMaps
import me.shadowalzazel.mcodyssey.util.constants.WeaponMaps.MIN_RANGE_MAP
import me.shadowalzazel.mcodyssey.util.constants.WeaponMaps.SWEEP_MAP
import org.bukkit.Material
import org.bukkit.attribute.Attribute
import org.bukkit.damage.DamageType
import org.bukkit.entity.*
import org.bukkit.event.EventHandler
import org.bukkit.event.EventPriority
import org.bukkit.event.Listener
import org.bukkit.event.entity.EntityDamageByEntityEvent
import org.bukkit.event.entity.EntityDamageEvent
import org.bukkit.event.entity.EntityShootBowEvent
import org.bukkit.event.entity.ProjectileHitEvent
import org.bukkit.event.player.PlayerInteractEvent
import org.bukkit.event.player.PlayerSwapHandItemsEvent
import org.bukkit.inventory.ItemStack
import java.util.*


object WeaponListeners : Listener, WeaponProjectileHandler, EnchantmentManager {

    private val markedVoidTargets = mutableMapOf<UUID, Entity>()
    private val currentGrappleShotTasks = mutableMapOf<UUID, GrapplingHookShot>()
    private val currentGrapplePullTasks = mutableMapOf<UUID, GrapplingHookPull>()

    private const val VANILLA_CRIT_MULTIPLIER = 1.5
    private const val DEFAULT_CRIT_BONUS = 0.5  // vanilla 50%

    private class WeaponContext(
        val event: EntityDamageByEntityEvent,
        val player: Player,
        val victim: LivingEntity,
        val mainWeapon: ItemStack,
        val offHandWeapon: ItemStack,
        val isTwoHanding: Boolean,
        val hasShield: Boolean,
        val isMounted: Boolean,
        val isSneaking: Boolean,
        val isCrit: Boolean,
        val fullAttack: Boolean,
        val attackPower: Double,
    ) {
        var critBonus: Double = DEFAULT_CRIT_BONUS
    }

    private data class ThrowableSpec(
        val tag: String,
        val speed: Double,
        val cooldownTicks: Int,
        val gravity: Boolean = true,
        val dualThrowable: Boolean = false,
        val consume: (ItemStack, Player) -> Unit,
        val onSpawn: ((Snowball, ItemStack, Player) -> Unit)? = null,
    )

    private val THROWABLES: Map<String, ThrowableSpec> = mapOf(
        "kunai" to ThrowableSpec(
            tag = EntityTags.THROWN_KUNAI,
            speed = 1.6,
            cooldownTicks = (1 * 20) + 10,
            consume = { weapon, player -> weapon.damage(1, player) },
        ),
        "shuriken" to ThrowableSpec(
            tag = EntityTags.THROWN_SHURIKEN,
            speed = 2.6,
            cooldownTicks = 4,
            consume = { item, _ -> item.subtract(1) },
        ),
        "chakram" to ThrowableSpec(
            tag = EntityTags.THROWN_CHAKRAM,
            speed = 2.1,
            gravity = false,
            dualThrowable = true,
            cooldownTicks = 3 * 20,
            consume = { weapon, player -> weapon.damage(1, player) },
            onSpawn = { projectile, weapon, player ->
                ChakramReturn(player, projectile, weapon).runTaskLater(Odyssey.instance, 15)
                ProjectileDelete(projectile).runTaskLater(Odyssey.instance, 20 * 10)
            },
        ),
    )

    private fun WeaponContext.sweep(
        deg: Double,
        multiplier: Double = 1.0,
        radius: Double? = null) {
        val rads = Math.toRadians(deg)
        val dmg = event.damage * multiplier
        if (radius != null) doWeaponAOESweep(player, victim, dmg, rads, radius)
        else doWeaponAOESweep(player, victim, dmg, rads)
    }

    private val weaponEffects: Map<String, (WeaponContext) -> Unit> = mapOf(
        "chakram"       to { it.sweep(deg = 175.0, radius = 1.5) },

        "scythe"        to { it.sweep(deg = 120.0, radius = 3.0) },

        "katana"        to { it.critBonus = 0.6 },
        "longaxe"       to { it.critBonus = 0.75 },
    )

    private fun applyWeaponEffects(
        event: EntityDamageByEntityEvent,
        player: Player,
        victim: LivingEntity,
        mainWeapon: ItemStack,
        weaponType: String?,
    ) {
        val offHand = player.equipment.itemInOffHand
        val ctx = WeaponContext(
            event = event,
            player = player,
            victim = victim,
            mainWeapon = mainWeapon,
            offHandWeapon = offHand,
            isTwoHanding = offHand.type == Material.AIR,
            hasShield = offHand.type == Material.SHIELD,
            isMounted = player.vehicle?.passengers?.contains(player) == true,
            isSneaking = player.isSneaking,
            isCrit = event.isCritical,
            fullAttack = player.attackCooldown > 0.99,
            attackPower = player.attackCooldown.toDouble()
        )

        if (weaponType != null) applyDamageAttributes(ctx, weaponType)
        weaponEffects[weaponType]?.invoke(ctx)

        // Rebase vanilla 1.5x crit onto our desired multiplier (runs AFTER overrides)
        if (ctx.isCrit) {
            event.damage *= (1.0 + ctx.critBonus) / VANILLA_CRIT_MULTIPLIER
        }
    }

    /**
     * Damage-type attributes on top of the weapon's base hit, each from its own map keyed on
     * weapon type (no entry = no effect). All scale with attack charge.
     *   Piercing    up to `pierce` damage becomes true damage, capped at the target's armor.
     *   Lacerating  flat bonus reduced by armor: max(lac - armor, 0). Strong vs light targets.
     *   Bludgeoning flat bonus that grows with armor: min(blunt, armor / 2). Strong vs heavy.
     * Lacerate and bludgeon feed event damage so crits scale them; piercing goes straight to
     * health so armor can't soften it.
     */
    private fun applyDamageAttributes(ctx: WeaponContext, weaponType: String) {
        val victim = ctx.victim
        if (victim.isDead) return
        val armor = victim.getAttribute(Attribute.ARMOR)?.value ?: 0.0
        val power = ctx.attackPower

        val pierce = WeaponMaps.PIERCE_TRUE_DAMAGE_MAP[weaponType]?.let { minOf(armor, it) } ?: 0.0
        val trueDamage = pierce * power
        if (trueDamage > 0.0) {
            victim.health = maxOf(0.0, victim.health - trueDamage)
            ctx.event.damage -= trueDamage
        }

        val lacerate = WeaponMaps.LACERATE_DAMAGE_MAP[weaponType]?.let { maxOf(it - armor, 0.0) } ?: 0.0
        val bludgeon = WeaponMaps.BLUNT_DAMAGE_MAP[weaponType]?.let { minOf(it, armor / 2.0) } ?: 0.0
        ctx.event.damage += power * (lacerate + bludgeon)
    }

    private fun applyMinRangeFalloff(
        event: EntityDamageByEntityEvent,
        player: Player,
        victim: LivingEntity,
        weaponType: String?,
    ) {
        val minRange = MIN_RANGE_MAP[weaponType] ?: return
        val closest = minOf(
            player.eyeLocation.distance(victim.location),
            player.eyeLocation.distance(victim.eyeLocation),
        )
        if (closest < minRange) {
            event.damage *= closest / minRange
        }
    }

    private fun throwWeapon(player: Player, weapon: ItemStack, spec: ThrowableSpec) {
        if (player.getCooldown(weapon.type) > 0) return

        val projectile = (player.world.spawnEntity(player.eyeLocation, EntityType.SNOWBALL) as Snowball).also {
            it.item = weapon
            it.setIntTag(EntityTags.THROWABLE_DAMAGE, getWeaponAttack(weapon).toInt())
            it.addScoreboardTag(spec.tag)
            it.velocity = player.eyeLocation.direction.clone().normalize().multiply(spec.speed)
            it.setGravity(spec.gravity)
            it.shooter = player
            it.setHasLeftShooter(false)
        }

        player.setCooldown(weapon.type, spec.cooldownTicks)
        spec.consume(weapon, player)
        spec.onSpawn?.invoke(projectile, weapon, player)
    }

    @EventHandler(priority = EventPriority.LOWEST)
    fun mainWeaponDamageHandler(event: EntityDamageByEntityEvent) {
        val player = event.damager as? Player ?: return
        val victim = event.entity as? LivingEntity ?: return
        if (event.cause != EntityDamageEvent.DamageCause.ENTITY_ATTACK &&
            event.cause != EntityDamageEvent.DamageCause.ENTITY_SWEEP_ATTACK) return
        if (event.damage <= 0.0) return

        val mainWeapon = player.equipment.itemInMainHand
        val weaponType = mainWeapon.getStringTag(ItemDataTags.TOOL_TYPE)

        if (weaponType != null) {
            event.damage = maxOf(0.0, event.damage - 1.0)  // attribute +1 base bug
        }
        if (event.cause == EntityDamageEvent.DamageCause.ENTITY_SWEEP_ATTACK) {
            event.damage += SWEEP_MAP[weaponType] ?: 0.0
        }

        val wasThrowable = victim.removeScoreboardTag(EntityTags.THROWABLE_ATTACK_HIT)

        if (victim.removeScoreboardTag(EntityTags.HIT_BY_AOE_SWEEP)) return

        applyWeaponEffects(event, player, victim, mainWeapon, weaponType)

        if (!wasThrowable) applyMinRangeFalloff(event, player, victim, weaponType)

        event.damage = maxOf(0.0, event.damage)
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
        if (offHandType in WeaponMaps.DUAL_WIELDABLE) {
            val target = getRayTraceTarget(player, offHandType!!)
            if (target is LivingEntity) dualWieldAttack(player, target) else player.swingOffHand()
        }

        val mainType = mainWeapon.getStringTag(ItemDataTags.TOOL_TYPE)
        THROWABLES[mainType]?.let { spec ->
            throwWeapon(player, mainWeapon, spec)
            if (spec.dualThrowable && offHandType == mainType) {
                throwWeapon(player, offHand, spec)
            }
        }
    }

    private fun leftClickHandler(event: PlayerInteractEvent) {
        val player = event.player
        val mainWeapon = player.equipment.itemInMainHand
    }

    fun voidKunaiHandler(event: PlayerSwapHandItemsEvent) {
        if (!event.mainHandItem.hasItemMeta()) return
        val mainHand = event.mainHandItem
        if (!mainHand.itemMeta.hasCustomModelData()) return
        val player = event.player
        if (mainHand.getItemNameFromData() == "void_linked_kunai") {
            val target = markedVoidTargets[player.uniqueId] ?: return
            val voidLinkedChunk = target.chunk
            voidLinkedChunk.load()
            val task = VoidLinkedKunaiAttack(player, mainHand, target)
            task.runTask(Odyssey.instance)
        }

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
        victim.addScoreboardTag(EntityTags.THROWABLE_ATTACK_HIT)
        if (projectile.shooter != null) {
            val thrower = projectile.shooter ?: return
            victim.addScoreboardTag(EntityTags.THROWABLE_ATTACK_HIT)
            if (thrower is HumanEntity && thrower.equipment.itemInMainHand.getItemNameId() == projectile.item.getItemNameId()) {
                thrower.attack(victim)
                victim.damage(damage * 1.0, createEntityDamageSource(thrower, projectile, DamageType.PLAYER_ATTACK))

            } else {
                victim.damage(damage * 1.0, thrower as LivingEntity)
            }
        } else {
            victim.damage(damage * 1.0)
        }
    }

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
            target.addScoreboardTag(EntityTags.THROWABLE_ATTACK_HIT)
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
            target.addScoreboardTag(EntityTags.THROWABLE_ATTACK_HIT)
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
        victim.addScoreboardTag(EntityTags.THROWABLE_ATTACK_HIT)
        if (projectile.shooter != null) {
            val thrower = projectile.shooter ?: return
            victim.addScoreboardTag(EntityTags.THROWABLE_ATTACK_HIT)
            victim.damage(damage * 1.0, thrower as LivingEntity)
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

    @EventHandler(priority = EventPriority.LOWEST)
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