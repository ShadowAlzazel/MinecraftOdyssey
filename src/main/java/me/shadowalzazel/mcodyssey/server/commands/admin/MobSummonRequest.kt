package me.shadowalzazel.mcodyssey.server.commands.admin

import me.shadowalzazel.mcodyssey.common.mobs.EquipmentPresets
import me.shadowalzazel.mcodyssey.common.mobs.OdysseyMobs
import me.shadowalzazel.mcodyssey.common.mobs.SpawnRegistry
import me.shadowalzazel.mcodyssey.common.mobs.StructureSpawnProfile
import me.shadowalzazel.mcodyssey.util.EquipmentRandomBuilder
import org.bukkit.Material
import org.bukkit.entity.EntityType
import org.bukkit.entity.Mob

internal sealed interface SummonSource {
    data class Named(val id: String) : SummonSource
    data class Vanilla(val type: EntityType) : SummonSource
}

internal enum class SummonGear(val id: String, val preset: (() -> EquipmentRandomBuilder)? = null) {
    NONE("none"),
    SUNKEN("sunken", EquipmentPresets::sunkenGuard),
    SHADOW("shadow", EquipmentPresets::shadowBasic),
    VANGUARD("vanguard", EquipmentPresets::vanguard),
    TERMINAL("terminal", EquipmentPresets::terminalGrid),
    HYPERCUBIC("hypercubic", EquipmentPresets::hypercubicGuard),
    GILDED("gilded", EquipmentPresets::gildedMarauder),
}

internal data class MobSummonRequest(
    val source: SummonSource,
    val count: Int,
    val name: String?,
    val health: Double?,
    val damage: Double?,
    val scale: Double?,
    val ai: Boolean?,
    val profile: StructureSpawnProfile?,
    val giant: Boolean,
    val gear: SummonGear?,
    val weapon: Material?,
) {
    companion object {
        private val vanillaMobs by lazy {
            EntityType.entries.filter { type ->
                type.isSpawnable && type.entityClass?.let(Mob::class.java::isAssignableFrom) == true
            }.associateBy { it.key.key }
        }
        private val optionNames = listOf("count", "name", "hp", "damage", "scale", "ai", "profile", "giant", "gear", "weapon")

        fun parse(args: Array<out String>): MobSummonRequest {
            val target = requireNotNull(args.firstOrNull()) { "Choose an Odyssey or vanilla mob ID." }.lowercase()
            val namedId = target.removePrefix("odyssey:")
            val source = when {
                namedId in OdysseyMobs.ids -> SummonSource.Named(namedId)
                else -> SummonSource.Vanilla(requireNotNull(vanillaMobs[target.removePrefix("minecraft:")]) {
                    "Unknown or unsupported mob: " + target
                })
            }

            val options = mutableMapOf<String, String>()
            for (argument in args.drop(1)) {
                val parts = argument.split('=', limit = 2)
                require(parts.size == 2 && parts[1].isNotEmpty()) { "Use key=value for options: " + argument }
                val key = parts[0].lowercase()
                require(key in optionNames) { "Unknown option: " + key }
                require(options.putIfAbsent(key, parts[1]) == null) { "Option was used twice: " + key }
            }

            val profile = options["profile"]?.let { value ->
                require(source is SummonSource.Vanilla) { "Profiles require a vanilla mob ID." }
                requireNotNull(SpawnRegistry.spawner(value.lowercase())) { "Unknown structure profile: " + value }
            }
            val giant = options.flag("giant") ?: false
            require(!giant || source is SummonSource.Vanilla) { "giant=true requires a vanilla mob ID." }

            return MobSummonRequest(
                source = source,
                count = options["count"]?.let {
                    requireNotNull(it.toIntOrNull()?.takeIf { amount -> amount in 1..16 }) { "count must be 1 to 16." }
                } ?: 1,
                name = options["name"]?.replace('_', ' ')?.also {
                    require(it.isNotBlank() && it.length <= 64) { "name must be 1 to 64 characters. Use underscores for spaces." }
                },
                health = options.number("hp", 1.0..1024.0),
                damage = options.number("damage", 0.0..2048.0),
                scale = options.number("scale", 0.0625..4.0),
                ai = options.flag("ai"),
                profile = profile,
                giant = giant,
                gear = options["gear"]?.let { value ->
                    requireNotNull(SummonGear.entries.firstOrNull { it.id.equals(value, ignoreCase = true) }) {
                        "Unknown gear preset: " + value
                    }
                },
                weapon = options["weapon"]?.let { value ->
                    if (value.equals("none", ignoreCase = true)) Material.AIR
                    else requireNotNull(Material.matchMaterial(value)?.takeIf { it.isItem && !it.isAir }) {
                        "Unknown vanilla item: " + value
                    }
                },
            )
        }

        fun suggest(args: Array<out String>): List<String> {
            val current = args.lastOrNull()?.lowercase().orEmpty()
            if (args.size <= 1) {
                val ids = when {
                    current.startsWith("odyssey:") -> OdysseyMobs.ids.map { "odyssey:" + it }
                    current.startsWith("minecraft:") -> vanillaMobs.keys.map { "minecraft:" + it }
                    else -> OdysseyMobs.ids + vanillaMobs.keys
                }
                return ids.filter { it.startsWith(current) }.sorted()
            }

            val used = args.drop(1).dropLast(1).map { it.substringBefore('=').lowercase() }.toSet()
            val parts = current.split('=', limit = 2)
            val key = parts.first()
            val named = args[0].lowercase().removePrefix("odyssey:") in OdysseyMobs.ids
            val available = optionNames.filterNot { it in used || (named && (it == "profile" || it == "giant")) }
            if (parts.size == 1) return available.filter { it.startsWith(key) }.map { it + "=" }
            if (key !in available) return emptyList()

            val values = when (key) {
                "ai", "giant" -> listOf("true", "false")
                "profile" -> SpawnRegistry.spawnerIds
                "gear" -> SummonGear.entries.map { it.id }
                "weapon" -> listOf("none") + Material.entries.asSequence()
                    .filter { !it.name.startsWith("LEGACY_") && it.isItem && !it.isAir }
                    .map { it.key.key }.filter { it.startsWith(parts[1]) }.take(50).toList()
                "count" -> listOf("1", "2", "4", "8", "16")
                else -> emptyList()
            }
            return values.filter { it.startsWith(parts[1]) }.map { key + "=" + it }
        }

        private fun Map<String, String>.flag(key: String): Boolean? = this[key]?.let { value ->
            requireNotNull(value.lowercase().toBooleanStrictOrNull()) { key + " must be true or false." }
        }

        private fun Map<String, String>.number(key: String, range: ClosedFloatingPointRange<Double>): Double? =
            this[key]?.let { value ->
                requireNotNull(value.toDoubleOrNull()?.takeIf { it.isFinite() && it in range }) {
                    key + " must be " + range.start + " to " + range.endInclusive + "."
                }
            }
    }
}
