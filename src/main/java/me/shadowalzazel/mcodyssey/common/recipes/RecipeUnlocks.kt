package me.shadowalzazel.mcodyssey.common.recipes

import me.shadowalzazel.mcodyssey.common.items.ToolMaterial
import me.shadowalzazel.mcodyssey.common.items.ToolType
import me.shadowalzazel.mcodyssey.util.DataTagManager
import org.bukkit.Bukkit
import org.bukkit.Keyed
import org.bukkit.Material
import org.bukkit.NamespacedKey
import org.bukkit.entity.Player
import org.bukkit.inventory.BrewingRecipe
import org.bukkit.inventory.ComplexRecipe
import org.bukkit.inventory.ItemStack
import org.bukkit.inventory.Recipe
import java.util.EnumMap
import java.util.UUID

enum class UnlockTrigger {
    DISCOVER,
    CRAFT,
    PICKUP,
    SMELT,
    JOIN,
    MANUAL;

    companion object {
        val ITEM_TRIGGERS: Set<UnlockTrigger> =
            setOf(DISCOVER, CRAFT, PICKUP, SMELT, MANUAL)
    }
}

class UnlockContext(
    val player: Player,
    val trigger: UnlockTrigger,
    val id: String,
    val namespace: String = "minecraft",
    val item: ItemStack? = null,
    val recipeKey: NamespacedKey? = null,
) {
    val material: Material? = item?.type

    val toolMaterial: ToolMaterial? by lazy {
        ToolMaterial.entries.longestMatchIn(id) { it.nameId }
    }

    val toolType: ToolType? by lazy {
        ToolType.getVanillaTypes().longestMatchIn(id) { it.toolName }
    }

    val fullId: String get() = "$namespace:$id"

    override fun toString(): String = "[$trigger] $fullId"
}

private inline fun <T> Iterable<T>.longestMatchIn(haystack: String, selector: (T) -> String): T? =
    filter { selector(it).isNotEmpty() && haystack.contains(selector(it), ignoreCase = true) }
        .maxByOrNull { selector(it).length }

class UnlockRule internal constructor(
    val id: String,
    val triggers: Set<UnlockTrigger>,
    private val conditions: List<(UnlockContext) -> Boolean>,
    private val grants: List<(UnlockContext) -> Collection<String>>,
) {
    fun matches(ctx: UnlockContext): Boolean = conditions.all { it(ctx) }

    fun resolve(ctx: UnlockContext): List<NamespacedKey> =
        grants.flatMap { it(ctx) }.distinct().map { it.toRecipeKey() }
}

internal fun String.toRecipeKey(): NamespacedKey {
    val clean = trim().lowercase()
    return if (':' in clean) {
        NamespacedKey.fromString(clean) ?: error("Malformed recipe key: $this")
    } else {
        NamespacedKey(RecipeUnlocks.defaultNamespace, clean)
    }
}

class UnlockRuleBuilder internal constructor(private val id: String) {

    private val triggers = mutableSetOf<UnlockTrigger>()
    private val conditions = mutableListOf<(UnlockContext) -> Boolean>()
    private val grants = mutableListOf<(UnlockContext) -> Collection<String>>()

    fun on(vararg trigger: UnlockTrigger) = apply { triggers += trigger }
    fun onAnyTrigger() = apply { triggers += UnlockTrigger.entries }
    fun onItemTriggers() = apply { triggers += UnlockTrigger.ITEM_TRIGGERS }

    fun whenIdIs(vararg ids: String) = require { ctx -> ids.any { ctx.id.equals(it, true) } }
    fun whenIdContains(vararg parts: String) = require { ctx -> parts.any { ctx.id.contains(it, true) } }
    fun whenIdMatches(regex: Regex) = require { regex.matches(it.id) }
    fun whenNamespace(vararg ns: String) = require { ctx -> ns.any { ctx.namespace.equals(it, true) } }
    fun whenMaterial(vararg mats: Material) = require { it.material in mats }
    fun whenToolMaterial(vararg mats: ToolMaterial) = require { it.toolMaterial in mats }
    fun whenToolType(vararg types: ToolType) = require { it.toolType in types }
    fun requireToolMaterial() = require { it.toolMaterial != null }
    fun requireVanillaTool() = require { it.toolType != null }
    fun whenPermission(node: String) = require { it.player.hasPermission(node) }

    fun require(predicate: (UnlockContext) -> Boolean) = apply { conditions += predicate }

    fun grant(vararg recipes: String) = grant(recipes.toList())
    fun grant(recipes: Collection<String>) = apply { val frozen = recipes.toList(); grants += { frozen } }

    fun grantGroup(vararg names: String) = apply {
        val frozen = names.toList()
        grants += { frozen.flatMap(RecipeUnlocks::resolveGroup) }
    }

    fun grantEach(block: (UnlockContext) -> Collection<String>) = apply { grants += block }

    internal fun build(): UnlockRule = UnlockRule(
        id = id,
        triggers = triggers.ifEmpty { UnlockTrigger.entries.toSet() },
        conditions = conditions.toList(),
        grants = grants.toList(),
    )
}

object RecipeUnlocks {

    var defaultNamespace: String = "odyssey"
    var validateRecipes: Boolean = true
    var debug: Boolean = false
    var maxCascadeDepth: Int = 8

    private val rulesByTrigger: EnumMap<UnlockTrigger, MutableList<UnlockRule>> =
        EnumMap(UnlockTrigger::class.java)

    private class TableEntry(val triggers: Set<UnlockTrigger>, val recipes: List<String>)
    private val tableIndex = HashMap<String, MutableList<TableEntry>>()

    private val groups = mutableMapOf<String, MutableSet<String>>()
    private val running = HashSet<UUID>()

    private val triggerCounts: EnumMap<UnlockTrigger, Int> = EnumMap(UnlockTrigger::class.java)

    val ruleCount: Int get() = rulesByTrigger.values.sumOf { it.size }
    val tableCount: Int get() = tableIndex.values.sumOf { it.size }

    fun hasRulesFor(trigger: UnlockTrigger): Boolean = (triggerCounts[trigger] ?: 0) > 0

    fun rule(id: String, block: UnlockRuleBuilder.() -> Unit) {
        val rule = UnlockRuleBuilder(id).apply(block).build()
        for (trigger in rule.triggers) {
            rulesByTrigger.getOrPut(trigger) { mutableListOf() } += rule
            bump(trigger)
        }
    }

    fun group(name: String, vararg recipes: String) {
        groups.getOrPut(name) { mutableSetOf() } += recipes
    }

    fun group(name: String, recipes: Collection<String>) {
        groups.getOrPut(name) { mutableSetOf() } += recipes
    }

    internal fun resolveGroup(name: String): Set<String> = groups[name] ?: emptySet()

    fun table(
        vararg entries: Pair<String, List<String>>,
        triggers: Set<UnlockTrigger> = UnlockTrigger.ITEM_TRIGGERS,
    ) {
        for ((source, unlocks) in entries) {
            val key = source.normaliseId()
            tableIndex.getOrPut(key) { mutableListOf() } += TableEntry(triggers, unlocks)
            triggers.forEach(::bump)
        }
    }

    private fun bump(trigger: UnlockTrigger) {
        triggerCounts[trigger] = (triggerCounts[trigger] ?: 0) + 1
    }

    fun clear() {
        rulesByTrigger.clear()
        tableIndex.clear()
        groups.clear()
        triggerCounts.clear()
    }

    fun onRecipe(player: Player, key: NamespacedKey, trigger: UnlockTrigger = UnlockTrigger.DISCOVER): Int {
        if (!hasRulesFor(trigger)) return 0
        return dispatch(UnlockContext(player, trigger, key.key.lowercase(), key.namespace, recipeKey = key))
    }

    fun onItem(player: Player, item: ItemStack, trigger: UnlockTrigger, recipe: Recipe? = null): Int {
        if (!hasRulesFor(trigger)) return 0
        val id = item.unlockId()

        val key = (recipe as? Keyed)?.key
        return dispatch(
            UnlockContext(
                player = player,
                trigger = trigger,
                id = id,
                namespace = key?.namespace ?: item.type.key.namespace,
                item = item,
                recipeKey = key,
            )
        )
    }

    fun fire(player: Player, id: String, trigger: UnlockTrigger = UnlockTrigger.MANUAL): Int {
        if (!hasRulesFor(trigger)) return 0
        return dispatch(UnlockContext(player, trigger, id.normaliseId()))
    }

    internal fun registeredRecipeKeys(namespace: String): List<NamespacedKey> =
        Bukkit.recipeIterator().asSequence()
            .filterNot { it is ComplexRecipe || it is BrewingRecipe }
            .mapNotNull { (it as? Keyed)?.key }
            .filter { it.namespace == namespace }
            .toList()

    fun give(player: Player, vararg recipes: String): Int =
        give(player, recipes.map { it.toRecipeKey() })

    fun dispatch(context: UnlockContext): Int =
        give(context.player, keysFor(listOf(context)))

    internal fun give(player: Player, recipes: Collection<NamespacedKey>): Int {
        if (recipes.isEmpty() || !running.add(player.uniqueId)) return 0
        try {
            var granted = 0
            var wanted: Collection<NamespacedKey> = recipes.distinct()
            val seenKeys = HashSet<NamespacedKey>()

            // Always grant the requested keys. The depth limit bounds follow-up discovery rules.
            repeat(maxCascadeDepth.coerceAtLeast(1)) {
                val pending = wanted.filter { seenKeys.add(it) && canDiscover(player, it) }
                if (pending.isEmpty()) return granted

                // Paper resolves these keys against its live RecipeManager, including runtime recipes.
                player.discoverRecipes(pending)
                val discovered = pending.filter(player::hasDiscoveredRecipe)
                granted += discovered.size
                wanted = keysFor(discovered.map { key ->
                    UnlockContext(player, UnlockTrigger.DISCOVER, key.key, key.namespace, recipeKey = key)
                })
            }
            return granted
        } finally {
            running.remove(player.uniqueId)
        }
    }

    private fun keysFor(contexts: List<UnlockContext>): Set<NamespacedKey> = buildSet {
        for (context in contexts) {
            collectTable(context, this)
            collectRules(context, this)
        }
    }

    private fun collectTable(ctx: UnlockContext, into: MutableSet<NamespacedKey>) {
        val entries = tableIndex[ctx.id] ?: return
        for (entry in entries) {
            if (ctx.trigger !in entry.triggers) continue
            for (name in entry.recipes) into += name.toRecipeKey()
            if (debug) Bukkit.getLogger().info("[Unlocks] $ctx -> table -> ${entry.recipes}")
        }
    }

    private fun collectRules(ctx: UnlockContext, into: MutableSet<NamespacedKey>) {
        val bucket = rulesByTrigger[ctx.trigger] ?: return
        for (rule in bucket) {
            if (!rule.matches(ctx)) continue
            val keys = rule.resolve(ctx)
            if (keys.isEmpty()) continue
            if (debug) Bukkit.getLogger().info("[Unlocks] $ctx -> rule '${rule.id}' -> $keys")
            into += keys
        }
    }

    private fun canDiscover(player: Player, key: NamespacedKey): Boolean {
        if (player.hasDiscoveredRecipe(key)) return false
        if (validateRecipes && Bukkit.getRecipe(key) == null) {
            if (debug) Bukkit.getLogger().warning("[Unlocks] no recipe registered for '$key' — typo?")
            return false
        }
        return true
    }
}

internal fun String.normaliseId(): String =
    substringAfter(':').lowercase().replace(' ', '_')

private object RecipeItemTags : DataTagManager

fun ItemStack.unlockId(): String = with(RecipeItemTags) { getItemNameId().normaliseId() }