package me.shadowalzazel.mcodyssey.common.combat

import net.minecraft.server.level.ServerPlayer
import net.minecraft.world.entity.EquipmentSlot
import net.minecraft.world.entity.ai.attributes.AttributeInstance
import net.minecraft.world.entity.ai.attributes.AttributeModifier
import org.bukkit.Location
import org.bukkit.Particle
import org.bukkit.Sound
import org.bukkit.SoundCategory
import org.bukkit.attribute.Attribute
import org.bukkit.craftbukkit.entity.CraftPlayer
import org.bukkit.damage.DamageSource
import org.bukkit.damage.DamageType
import org.bukkit.entity.Entity
import org.bukkit.entity.LivingEntity
import org.bukkit.entity.Player
import org.bukkit.inventory.ItemStack
import kotlin.math.cos
import kotlin.math.pow

interface AttackHelper {

    fun doWeaponAOESweep(attacker: LivingEntity, victim: LivingEntity, damage: Double, angle: Double, radius: Double? = null) {
        val sweepRadius = radius ?: attacker.location.distance(victim.location)
        val targets = attacker.getNearbyEntities(sweepRadius, sweepRadius, sweepRadius).filter {
            it != victim && it != attacker && it is LivingEntity
        }.toMutableList()
        targets.removeAll { it.passengers.contains(attacker) }

        val originDirection = victim.location.subtract(attacker.location).toVector()
        for (entity in targets) {
            if (entity !is LivingEntity) continue
            val entityDirection = entity.location.subtract(attacker.location).toVector()
            val attackAngle = originDirection.angle(entityDirection)
            if (attackAngle > angle) continue
            val damageSource = createEntityDamageSource(attacker, null, DamageType.PLAYER_ATTACK)
            AttackTracker.dealDirectHit(entity, damage, damageSource)
            entity.world.spawnParticle(Particle.SWEEP_ATTACK, entity.location, 1, 0.0, 0.0, 0.0)
        }
        attacker.world.spawnParticle(Particle.ENCHANTED_HIT, attacker.location, 12, 0.1, 0.1, 0.1)
        attacker.world.playSound(victim.location, Sound.ENTITY_PLAYER_ATTACK_SWEEP, 1.75F, 0.5F)
    }


    fun getEntitiesInArc(origin: LivingEntity, angle: Double, radius: Double): List<LivingEntity> {
        val originDirection = origin.eyeLocation.direction.clone()
        val nearby = origin.world.getNearbyLivingEntities(origin.location, radius + 0.25).filter {
            it != origin && it is LivingEntity
        }
        val entitiesInArc: MutableList<LivingEntity> = mutableListOf()
        for (entity in nearby) {
            if (entity !is LivingEntity) continue
            val entityDirection = entity.location.subtract(origin.location).toVector()
            val deltaAngle = originDirection.angle(entityDirection)
            if (deltaAngle > angle) continue
            entitiesInArc.add(entity)
        }
        return entitiesInArc
    }


    fun getWeaponAttack(item: ItemStack): Double {
        var damage = 0.0
        val attackModifiers = item.itemMeta.attributeModifiers?.get(Attribute.ATTACK_DAMAGE)
        if (!attackModifiers.isNullOrEmpty()) {
            for (modifier in attackModifiers) {
                damage += modifier.amount
            }
        }
        if (damage <= 1) {
            damage = 1.0
        }
        return damage
    }


    fun createEntityDamageSource(entity: Entity, projectile: Entity? = null, type: DamageType): DamageSource {
        val sourceBuilder = DamageSource.builder(type)
        sourceBuilder.withCausingEntity(entity)
        if (projectile != null) {
            sourceBuilder.withDirectEntity(projectile)
        } else {
            sourceBuilder.withDirectEntity(entity)
        }
        val damageSource = sourceBuilder.build()
        return damageSource
    }


    fun explosionHandler(entities: Collection<LivingEntity>, center: Location, radius: Double) {
        if (radius < 0) return
        center.world.spawnParticle(Particle.EXPLOSION, center, 1, 0.0, 0.04, 0.0)
        center.world.playSound(center, Sound.ENTITY_GENERIC_EXPLODE, SoundCategory.BLOCKS, 0.8F, 1.2F)
        for (entity in entities) {
            val distance = entity.location.distance(center)
            val power = (maxOf(radius - distance, 0.0)).pow(2.0) + (maxOf(radius - distance, 0.0)).times(1) + (radius * 0.5)
            val damageSource = DamageSource.builder(DamageType.EXPLOSION).build()
            entity.damage(power, damageSource)
        }

    }

    fun getRayTraceTarget(player: Player, reach: Double): Entity? {
        val result = player.rayTraceEntities(reach.toInt() + 1) ?: return null
        val target = result.hitEntity ?: return null
        val closestDistance = if (target is LivingEntity) {
            minOf(player.location.distance(target.location), player.eyeLocation.distance(target.location)) }
        else {
            player.location.distance(target.location)
        }
        if (reach < closestDistance) { return null }
        return target
    }

    fun dualWieldAttack(player: Player, target: LivingEntity) {
        attackWithOffHand(player, target)
        player.resetCooldown()
        player.swingOffHand()
    }

    /** Swaps hands for one attack, so the off-hand weapon hits with its own damage, speed, stats and enchantments. */
    fun attackWithOffHand(player: Player, target: LivingEntity) {
        swapHands(player)
        try {
            AttackTracker.duringOffHandAttack(player) { player.attack(target) }
        } finally {
            swapHands(player)
        }
    }

    /**
     * The game moves item attributes over only once per tick, so this does it right away. Not with
     * detectEquipmentUpdates, because that also resets the attack charge.
     */
    private fun swapHands(player: Player) {
        val handle = (player as CraftPlayer).handle
        handle.forEachHandModifier { attribute, modifier -> attribute.removeModifier(modifier.id()) }
        with(player.inventory) {
            val mainHand = itemInMainHand.clone()
            val offHand = itemInOffHand.clone()
            setItemInMainHand(offHand)
            setItemInOffHand(mainHand)
        }
        handle.forEachHandModifier { attribute, modifier -> attribute.addOrUpdateTransientModifier(modifier) }
    }

    private fun ServerPlayer.forEachHandModifier(action: (AttributeInstance, AttributeModifier) -> Unit) {
        for (slot in listOf(EquipmentSlot.MAINHAND, EquipmentSlot.OFFHAND)) {
            getItemBySlot(slot).forEachModifier(slot) { attribute, modifier ->
                attributes.getInstance(attribute)?.let { action(it, modifier) }
            }
        }
    }


    fun getEntitiesBehindConeFromAttack(
        attacker: LivingEntity,
        target: LivingEntity,
        halfAngleDeg: Double = 30.0,
        length: Double = 5.0
    ): List<Entity> {
        val direction = attacker.eyeLocation.direction.normalize()
        val halfAngleCos = cos(Math.toRadians(halfAngleDeg))

        return target.world.getNearbyEntities(target.location, length, length, length)
            .filter { it != target && it != attacker }
            .filter { entity ->
                val toEntity = entity.location.toVector()
                    .subtract(target.location.toVector())

                val dot = toEntity.dot(direction)
                if (dot <= 0) return@filter false

                if (toEntity.length() > length) return@filter false

                val cosAngle = dot / toEntity.length()
                cosAngle >= halfAngleCos
            }
    }

}