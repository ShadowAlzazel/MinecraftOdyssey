package me.shadowalzazel.mcodyssey.common.mobs.hostile

import me.shadowalzazel.mcodyssey.common.mobs.MobArchetypes
import me.shadowalzazel.mcodyssey.util.constants.EntityTags
import net.kyori.adventure.text.Component
import net.kyori.adventure.text.format.TextColor
import org.bukkit.Location
import org.bukkit.World
import org.bukkit.entity.EntityType
import org.bukkit.entity.Stray

object Ruined {

    private val definition = MobArchetypes.RUINED.definition.withEntityType(EntityType.STRAY) { mob ->
        mob.addScoreboardTag(EntityTags.RUINED)
        mob.customName(Component.text("Ruined", TextColor.color(220, 216, 75)))
    }

    fun spawn(world: World, location: Location): Stray =
        definition.resolve().spawn(world, location) as Stray
}
