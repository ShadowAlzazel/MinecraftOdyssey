package me.shadowalzazel.mcodyssey.server.commands.admin

import me.shadowalzazel.mcodyssey.common.recipes.RecipeUnlocks
import org.bukkit.NamespacedKey
import org.bukkit.command.Command
import org.bukkit.command.CommandSender
import org.bukkit.command.TabExecutor
import org.bukkit.entity.Player

internal class OdysseyRecipe : TabExecutor {
    override fun onCommand(sender: CommandSender, command: Command, label: String, args: Array<out String>): Boolean {
        if (!sender.hasPermission(PERMISSION)) return true
        if (sender !is Player) {
            sender.sendMessage("Run this command in game to unlock recipes for yourself.")
            return true
        }
        val requested = args.singleOrNull() ?: return false
        val available = recipeKeys()
        if (available.isEmpty()) {
            sender.sendMessage("No Odyssey recipes are registered. Check the Odyssey startup log.")
            return true
        }

        val keys = if (requested == "*") {
            available
        } else {
            val key = NamespacedKey.fromString(if (':' in requested) requested else "odyssey:$requested")
            if (key == null || key !in available) {
                sender.sendMessage("Unknown Odyssey recipe: $requested")
                return true
            }
            listOf(key)
        }
        val unlocked = RecipeUnlocks.give(sender, keys)
        sender.sendMessage("Unlocked $unlocked Odyssey recipes.")
        return true
    }

    override fun onTabComplete(sender: CommandSender, command: Command, alias: String, args: Array<out String>): List<String> {
        if (sender !is Player || !sender.hasPermission(PERMISSION) || args.size != 1) return emptyList()
        val prefix = args[0]
        return (listOf("*") + recipeKeys().map { if (':' in prefix) it.toString() else it.key })
            .filter { it.startsWith(prefix, ignoreCase = true) }
            .sorted()
    }

    private fun recipeKeys(): List<NamespacedKey> = RecipeUnlocks.registeredRecipeKeys("odyssey")

    private companion object {
        const val PERMISSION = "odyssey.admin.recipe"
    }
}
