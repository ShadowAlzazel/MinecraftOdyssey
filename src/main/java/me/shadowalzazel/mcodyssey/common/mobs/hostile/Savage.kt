package me.shadowalzazel.mcodyssey.common.mobs.hostile

import me.shadowalzazel.mcodyssey.common.mobs.EntityNode
import me.shadowalzazel.mcodyssey.common.mobs.gearNode
import me.shadowalzazel.mcodyssey.common.mobs.MobArchetypes
import me.shadowalzazel.mcodyssey.common.mobs.MobDefinition
import me.shadowalzazel.mcodyssey.common.mobs.WeaponNode
import me.shadowalzazel.mcodyssey.common.mobs.MobArchetypes.buildSavageKnightWeapon
import me.shadowalzazel.mcodyssey.util.constants.EntityTags
import net.kyori.adventure.text.Component
import net.kyori.adventure.text.format.TextColor
import org.bukkit.Location
import org.bukkit.Material
import org.bukkit.World
import org.bukkit.entity.EntityType
import org.bukkit.entity.Zombie
import org.bukkit.entity.ZombieHorse
import org.bukkit.inventory.ItemStack
import org.bukkit.potion.PotionEffect
import org.bukkit.potion.PotionEffectType

object Savage {

    private val color = TextColor.color(220, 216, 75)
    private val savage = MobArchetypes.SAVAGE.definition.withEntityType(EntityType.ZOMBIE) { mob ->
        mob.addScoreboardTag(EntityTags.SAVAGE)
        mob.customName(Component.text("Savage", color))
    }
    private val knightDefinition = savage.copy(
        entity = savage.entity.copy(prepare = { mob ->
            savage.entity.prepare(mob)
            mob.customName(Component.text("Savage Knight", color))
        }),
        gear = gearNode(WeaponNode(::buildSavageKnightWeapon)) { mob, weapon ->
            mob.equipment?.also {
                it.setItemInOffHand(ItemStack(Material.AIR))
                it.setItemInMainHand(weapon)
            }
        },
    )

    fun spawn(world: World, location: Location): Zombie =
        savage.resolve().spawn(world, location) as Zombie

    fun spawnKnight(world: World, location: Location): Pair<Zombie, ZombieHorse> {
        val knight = knightDefinition.resolve().spawn(world, location) as Zombie
        val mount = MobDefinition(EntityNode(type = EntityType.ZOMBIE_HORSE, finish = { mob ->
            val horse = mob as ZombieHorse
            horse.isTamed = false
            horse.addPassenger(knight)
            horse.addPotionEffects(listOf(
                PotionEffect(PotionEffectType.HEALTH_BOOST, 20 * 300, 25),
                PotionEffect(PotionEffectType.SPEED, 20 * 300, 2)
            ))
            horse.health = 100.0
        })).resolve().spawn(world, location) as ZombieHorse
        return knight to mount
    }
}
