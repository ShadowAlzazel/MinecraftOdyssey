package me.shadowalzazel.mcodyssey.common.world_events.daily_events

import me.shadowalzazel.mcodyssey.common.world_events.utility.EntityConditions
import net.kyori.adventure.text.Component
import org.bukkit.World
import org.bukkit.entity.Player
import org.bukkit.event.entity.CreatureSpawnEvent

open class DailyWorldEvent(
    internal val name: String,
    internal val rate: Int,
    internal val weight: Int,
    internal val activationTime: ActivationTime,
    internal val playerConditions: List<EntityConditions>,
) {

    var pityRate = 0

    fun rollTriggered(world: World, bonus: Int = 0): Boolean {
        val rolled = rate + bonus > (0..100).random()
        return rolled
    }

    fun triggerHandler(world: World, isTriggered: Boolean) {
        if (isTriggered) {
            successfulTrigger(world)
        } else {
            failedTrigger(world)
        }
    }

    fun activate(world: World) {
        activationHandler(world)
    }

    private fun successfulTrigger(world: World) {
        successfulTriggerHandler(world)
    }

    private fun failedTrigger(world: World) {
        failedToTriggerHandler(world)
    }

    internal fun checkPlayerConditions(player: Player): Boolean {
        val passed = playerConditions.all { it.checkEntityConditions(player) }
        return passed
    }

    internal fun World.messagePlayers(message: Component) {
        for (player in this.players) {
            player.sendMessage(message)
        }
    }

    open fun successfulTriggerHandler(world: World) {

    }

    open fun failedToTriggerHandler(world: World) {

    }

    open fun activationHandler(world: World) {
        println("Activated the event ${this.name}")
    }

    open fun persistentActionHandler(world: World) {
        val players = world.players
        for (p in players) {
        }

    }

    open fun persistentSpawningHandler(event: CreatureSpawnEvent) {

    }



}