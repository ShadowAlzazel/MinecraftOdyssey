package me.shadowalzazel.mcodyssey.common.effects

import org.bukkit.Bukkit
import org.bukkit.NamespacedKey
import org.bukkit.attribute.Attribute
import org.bukkit.attribute.AttributeInstance
import org.bukkit.attribute.AttributeModifier
import org.bukkit.entity.LivingEntity
import org.bukkit.inventory.EquipmentSlotGroup
import org.bukkit.plugin.Plugin
import org.bukkit.scheduler.BukkitTask
import java.util.UUID

object StatusEffectManager {
    private const val TICK_RATE = 1

    private class Active(val effect: StatusEffect, var amplifier: Double, var remainingTicks: Int) {
        var ticksUntilTrigger: Int = effect.tickInterval
    }

    private val active = HashMap<UUID, MutableMap<String, Active>>()
    private var task: BukkitTask? = null

    fun init(plugin: Plugin) {
        if (task != null) return
        plugin.server.onlinePlayers.forEach { sweep(it) }
        task = plugin.server.scheduler.runTaskTimer(
            plugin, Runnable { tick() },
            TICK_RATE.toLong(), TICK_RATE.toLong()
        )
    }

    fun shutdown() {
        for ((uuid, effects) in active) {
            val entity = Bukkit.getEntity(uuid) as? LivingEntity ?: continue
            effects.values.forEach { clearModifiers(entity, it.effect) }
        }
        active.clear()
        task?.cancel()
        task = null
    }

    fun LivingEntity.applyOdysseyEffect(
        effect: StatusEffect,
        durationInTicks: Int,
        amplifier: Double = 1.0,
    ) {
        apply(this, effect, durationInTicks, amplifier)
    }

    fun apply(entity: LivingEntity, effect: StatusEffect, durationTicks: Int, amplifier: Double = 1.0) {
        val byId = active.getOrPut(entity.uniqueId) { HashMap() }
        val existing = byId[effect.id]
        val resolved = if (existing != null) {
            existing.amplifier = maxOf(existing.amplifier, amplifier)
            existing.remainingTicks = maxOf(existing.remainingTicks, durationTicks)
            existing.amplifier * 1.0
        } else {
            byId[effect.id] = Active(effect, amplifier, durationTicks)
            amplifier
        }
        applyModifiers(entity, effect, resolved)
    }

    fun remove(entity: LivingEntity, effect: StatusEffect) {
        val byId = active[entity.uniqueId] ?: return
        if (byId.remove(effect.id) != null) clearModifiers(entity, effect)
        if (byId.isEmpty()) active.remove(entity.uniqueId)
    }

    fun removeAll(entity: LivingEntity) {
        active.remove(entity.uniqueId)?.values?.forEach { clearModifiers(entity, it.effect) }
    }

    fun has(entity: LivingEntity, effect: StatusEffect): Boolean =
        active[entity.uniqueId]?.containsKey(effect.id) == true

    fun sweep(entity: LivingEntity) {
        val liveIds = active[entity.uniqueId]?.keys ?: emptySet<String>()
        val attrs = StatusEffect.all.flatMap { it.changes.map(AttributeChange::attribute) }.toSet() +
            setOf(Attribute.MOVEMENT_SPEED, Attribute.FLYING_SPEED) // Includes retired Freezing modifiers.
        for (attribute in attrs) {
            val inst = entity.getAttribute(attribute) ?: continue
            inst.modifiers
                .filter { it.key.namespace() == "odyssey" && it.key.value().startsWith("status.") }
                .filter { it.key.value().split('.').getOrElse(1) { "" } !in liveIds }
                .forEach { inst.removeModifier(it) }
        }
    }

    private fun tick() {
        if (active.isEmpty()) return

        // Collect expirations separately so we don't mutate the maps mid-iteration.
        val expired = ArrayList<Pair<UUID, String>>()

        for ((uuid, byId) in active) {
            val entity = Bukkit.getEntity(uuid) as? LivingEntity
            if (entity == null || entity.isDead || !entity.isValid) {
                byId.keys.forEach { expired += uuid to it }
                continue
            }

            for (a in byId.values) {
                // Early-out check. Runs every loop pass (every TICK_RATE), independent of
                // tickInterval â€” so cancellation lands within ~0.2s, not on the next 20-tick beat.
                if (a.effect.cancelIf(entity)) {
                    clearModifiers(entity, a.effect)
                    expired += uuid to a.effect.id
                    continue
                }

                if (a.effect.tickInterval > 0) {
                    a.ticksUntilTrigger -= TICK_RATE
                    if (a.ticksUntilTrigger <= 0) {
                        a.effect.onTick(entity, a.amplifier)
                        a.ticksUntilTrigger += a.effect.tickInterval
                    }
                }

                a.remainingTicks -= TICK_RATE
                if (a.remainingTicks <= 0) {
                    clearModifiers(entity, a.effect)
                    expired += uuid to a.effect.id
                }
            }
        }

        for ((uuid, id) in expired) {
            active[uuid]?.remove(id)
            if (active[uuid]?.isEmpty() == true) active.remove(uuid)
        }
    }

    private fun applyModifiers(entity: LivingEntity, effect: StatusEffect, amplifier: Double) {
        for (change in effect.changes) {
            val inst = entity.getAttribute(change.attribute) ?: continue
            val key = effect.keyFor(change.attribute)
            inst.byKey(key)?.let { inst.removeModifier(it) }  // remove-then-add => idempotent, never stacks
            inst.addModifier(AttributeModifier(key, change.amount(amplifier), change.operation, EquipmentSlotGroup.ANY))
        }
    }

    private fun clearModifiers(entity: LivingEntity, effect: StatusEffect) {
        for (change in effect.changes) {
            val inst = entity.getAttribute(change.attribute) ?: continue
            inst.byKey(effect.keyFor(change.attribute))?.let { inst.removeModifier(it) }
        }
        effect.onRemove(entity)
    }

    private fun AttributeInstance.byKey(key: NamespacedKey) = modifiers.firstOrNull { it.key == key }
}
