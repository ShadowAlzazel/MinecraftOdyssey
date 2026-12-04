package me.shadowalzazel.mcodyssey.common.mobs

import me.shadowalzazel.mcodyssey.util.AttributeManager
import org.bukkit.entity.*

interface MobFactory : MobEliteMaker, AttributeManager {

    companion object {
        val factory: MobFactory = object : MobFactory  {
        }
    }

    fun applyArchetype(mob: LivingEntity, archetype: MobArchetype) {
        val matched = archetype.matches(mob)
        if (!matched) return
        archetype.applyTo(mob, this@MobFactory)
        archetype.stats.applyTo(mob)
    }
}

data class MobArchetype(
    val id: String,
    val predicate: (LivingEntity) -> Boolean,
    val stats: StatProfile = StatProfile.EMPTY,
    val decorate: MobFactory.(LivingEntity) -> Unit = {},
) {
    fun matches(mob: LivingEntity) = predicate(mob)

    fun applyTo(mob: LivingEntity, factory: MobFactory) {
        factory.decorate(mob)
        stats.applyTo(mob)
    }

    fun onlyIf(extra: (LivingEntity) -> Boolean) =
        copy(predicate = { predicate(it) && extra(it) })
}

fun hasTag(tag: String): (LivingEntity) -> Boolean = { it.scoreboardTags.contains(tag) }
inline fun <reified T> isA(): (LivingEntity) -> Boolean = { it is T }
val UNTAGGED: (LivingEntity) -> Boolean = { it.scoreboardTags.isEmpty() }