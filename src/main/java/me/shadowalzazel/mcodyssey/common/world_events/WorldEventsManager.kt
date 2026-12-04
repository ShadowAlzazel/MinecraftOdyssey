package me.shadowalzazel.mcodyssey.common.world_events

import me.shadowalzazel.mcodyssey.Odyssey
import me.shadowalzazel.mcodyssey.common.world_events.daily_events.DailyWorldEvent
import me.shadowalzazel.mcodyssey.common.world_events.daily_events.DayEvents
import me.shadowalzazel.mcodyssey.common.world_events.daily_events.NightEvents
import org.bukkit.World

class WorldEventsManager(val odyssey: Odyssey) {

    var isDailyEventActive: Boolean = false
    var isDailyEventTriggered: Boolean = false
    var currentDailyEvent: DailyWorldEvent? = null
    var hasRolledForDailyEvent: Boolean = false

    val dayEvents = DayEvents.eventList
    val nightEvents = NightEvents.eventList
    val dailyEvents = (DayEvents.eventList + NightEvents.eventList).toSet()


    fun runOnNewDay(world: World) {
        resetDailyEvent()
        val randomEvent = dailyEvents.random()
        currentDailyEvent = randomEvent
        return
    }

    fun rollForTrigger(world: World) {
        if (currentDailyEvent == null) return
        if (hasRolledForDailyEvent) return
        if (isDailyEventActive) return
        val rolled = currentDailyEvent!!.rollTriggered(world, 100)
        currentDailyEvent!!.triggerHandler(world, rolled)
        if (rolled) {
            isDailyEventTriggered = true
        }
        hasRolledForDailyEvent = true
        return
    }

    fun checkTimeThenActivate(world: World) {
        val dayTime = world.time.toInt()
        val startTime = currentDailyEvent!!.activationTime.startTime
        val endTime = currentDailyEvent!!.activationTime.endTime
        val timeRange = (startTime..endTime)
        if (dayTime in timeRange) {
            activateDailyEvent(world)
        }
        return
    }

    fun forceActivate(world: World, dailyWorldEvent: DailyWorldEvent) {
        currentDailyEvent = dailyWorldEvent
        isDailyEventTriggered = true
        isDailyEventActive = true
        hasRolledForDailyEvent = true
        currentDailyEvent!!.triggerHandler(world, true)
        currentDailyEvent!!.activate(world)
        return
    }

    private fun activateDailyEvent(world: World) {
        if (currentDailyEvent == null) return
        if (!isDailyEventTriggered) return
        isDailyEventActive = true
        currentDailyEvent!!.activate(world)
        return
    }

    private fun resetDailyEvent() {
        hasRolledForDailyEvent = false
        isDailyEventTriggered = false
        isDailyEventActive = false
        currentDailyEvent = null
        return
    }


}