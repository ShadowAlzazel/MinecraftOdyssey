package me.shadowalzazel.mcodyssey.common.enchantments.registry

import kotlin.math.pow

internal object VanillaDescriptions {
    fun lines(name: String, level: Int): List<String>? = when (name) {
        "curse_of_vanishing" -> listOf(
            "- Item disappears on death.")
        "curse_of_binding" -> listOf(
            "- Item cannot be removed from armor slots.")
        "lure" -> listOf(
            "- Decreases wait time for something to appear by ${level * 5}=[level x 5] seconds.")
        "luck_of_the_sea" -> listOf(
            "- Increases the chance of treasure catches by around ${level * 2.1}%=[level x 2.1].")
        "mending" -> listOf(
            "- Repairs the item using experience.")
        "unbreaking" -> listOf(
            "- Increases effective Durability by ${level * 100}%=[level x 100].")
        "protection" -> listOf(
            "- Reduce post mitigated physical damage by ${level * 4}%=[level x 4].")
        "projectile_protection" -> listOf(
            "- Reduce post mitigated projectile damage by ${level * 8}%=[level x 8].")
        "fire_protection" -> listOf(
            "- Reduce post mitigated fire damage by ${level * 8}%=[level x 8].",
            "- Reduce burn time by ${level * 15}%=[level x 15].")
        "blast_protection" -> listOf(
            "- Reduce post mitigated explosion damage by ${level * 8}%=[level x 8].",
            "- Reduce explosion knockback by ${level * 15}%=[level x 15].")
        "thorns" -> listOf(
            "- Attackers have a ${level * 15}%=[level x 15] to take 1-4 damage.")
        "aqua_affinity" -> listOf(
            "- Increases under water mining speed to surface levels.")
        "respiration" -> listOf(
            "- Extends underwater breathing time by ${level * 15}=[level x 15] seconds.",
            "- Adds a ${level}/${level + 1}=[level / (level + 1)] chance to not take drowning damage.")
        "swift_sneak" -> listOf(
            "- Increase player crouching speed by ${level * 15}%=[level x 15].")
        "feather_falling" -> listOf(
            "- Reduce fall damage taken by ${level * 12}%=[level x 12].")
        "depth_strider" -> listOf(
            "- Increase underwater swimming speed by ${level * 33}%=[level x 33].")
        "frost_walker" -> listOf(
            "- While moving on ground, water blocks are turned to frosted ice within",
            "a ${2 + level}=[2 + level] block circle radius.")
        "soul_speed" -> listOf(
            "- Increase player speed on soul sand and soul soil by ${30 + (level * 10.5)}%=[30 + (level x 10.5)].")
        "sharpness" -> listOf(
            "- Increase Base Melee Damage by ${0.5 * level + 0.5}=[0.5 + (0.5 x level)].")
        "smite" -> listOf(
            "- Increase Base Melee Damage to undead mobs by ${2.5 * level}=[2.5 x level]")
        "bane_of_arthropods" -> listOf(
            "- Increase Base Melee Damage to arthropod mobs by ${2.5 * level}=[2.5 x level]",
            "- Inflicts Slowness IV to an arthropod for around 1-${1 + (0.5 * level)}=[1 + 0.5 x level] seconds.")
        "knockback" -> listOf(
            "- The target is knock backed further by around ${(1.6 + (2.6 * level)).format(2)}=[1.6 + 2.6 x level] blocks.")
        "sweeping_edge" -> listOf(
            "- Increases damage dealt by a sweep attack to ${level}/${level + 1}=[level / (level + 1)]")
        "fire_aspect" -> listOf(
            "- Set the target on fire for ${level * 4}=[level x 4] seconds.")
        "looting" -> listOf(
            "- Increases the max number of common drops by ${level}=[level].",
            "- Increases the chance of rare loot by ${level}%=[level].")
        "silk_touch" -> listOf(
            "- Causes blocks to drop themselves.")
        "fortune" -> listOf(
            "- Increases the number of drops on average by around ${(level + 1) / 2}=[(level + 1) / 2].")
        "efficiency" -> listOf(
            "- Increases mining speed when using the correct tool by ${(level * 1.0).pow(2)}=[level ^ 2].")
        "riptide" -> listOf(
            "- Throwing a trident in the rain or in the water launches the player",
            "for ${6 * level + 3}=[3 + (level x 6)] blocks.")
        "channeling" -> listOf(
            "- Throwing a trident summons a lightning bolt during a lightning storm.")
        "loyalty" -> listOf(
            "- Trident returns after being thrown")
        "impaling" -> listOf(
            "- Increase trident damage to aquatic mobs by ${2.5 * level}=[2.5 x level]")
        "breach" -> listOf(
            "- Reduce armor effectiveness on hit by ${level * 10}%=[level x 10].")
        "density" -> listOf(
            "- Increase damage dealt per block fallen by ${level * 0.5}=[level x 0.5].")
        "wind_burst" -> listOf(
            "- Launches the player upward on a smash attack for ${level * 8}=[level x 8] blocks.")
        "piercing" -> listOf(
            "- Projectiles can pass through a max of ${level + 1}=[level + 1] entities.")
        "multishot" -> listOf(
            "- Fires 3 arrows at the same time.")
        "quick_charge" -> listOf(
            "- Decrease crossbow charging time by ${0.25 * level}=[level x 0.25] seconds.")
        "infinity" -> listOf(
            "- Standard arrows are not consumed.")
        "flame" -> listOf(
            "- Arrows are ignited and deal fire damage.")
        "punch" -> listOf(
            "- Increase arrow knockback by ${level * 3}=[level x 3] blocks.")
        "power" -> listOf(
            "- Increase arrow damage by ${25 + level * 25}%=[25 + (level x 25)].")
        else -> null
    }
}
