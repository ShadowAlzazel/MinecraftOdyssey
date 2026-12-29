package me.shadowalzazel.mcodyssey.common.combat

import me.shadowalzazel.mcodyssey.common.combat.DamageClass.BLUNT
import me.shadowalzazel.mcodyssey.common.combat.DamageClass.PIERCING
import me.shadowalzazel.mcodyssey.common.combat.DamageClass.SLASHING
import me.shadowalzazel.mcodyssey.common.combat.SwingStyle.STAB
import me.shadowalzazel.mcodyssey.common.combat.SwingStyle.WHACK
import me.shadowalzazel.mcodyssey.common.items.ToolType
import me.shadowalzazel.mcodyssey.util.constants.EntityTags

enum class DamageClass { PIERCING, SLASHING, BLUNT }

enum class SwingStyle { STAB, WHACK }

data class Swing(val style: SwingStyle, val ticks: Int)

/** Hits everything around the attacker within `degrees` of the target. */
data class AreaSweep(val degrees: Double, val radius: Double)

data class ThrowStats(
    val tag: String,
    val speed: Double,
    val cooldownTicks: Int,
    val hasGravity: Boolean = true,
    val throwsBothHands: Boolean = false,
    val returns: Boolean = false,
    val usesUpItem: Boolean = false,
)

/**
 * Everything special about a weapon type, one row per weapon. Leave out what a weapon doesn't have.
 * Base damage, speed and range are in [ToolType], material damage in ToolMaterial, global numbers in [CombatStats].
 *
 *   trueDamage          up to this much of a hit ignores armor, capped at the target's armor
 *   lacerating          extra damage, minus the target's armor. Strong against light targets
 *   bludgeoning         extra damage, up to half the target's armor. Strong against heavy targets
 *   sweepDamage         damage to the other targets of a sweep attack
 *   critBonus           extra damage of a critical hit, 0.6 = +60%
 *   twoHanded           gets CombatStats.TWO_HANDED_DAMAGE while the off-hand is empty
 *   offHandReach        can attack from the off-hand, up to this many blocks away
 *   minimumRange        hits closer than this deal less damage
 *   minimumCharge       share of the attack cooldown that must pass before the weapon can attack
 *   cleave, canDismount planned, nothing uses them yet
 *
 * The wiki reads this table (odyssey-wiki, scripts/extract-weapons.js): keep one `name = value` per stat.
 */
data class WeaponStats(
    val damageClass: DamageClass? = null,
    val trueDamage: Double = 0.0,
    val lacerating: Double = 0.0,
    val bludgeoning: Double = 0.0,
    val sweepDamage: Double = 0.0,
    val critBonus: Double = CombatStats.CRIT_BONUS,
    val areaSweep: AreaSweep? = null,
    val canParry: Boolean = false,
    val canCharge: Boolean = false,
    val twoHanded: Boolean = false,
    val offHandReach: Double? = null,
    val throwing: ThrowStats? = null,
    val minimumCharge: Double? = null,
    val minimumRange: Double? = null,
    val shieldDisableTicks: Int? = null,
    val swing: Swing? = null,
    val hitboxAssist: Float = CombatStats.HITBOX_ASSIST,
    val cleave: Double = 0.0,
    val canDismount: Boolean = false,
) {
    val canDualWield get() = offHandReach != null

    companion object {
        private val NONE = WeaponStats()

        fun of(weaponType: String?): WeaponStats = WEAPON_STATS[weaponType] ?: NONE
        fun of(toolType: ToolType): WeaponStats = of(toolType.toolName)
    }
}

private val WEAPON_STATS: Map<String, WeaponStats> = mapOf(
    ToolType.SPEAR.toolName to WeaponStats(
        damageClass = PIERCING, trueDamage = 1.0,
        swing = Swing(STAB, 12)),

    ToolType.CUTLASS.toolName to WeaponStats(
        damageClass = SLASHING, sweepDamage = 1.0,
        offHandReach = 2.8,
        swing = Swing(WHACK, 10)),

    ToolType.KATANA.toolName to WeaponStats(
        damageClass = SLASHING, sweepDamage = 2.0, critBonus = 0.6,
        canParry = true,
        swing = Swing(WHACK, 11), hitboxAssist = 0.35F),

    ToolType.LONGSWORD.toolName to WeaponStats(
        damageClass = SLASHING, sweepDamage = 2.0,
        canParry = true,
        swing = Swing(WHACK, 13), hitboxAssist = 0.35F),

    ToolType.RAPIER.toolName to WeaponStats(
        damageClass = PIERCING,
        canParry = true,
        swing = Swing(STAB, 8)),

    ToolType.SABER.toolName to WeaponStats(
        damageClass = SLASHING, lacerating = 1.0, sweepDamage = 2.0,
        canParry = true,
        swing = Swing(WHACK, 10)),

    ToolType.CHAKRAM.toolName to WeaponStats(
        damageClass = SLASHING, sweepDamage = 3.0, areaSweep = AreaSweep(degrees = 175.0, radius = 1.5),
        offHandReach = 2.7,
        throwing = ThrowStats(EntityTags.THROWN_CHAKRAM, speed = 2.1, cooldownTicks = 60,
            hasGravity = false, throwsBothHands = true, returns = true),
        swing = Swing(WHACK, 8), cleave = 1.0),

    ToolType.DAGGER.toolName to WeaponStats(
        damageClass = PIERCING, trueDamage = 1.0, sweepDamage = 1.0,
        canParry = true, offHandReach = 2.7,
        swing = Swing(STAB, 8)),

    ToolType.KUNAI.toolName to WeaponStats(
        damageClass = PIERCING,
        throwing = ThrowStats(EntityTags.THROWN_KUNAI, speed = 1.6, cooldownTicks = 30),
        swing = Swing(STAB, 8)),

    ToolType.SICKLE.toolName to WeaponStats(
        damageClass = SLASHING, sweepDamage = 2.0,
        canParry = true, shieldDisableTicks = 40,
        swing = Swing(WHACK, 8), hitboxAssist = 0.45F),

    ToolType.CLAYMORE.toolName to WeaponStats(
        damageClass = SLASHING, sweepDamage = 3.0,
        canParry = true, twoHanded = true, minimumCharge = 0.3,
        swing = Swing(STAB, 16), hitboxAssist = 0.4F),

    ToolType.KRIEGSMESSER.toolName to WeaponStats(
        damageClass = SLASHING, sweepDamage = 3.0,
        canParry = true, minimumCharge = 0.3,
        swing = Swing(WHACK, 14), hitboxAssist = 0.4F),

    ToolType.ZWEIHANDER.toolName to WeaponStats(
        damageClass = SLASHING, sweepDamage = 4.0,
        canParry = true, twoHanded = true, minimumCharge = 0.3,
        swing = Swing(WHACK, 16), hitboxAssist = 0.45F, canDismount = true),

    ToolType.HALBERD.toolName to WeaponStats(
        damageClass = PIERCING, trueDamage = 3.0,
        twoHanded = true, minimumCharge = 0.5, shieldDisableTicks = 60,
        swing = Swing(STAB, 18), cleave = 1.0, canDismount = true),

    ToolType.PIKE.toolName to WeaponStats(
        damageClass = PIERCING, trueDamage = 3.0,
        canCharge = true, minimumCharge = 0.5,
        swing = Swing(STAB, 18), hitboxAssist = 0.35F, canDismount = true),

    ToolType.POLEAXE.toolName to WeaponStats(
        damageClass = PIERCING, trueDamage = 2.0, bludgeoning = 1.0,
        canParry = true, shieldDisableTicks = 80,
        swing = Swing(STAB, 14), cleave = 2.0),

    ToolType.GLAIVE.toolName to WeaponStats(
        damageClass = SLASHING,
        shieldDisableTicks = 80,
        swing = Swing(WHACK, 12)),

    ToolType.DOUBLE_AXE.toolName to WeaponStats(
        damageClass = SLASHING,
        offHandReach = 3.0, shieldDisableTicks = 100,
        hitboxAssist = 0.35F),

    ToolType.LONGAXE.toolName to WeaponStats(
        damageClass = SLASHING, critBonus = 0.75,
        minimumCharge = 0.5, shieldDisableTicks = 100,
        swing = Swing(WHACK, 14), cleave = 3.0),

    ToolType.WARHAMMER.toolName to WeaponStats(
        damageClass = BLUNT, trueDamage = 1.0, bludgeoning = 4.0,
        shieldDisableTicks = 60),

    ToolType.SCYTHE.toolName to WeaponStats(
        damageClass = SLASHING, sweepDamage = 5.0, areaSweep = AreaSweep(degrees = 120.0, radius = 3.0),
        hitboxAssist = 0.7F),

    ToolType.BATTLESAW.toolName to WeaponStats(
        damageClass = SLASHING,
        hitboxAssist = 0.45F),

    ToolType.SHURIKEN.toolName to WeaponStats(
        damageClass = SLASHING,
        throwing = ThrowStats(EntityTags.THROWN_SHURIKEN, speed = 2.6, cooldownTicks = 4, usesUpItem = true)),

    // Not in ToolType yet
    "arm_blade" to WeaponStats(
        damageClass = SLASHING),

    "lance" to WeaponStats(
        damageClass = PIERCING,
        canCharge = true, minimumRange = 1.0,
        swing = Swing(STAB, 18)),
)
