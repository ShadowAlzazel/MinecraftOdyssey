package me.shadowalzazel.mcodyssey.common.arcane

import org.bukkit.Bukkit
import org.bukkit.entity.LivingEntity
import org.bukkit.entity.Player
import org.bukkit.plugin.java.JavaPlugin
import java.util.UUID
import java.util.concurrent.ThreadLocalRandom

/**
 * Casts spells for mobs on a timing wheel (the idea behind Netty's HashedWheelTimer): each
 * caster sits in the tick slot it is next due on, so a tick costs O(casters due now), not
 * O(all casters). Main thread only, like the rest of the Bukkit API.
 */
object MobSpellCastManager {
    private const val WHEEL_SIZE = 200

    private val wheel = Array(WHEEL_SIZE) { mutableListOf<CasterEntry>() }
    private var currentSlot = 0
    private var taskId = -1

    private val activeEntityIds = HashSet<UUID>()

    enum class MobSpell {
        SCROLL, SPELL_SCROLL, ARCANE_WAND, ARCANE_SCEPTER
    }

    private data class CasterEntry(
        val entityId: UUID,
        val worldName: String,
        val spell: MobSpell,
        val minIntervalTicks: Int,
        val maxIntervalTicks: Int,
        val castRange: Double
    )

    fun init(plugin: JavaPlugin) {
        taskId = Bukkit.getScheduler().runTaskTimer(plugin, Runnable { tick() }, 1L, 1L).taskId
    }

    fun shutdown() {
        if (taskId != -1) Bukkit.getScheduler().cancelTask(taskId)
        wheel.forEach { it.clear() }
        activeEntityIds.clear()
        taskId = -1
    }

    fun registerCaster(
        entity: LivingEntity,
        spell: MobSpell,
        minIntervalTicks: Int = 60,
        maxIntervalTicks: Int = 140,
        castRange: Double = 16.0
    ) {
        require(maxIntervalTicks < WHEEL_SIZE) {
            "maxIntervalTicks ($maxIntervalTicks) must be less than WHEEL_SIZE ($WHEEL_SIZE), or increase WHEEL_SIZE"
        }
        if (!activeEntityIds.add(entity.uniqueId)) return

        val entry = CasterEntry(
            entityId = entity.uniqueId,
            worldName = entity.world.name,
            spell = spell,
            minIntervalTicks = minIntervalTicks,
            maxIntervalTicks = maxIntervalTicks,
            castRange = castRange
        )
        scheduleEntry(entry, ThreadLocalRandom.current().nextInt(minIntervalTicks, maxIntervalTicks + 1))
    }

    fun unregisterCaster(entity: LivingEntity) {
        activeEntityIds.remove(entity.uniqueId)
    }

    private fun scheduleEntry(entry: CasterEntry, delayTicks: Int) {
        val slot = (currentSlot + delayTicks.coerceAtLeast(1)) % WHEEL_SIZE
        wheel[slot].add(entry)
    }

    private fun tick() {
        val due = wheel[currentSlot]
        if (due.isNotEmpty()) {
            // Snapshot + clear up front: processEntry() may re-add entries into this
            // same slot on a future lap, and we don't want to mutate the list we're iterating.
            val toProcess = ArrayList(due)
            due.clear()
            for (entry in toProcess) processEntry(entry)
        }
        currentSlot = (currentSlot + 1) % WHEEL_SIZE
    }

    private fun processEntry(entry: CasterEntry) {
        if (entry.entityId !in activeEntityIds) return

        val world = Bukkit.getWorld(entry.worldName)
        val entity = Bukkit.getEntity(entry.entityId) as? LivingEntity

        if (world == null || entity == null || !entity.isValid || entity.isDead) {
            activeEntityIds.remove(entry.entityId)
            return
        }

        // Cheap guard: don't do real work (nearby-entity search, casting) for mobs
        // sitting in unloaded/non-ticking chunks. Just requeue and check again later.
        if (!entity.location.chunk.isLoaded) {
            scheduleEntry(entry, entry.minIntervalTicks)
            return
        }

        val hasTarget = entity.getNearbyEntities(entry.castRange, entry.castRange, entry.castRange)
            .any { it is Player }

        if (hasTarget) {
            castFor(entity, entry.spell)
        }

        val nextDelay = ThreadLocalRandom.current().nextInt(entry.minIntervalTicks, entry.maxIntervalTicks + 1)
        scheduleEntry(entry, nextDelay)
    }

    private fun castFor(caster: LivingEntity, spell: MobSpell) {
        when (spell) {
            MobSpell.SCROLL, MobSpell.SPELL_SCROLL -> {
                val item = caster.equipment?.itemInMainHand ?: return
                ArcaneSpellItems.castScroll(caster, item)
            }
            MobSpell.ARCANE_WAND -> ArcaneSpellItems.castBuiltInWand(caster)
            MobSpell.ARCANE_SCEPTER -> ArcaneSpellItems.castBuiltInScepter(caster)
        }
    }
}