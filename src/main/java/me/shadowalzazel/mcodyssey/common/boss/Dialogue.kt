package me.shadowalzazel.mcodyssey.common.boss

import net.kyori.adventure.text.Component
import net.kyori.adventure.text.format.TextColor
import org.bukkit.entity.Player

/**
 * A boss's lines in one object. Each key holds variants (one picked at random), `<player>` /
 * `<host>` tokens are filled from a map, and a missing key is silent.
 *
 *     val dialogue = Dialogue.of(prefix, WHITE) {
 *         line(AmbassadorLine.GREETING, "Hello, <player>.", "Ah... <player>.")
 *     }
 */
class Dialogue(
    private val prefix: Component,
    private val bodyColor: TextColor,
    private val entries: Map<String, List<String>>,
) {
    private fun render(line: DialogueKey, vars: Map<String, String>): Component? {
        val variants = entries[line.id]?.takeIf { it.isNotEmpty() } ?: return null
        var text = variants.random()
        vars.forEach { (token, value) -> text = text.replace("<$token>", value) }
        return prefix.append(Component.text(text, bodyColor))
    }

    fun send(player: Player, line: DialogueKey, vars: Map<String, String> = emptyMap()) {
        render(line, vars)?.let { player.sendMessage(it) }
    }

    fun send(audience: Collection<Player>, line: DialogueKey, vars: Map<String, String> = emptyMap()) {
        val component = render(line, vars) ?: return
        audience.forEach { it.sendMessage(component) }
    }

    class Builder(private val prefix: Component, private val color: TextColor) {
        private val entries = mutableMapOf<String, MutableList<String>>()

        fun line(key: DialogueKey, vararg variants: String) = apply {
            entries.getOrPut(key.id) { mutableListOf() }.addAll(variants)
        }

        fun build() = Dialogue(prefix, color, entries)
    }

    companion object {
        inline fun of(prefix: Component, color: TextColor, block: Builder.() -> Unit): Dialogue =
            Builder(prefix, color).apply(block).build()
    }
}