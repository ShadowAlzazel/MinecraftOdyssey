package me.shadowalzazel.mcodyssey.server.commands.admin

import me.shadowalzazel.mcodyssey.common.mobs.EntityNode
import me.shadowalzazel.mcodyssey.common.mobs.MobArchetypes
import me.shadowalzazel.mcodyssey.common.mobs.MobDefinition
import me.shadowalzazel.mcodyssey.common.mobs.MobEquipment
import me.shadowalzazel.mcodyssey.common.mobs.MobVector
import me.shadowalzazel.mcodyssey.common.mobs.OdysseyMobs
import me.shadowalzazel.mcodyssey.common.mobs.WeaponNode
import me.shadowalzazel.mcodyssey.common.mobs.gearNode
import me.shadowalzazel.mcodyssey.util.constants.EntityTags
import net.kyori.adventure.text.Component
import org.bukkit.Location
import org.bukkit.attribute.Attribute
import org.bukkit.command.Command
import org.bukkit.command.CommandSender
import org.bukkit.command.TabExecutor
import org.bukkit.entity.LivingEntity
import org.bukkit.entity.Player
import org.bukkit.inventory.ItemStack

class SummonMob : TabExecutor {
    override fun onCommand(sender: CommandSender, command: Command, label: String, args: Array<out String>): Boolean {
        if (sender !is Player || !sender.isOp) {
            sender.sendMessage("Only in-game operators can use this command.")
            return true
        }
        if (args.isEmpty()) return false
        val request = try {
            MobSummonRequest.parse(args)
        } catch (exception: IllegalArgumentException) {
            sender.sendMessage(exception.message ?: "Invalid summon options.")
            return true
        }

        val spawn = request.resolve()
        val location = sender.location
        val spawned = (1..request.count).count { spawn(location)?.isValid == true }
        sender.sendMessage("Summoned " + spawned + " of " + request.count + " requested " + args[0] + ".")
        return true
    }

    override fun onTabComplete(
        sender: CommandSender, command: Command, alias: String, args: Array<out String>,
    ): List<String> = if (sender is Player && sender.isOp) MobSummonRequest.suggest(args) else emptyList()

    private fun MobSummonRequest.resolve(): (Location) -> LivingEntity? {
        val overrides = overrideDefinition().resolve()
        return when (val base = source) {
            is SummonSource.Named -> { location ->
                (OdysseyMobs.spawn(base.id, location.world, location) as? LivingEntity)?.also(overrides::applyTo)
            }
            is SummonSource.Vanilla -> {
                val vector = vanillaVector(base).then(overrides)
                val spawn: (Location) -> LivingEntity = { location ->
                    vector.spawn(location.world, location, beforeSpawn = { mob -> mob.addScoreboardTag(EntityTags.SPAWN_HANDLED) })
                }
                spawn
            }
        }
    }

    private fun MobSummonRequest.vanillaVector(source: SummonSource.Vanilla): MobVector {
        val tags = if (giant) setOf(EntityTags.GIANT) else emptySet()
        val base = MobDefinition(EntityNode(type = source.type, prepare = { mob ->
            tags.forEach(mob::addScoreboardTag)
        })).resolve()
        val traits = profile?.resolve(source.type, tags)
            ?: if (giant) MobArchetypes.GIANT.definition.resolve() else return base
        return base.then(traits)
    }

    private fun MobSummonRequest.overrideDefinition(): MobDefinition {
        val entity = EntityNode(finish = { mob ->
            name?.let {
                mob.customName(Component.text(it))
                mob.isCustomNameVisible = true
            }
            ai?.let(mob::setAI)
            health?.let { requested ->
                mob.getAttribute(Attribute.MAX_HEALTH)?.let { attribute ->
                    attribute.baseValue = requested
                    mob.health = attribute.value
                }
            }
            damage?.let { mob.getAttribute(Attribute.ATTACK_DAMAGE)?.baseValue = it }
            scale?.let { mob.getAttribute(Attribute.SCALE)?.baseValue = it }
        })
        val equipment = if (gear == null && weapon == null) null else {
            gearNode(weapon?.let { material -> WeaponNode { ItemStack(material) } }) { mob, item ->
                if (gear == SummonGear.NONE) mob.equipment?.clear()
                gear?.preset?.let { MobEquipment.equipArmored(mob, it(), enchantWeapon = true, replaceOldWeapon = true) }
                if (item != null) mob.equipment?.setItemInMainHand(item)
            }
        }
        return MobDefinition(entity, equipment)
    }
}
