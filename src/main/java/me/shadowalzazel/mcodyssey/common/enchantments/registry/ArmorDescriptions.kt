package me.shadowalzazel.mcodyssey.common.enchantments.registry

internal object ArmorDescriptions {
    fun lines(name: String, level: Int): List<String>? = when (name) {
        "aerodynamic" -> listOf(
            "- Reduce air drag by ${5 * level}%=[level x 5].")
        "analysis" -> listOf(
            "- Increase experience gained by ${level * 10}%=[level x 10].")
        "antibonk" -> listOf(
            "- Reduce critical hit damage by ${level * 10}%=[level x 10].",
            "- Reduce smashing damage by ${level * 4}%=[level x 4].")
        "beastly" -> listOf(
            "- Increase health by ${level * 0.5}=[level x 0.5] hearts.",
            "- Increase size by ${level * 3}%=[level x 3].")
        "blurcise" -> listOf(
            "- While moving, take ${level * 8}%=[level x 8] reduced damage.")
        "brawler" -> listOf(
            "- When surrounded (by 3 or more enemies within a 4 block radius),",
            "take ${level * 3}%=[level x 3] reduced damage.")
        "bouncy" -> listOf(
            "- Increase bounciness by ${10 * level}%=[level x 10].")
        "bulwark" -> listOf(
            "- Increase armor by ${2 * level}%=[level x 2].")
        "claw_climbing" -> listOf(
            "- Increase automatic step height by $level=[level] blocks.")
        "cloud_strider" -> listOf(
            "- Crouching in the air causes a small jump. This can only be done $level times.")
        "cowardice" -> listOf(
            "- Get knock backed further and gain speed $level=[level] for 6 seconds when hit.")
        "devastating_drop" -> listOf(
            "- When sneaking, converts fall damage into AoE damage at ${25 * level}%=[level x 25] potency.")
        "fairy_fare" -> listOf(
            "- Eating food recovers ${25 * level}%=[level x 25] of its hunger as health.")
        "heartened" -> listOf(
            "- Increase max health by ${level * 10}%=[level x 10].")
        "ignore_pain" -> listOf(
            "- Decrease Invulnerable time when hit by ${(level * 0.1).format(2)}=[level x 0.1] seconds",
            "but gain absorption for ${5 - level}=[5 - level] seconds.")
        "illumineye" -> listOf(
            "- Taking or dealing damage to an entity within line of sight applies",
            "Glowing I for ${3 + (level * 2)}=[3 + (level x 2)] seconds.")
        "leap_frog" -> listOf(
            "- Increase jump height by ${level * 25}%=[level x 25]; the jump strength is doubled when sneaking.")
        "magic_protection" -> listOf(
            "- Reduce post mitigated magic damage by ${level * 4}%=[level x 4].")
        "mandiblemania" -> listOf(
            "- Dealing damage restores your saturation by ${level * 2}%=[level x 2].")
        "molten_core" -> listOf(
            "- Enemies that attack the wearer are set on fire for ${4 * level}=[level x 4] seconds.",
            "This effect is doubled when on fire, magma or in lava.")
        "moon_walker" -> listOf(
            "- Reduce gravity by ${level * 10}%=[level x 10].")
        "opticalization" -> listOf(
            "- Getting damaged by an entity or attacking an entity within",
            "forces the wearer and entity to target each other.")
        "reckless" -> listOf(
            "- Deal ${level * 7.5}%=[level x 7.5] increased damage but receive ${level * 5}%=[level x 5] more damage.")
        "relentless" -> listOf(
            "- While below 40% health, take ${level * 5}%=[level x 5] reduced damage.")
        "reinforced_plating" -> listOf(
            "- Increase armor toughness by ${level * 10}%=[level x 10].")
        "revitalize" -> listOf(
            "- Increase health regeneration amount by ${(level * 5)}=[level x 5]%")
        "root_boots" -> listOf(
            "- Reduce knockback by ${10 * level}%=[10 x level]. This is doubled when crouching.")
        "sculk_sensitive" -> listOf(
            "- On sneak, sense moving entities within a ${5 + (level * 5)}=[5 + (level x 5)] block radius.")
        "slip_n_slide" -> listOf(
            "- Reduce surface friction by ${20 * level}%=[level x 20].")
        "speedy_spurs" -> listOf(
            "- Increases the Base movement speed of ridden mounts by ${level * 0.1}%=[level x 10]")
        "squidify" -> listOf(
            "- Getting hit applies Blindness I for ${level + 1}=[level + 1] seconds",
            "and Slowness I to enemies for ${level + 1}=[level + 1] seconds.")
        "sslither_ssight" -> listOf(
            "- Taking damage by an entity within line of sight disables",
            "their movement for ${0.5 * level}=[0.5 x level] seconds." )
        "static_socks" -> listOf(
            "- Gain a static charge every time you sneak maxed at ${level * 2}=[level x 2].",
            "Attacking an entity discharges all stacks for $level=[level] Electric damage.")
        "styx_rose" -> listOf(
            "- Applies Wither II for ${level * 4}=[level x 4] seconds to enemies",
            "that attacked the wearer.",
            "- While below ${level * 15}%=[level x 15] health, projectiles miss the wearer.")
        "untouchable" -> listOf(
            "- Increase invulnerable time by 0.5 seconds.")
        "veiled_in_shadow" -> listOf(
            "- Gain invulnerable time negatively proportional to light level.",
            "Reduce required light level by $level=[level].")
        "vigor" -> listOf(
            "- Deal ${level * 4}%=[level x 4] increased damage while above 60% health.")
        "void_jump" -> listOf(
            "- When flying, using an ender pearl teleports ${5 + (level) * 5}=[5 + (level x 5)] blocks in your direction.")
        else -> null
    }
}
