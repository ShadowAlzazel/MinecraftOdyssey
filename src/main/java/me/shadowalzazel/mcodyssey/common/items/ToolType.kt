package me.shadowalzazel.mcodyssey.common.items

import me.shadowalzazel.mcodyssey.util.constants.WeaponMaps

enum class ToolType(
    val toolName: String,
    val fullName: String,
    val baseDamage: Double,
    val baseSpeed: Double,
    val vanillaBase: String,
    val bonusRange: Double? = null
) {
    SWORD("sword", "Sword", 3.0, 1.6, "sword"),
    PICKAXE("pickaxe", "Pickaxe", 1.0, 1.2,  "pickaxe"),
    AXE("axe", "Axe", 5.0, 1.0, "axe"),
    SHOVEL("shovel", "Shovel", 1.5, 1.0, "shovel"),
    HOE("hoe", "Hoe", 0.0, 1.6, "hoe"),
    SPEAR("spear", "Spear", 0.0, 1.0, "spear"),

    CUTLASS("cutlass", "Cutlass", 2.5, 2.1, "sword"),
    KATANA("katana", "Katana", 3.0, 1.7, "sword", 0.2),
    LONGSWORD("longsword", "Longsword", 4.0, 1.5, "sword", 0.3),
    RAPIER("rapier", "Rapier", 1.5, 3.5, "sword"),
    SABER("saber", "Saber", 3.0, 1.8, "sword"),

    CHAKRAM("chakram", "Chakram", 1.5, 2.5, "sword", -0.3),
    DAGGER("dagger", "Dagger", 1.0, 3.0, "sword", -0.3),
    KUNAI("kunai", "Kunai", 1.0, 2.5, "sword"),
    SICKLE("sickle", "Sickle", 1.5, 2.7, "sword", -0.2),

    CLAYMORE("claymore", "Claymore", 6.5, 1.1, "sword", 0.5),
    KRIEGSMESSER("kriegsmesser", "Kriegsmesser", 6.0, 1.3, "sword", 0.5),
    ZWEIHANDER("zweihander", "Zweihander", 7.0, 0.8, "sword", 1.0),

    HALBERD("halberd", "Halberd", 4.0, 0.8, "spear",2.0),
    PIKE("pike", "Pike", 6.0, 0.6, "spear", 3.0),
    POLEAXE("poleaxe", "Poleaxe", 4.0, 1.1, "axe", 1.0),
    GLAIVE("glaive", "Glaive", 4.0, 1.2, "axe", 1.0),

    DOUBLE_AXE("double_axe", "Double Axe", 5.0, 1.0, "axe", 0.0),
    LONGAXE("longaxe", "Longaxe", 6.0, 0.9, "axe", 0.5),

    WARHAMMER("warhammer", "Warhammer", 4.0, 1.4, "pickaxe"),

    SCYTHE("scythe", "Scythe", 3.0, 1.1, "hoe", 1.0),
    BATTLESAW("battlesaw", "Battlesaw", 4.0, 1.0, "axe", 1.0),

    SHURIKEN("shuriken", "Shuriken", 0.5, 1.0, "iron_nugget");

    companion object {
        private val VANILLA = listOf(SWORD, PICKAXE, SHOVEL, HOE, AXE, SPEAR)
        fun getVanillaTypes(): List<ToolType> = VANILLA

        private val ODYSSEY = listOf(
            CLAYMORE,
            CUTLASS,
            KATANA,
            LONGSWORD,
            RAPIER,
            SABER,

            CHAKRAM,
            DAGGER,
            KUNAI,
            SICKLE,

            KRIEGSMESSER,
            ZWEIHANDER,

            HALBERD,
            PIKE,

            DOUBLE_AXE,
            GLAIVE,
            LONGAXE,
            POLEAXE,

            WARHAMMER,
            SCYTHE,
            BATTLESAW)
        fun getOdysseyTypes(): List<ToolType> = ODYSSEY

        fun getFromName(name: String): ToolType? = entries.find { name == it.toolName }
    }

    fun canParry(): Boolean {
        return WeaponMaps.CAN_PARRY.contains(this.toolName)
    }

    fun isThrowable(): Boolean {
        return WeaponMaps.THROWABLE.contains(this.toolName)
    }

    fun isDualWieldable(): Boolean {
        return WeaponMaps.DUAL_WIELDABLE.contains(this.toolName)
    }

    fun hasSwingAnimation(): Boolean {
        return WeaponMaps.STAB_ANIMATION.contains(this.toolName) || WeaponMaps.WHACK_ANIMATION.contains(this.toolName)
    }

    fun canKineticCharge(): Boolean {
        return WeaponMaps.CAN_KINETIC_CHARGE.contains(this.toolName)
    }

}

