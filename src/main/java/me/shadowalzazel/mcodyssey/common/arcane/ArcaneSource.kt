package me.shadowalzazel.mcodyssey.common.arcane

import me.shadowalzazel.mcodyssey.common.combat.AttackHelper
import org.bukkit.Material
import org.bukkit.Particle
import org.bukkit.block.Block
import org.bukkit.block.BlockFace
import org.bukkit.damage.DamageType
import org.bukkit.entity.EntityType
import org.bukkit.entity.LivingEntity
import org.bukkit.inventory.ItemStack
import org.bukkit.util.Vector

class ArcaneCaster(
    val entityCaster: org.bukkit.entity.Entity? = null,
    val blockCaster: Block? = null
) {

    val isBlock: Boolean
    val isEntity: Boolean

    init {
        isEntity = entityCaster != null
        isBlock = blockCaster != null
    }

    fun convertToTarget(): ArcaneTarget {
        return if (isBlock) {
            ArcaneTarget(blockTarget = blockCaster)
        } else {
            ArcaneTarget(entityTarget = entityCaster!!)
        }
    }

    fun getLocation(): org.bukkit.Location {
        return if (isEntity) {
            entityCaster!!.location
        } else {
            blockCaster!!.location.toCenterLocation()
        }
    }

    fun toEntityList(): List<LivingEntity> {
        val entityList = mutableListOf<LivingEntity>()
        if (entityCaster is LivingEntity) entityList.add(entityCaster)
        return entityList
    }
}

class ArcaneTarget(
    val entityTarget: org.bukkit.entity.Entity? = null,
    val blockTarget: Block? = null
) {

    val isBlock: Boolean
    val isEntity: Boolean

    init {
        isEntity = entityTarget != null
        isBlock = blockTarget != null
    }

    fun getLocation(): org.bukkit.Location {
        return if (isEntity) {
            entityTarget!!.location
        } else {
            blockTarget!!.location
        }
    }

    fun toEntityList(): List<LivingEntity> {
        val entityList = mutableListOf<LivingEntity>()
        if (entityTarget is LivingEntity) entityList.add(entityTarget)
        return entityList
    }
}

/**
 * The element of a spell; fixed once casting starts. Each element overrides
 * affectEntity (default: scaled damage) and affectBlock (default: nothing), so a new element
 * is just a new `data object`.
 */
sealed class ArcaneSource(
    val name: String,
    val damageType: DamageType,
    val particle: Particle,
) : AttackHelper {

    companion object : RuneDataManager {
        fun getSourceFromRawItem(item: ItemStack): ArcaneSource? {
            return when (item.getItemNameId()) {
                "ruby" -> Fire
                "neptunian" -> Frost
                "amethyst_shard" -> Magic
                "jovianite" -> Radiant
                "jade" -> Aero
                "ender_eye" -> Void
                "soul_quartz" -> Soul
                "arcane_blade" -> Magic
                "arcane_book" -> Magic
                "arcane_wand" -> Magic
                "warping_wand" -> Soul
                "arcane_scepter" -> Magic
                "arcane_pen" -> Magic
                "spell_scroll" -> Magic
                else -> null
            }
        }

        private val UNDEAD = setOf(
            EntityType.ZOMBIE, EntityType.ZOMBIE_VILLAGER, EntityType.HUSK, EntityType.DROWNED,
            EntityType.ZOMBIFIED_PIGLIN, EntityType.SKELETON, EntityType.STRAY, EntityType.BOGGED,
            EntityType.WITHER_SKELETON, EntityType.PHANTOM, EntityType.WITHER,
            EntityType.SKELETON_HORSE, EntityType.ZOMBIE_HORSE
        )

        fun isUndead(entity: LivingEntity): Boolean = entity.type in UNDEAD
    }

    abstract val damageMultiplier: Double

    fun invoke(target: ArcaneTarget, caster: ArcaneCaster, direction: Vector, bonus: Double = 0.0) {
        val entity = target.entityTarget
        if (target.isEntity && entity is LivingEntity) {
            affectEntity(entity, caster, direction, bonus)
        }
        val block = target.blockTarget
        if (target.isBlock && block != null) {
            affectBlock(block, caster, direction, bonus)
        }
    }

    protected open fun affectEntity(target: LivingEntity, caster: ArcaneCaster, direction: Vector, bonus: Double) {
        dealDamage(target, caster, damageMultiplier + bonus)
    }

    protected open fun affectBlock(block: Block, caster: ArcaneCaster, direction: Vector, bonus: Double) {}

    protected fun dealDamage(target: LivingEntity, caster: ArcaneCaster, amount: Double) {
        if (amount <= 0.0) return
        if (caster.isEntity) {
            target.damage(amount, createEntityDamageSource(caster.entityCaster!!, null, damageType))
        } else {
            target.damage(amount)
        }
    }

    // Burns entities and ignites the space above a struck block.
    data object Fire : ArcaneSource("fire", DamageType.ON_FIRE, Particle.FLAME) {
        override val damageMultiplier = 2.0

        override fun affectEntity(target: LivingEntity, caster: ArcaneCaster, direction: Vector, bonus: Double) {
            dealDamage(target, caster, damageMultiplier + bonus)
            target.fireTicks += 40
        }

        override fun affectBlock(block: Block, caster: ArcaneCaster, direction: Vector, bonus: Double) {
            val above = block.getRelative(BlockFace.UP)
            if (above.type.isAir) above.type = Material.FIRE
        }
    }

    // Chills entities, freezes water and glazes lava.
    data object Frost : ArcaneSource("frost", DamageType.FREEZE, Particle.SNOWFLAKE) {
        override val damageMultiplier = 2.0

        override fun affectEntity(target: LivingEntity, caster: ArcaneCaster, direction: Vector, bonus: Double) {
            dealDamage(target, caster, damageMultiplier + bonus)
            target.freezeTicks += 60
        }

        override fun affectBlock(block: Block, caster: ArcaneCaster, direction: Vector, bonus: Double) {
            when (block.type) {
                Material.WATER -> block.type = Material.ICE
                Material.LAVA -> block.type = Material.OBSIDIAN
                else -> {}
            }
        }
    }

    // Reliable baseline: high scaling, no side effects.
    data object Magic : ArcaneSource("magic", DamageType.MAGIC, Particle.WITCH) {
        override val damageMultiplier = 3.0
    }

    // Double damage to undead; mends the living.
    data object Radiant : ArcaneSource("radiant", DamageType.MAGIC, Particle.WAX_OFF) {
        override val damageMultiplier = 2.0

        override fun affectEntity(target: LivingEntity, caster: ArcaneCaster, direction: Vector, bonus: Double) {
            if (isUndead(target)) {
                dealDamage(target, caster, (damageMultiplier + bonus) * 2.0)
            } else {
                target.heal(damageMultiplier + bonus)
                target.world.spawnParticle(Particle.HEART, target.eyeLocation, 3, 0.3, 0.3, 0.3)
            }
        }
    }

    // True damage: lowers health directly, ignoring armour and resistance.
    data object Soul : ArcaneSource("soul", DamageType.MAGIC, Particle.SCULK_SOUL) {
        override val damageMultiplier = 1.0

        override fun affectEntity(target: LivingEntity, caster: ArcaneCaster, direction: Vector, bonus: Double) {
            val amount = damageMultiplier + bonus
            target.health = (target.health - amount).coerceAtLeast(0.0)
            target.playHurtAnimation(0f)
        }
    }

    // Knocks entities back and blasts loose blocks into debris.
    data object Aero : ArcaneSource("aero", DamageType.MAGIC, Particle.SMALL_GUST) {
        override val damageMultiplier = 2.0

        override fun affectEntity(target: LivingEntity, caster: ArcaneCaster, direction: Vector, bonus: Double) {
            dealDamage(target, caster, damageMultiplier + bonus)
            val push = direction.clone().normalize().multiply(2.0).setY(0.4)
            target.velocity = target.velocity.add(push)
        }

        override fun affectBlock(block: Block, caster: ArcaneCaster, direction: Vector, bonus: Double) {
        }
    }

    // Blinks entities away and unmakes blocks without drops.
    data object Void : ArcaneSource("void", DamageType.OUT_OF_WORLD, Particle.ENCHANT) {
        override val damageMultiplier = 3.0

        override fun affectEntity(target: LivingEntity, caster: ArcaneCaster, direction: Vector, bonus: Double) {
            dealDamage(target, caster, damageMultiplier + bonus)
            blink(target)
        }

        override fun affectBlock(block: Block, caster: ArcaneCaster, direction: Vector, bonus: Double) {
            block.world.spawnParticle(Particle.PORTAL, block.location.toCenterLocation(), 20, 0.3, 0.3, 0.3)
        }

        private fun blink(target: LivingEntity) {
            val from = target.location
            val dest = from.clone().add((Math.random() - 0.5) * 6.0, 0.0, (Math.random() - 0.5) * 6.0)
            target.world.spawnParticle(Particle.PORTAL, from, 30, 0.2, 0.5, 0.2)
            target.teleport(dest)
            target.world.spawnParticle(Particle.PORTAL, dest, 30, 0.2, 0.5, 0.2)
        }
    }
}