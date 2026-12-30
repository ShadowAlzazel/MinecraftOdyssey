package me.shadowalzazel.mcodyssey.common.mobs

import org.bukkit.entity.EntityType
import org.bukkit.entity.LivingEntity

internal data class MobArchetype(
    val id: String,
    val predicate: (EntityType, Set<String>) -> Boolean,
    val definition: MobDefinition,
) {
    fun matches(type: EntityType, tags: Set<String>) = predicate(type, tags)

    fun onlyIf(extra: (EntityType, Set<String>) -> Boolean) =
        copy(predicate = { type, tags -> predicate(type, tags) && extra(type, tags) })
}

internal fun hasTag(tag: String): (EntityType, Set<String>) -> Boolean = { _, tags -> tag in tags }
internal inline fun <reified T : LivingEntity> isA(): (EntityType, Set<String>) -> Boolean =
    { type, _ -> type.entityClass?.let(T::class.java::isAssignableFrom) == true }
