package me.shadowalzazel.mcodyssey.common.enchantments.registry

import io.papermc.paper.datacomponent.DataComponentType
import io.papermc.paper.datacomponent.DataComponentTypes
import io.papermc.paper.datacomponent.item.ItemEnchantments
import io.papermc.paper.registry.RegistryAccess
import io.papermc.paper.registry.RegistryKey
import me.shadowalzazel.mcodyssey.Odyssey
import me.shadowalzazel.mcodyssey.util.DataTagManager
import me.shadowalzazel.mcodyssey.util.constants.ItemDataTags
import org.bukkit.Material
import org.bukkit.NamespacedKey
import org.bukkit.enchantments.Enchantment
import org.bukkit.inventory.ItemStack

@Suppress("UnstableApiUsage")
interface EnchantmentManager: DataTagManager {
    fun ItemStack.enchantComponent(): DataComponentType.Valued<ItemEnchantments> =
        if (type == Material.ENCHANTED_BOOK || type == Material.BOOK) DataComponentTypes.STORED_ENCHANTMENTS
        else DataComponentTypes.ENCHANTMENTS

    fun ItemStack.readEnchants(): Map<Enchantment, Int> {
        val out = HashMap<Enchantment, Int>()
        getData(DataComponentTypes.ENCHANTMENTS)?.enchantments()?.forEach { (e, l) -> out[e] = l }
        getData(DataComponentTypes.STORED_ENCHANTMENTS)?.enchantments()?.forEach { (e, l) ->
            out.merge(e, l, ::maxOf)
        }
        return out
    }

    fun Enchantment.getNameId(): String {
        return this.key.key
    }

    fun ItemStack.hasEnchantment(enchantment: Enchantment): Boolean {
        return this.enchantments.keys.contains(enchantment)
    }

    fun ItemStack.hasEnchantment(name: String): Boolean {
        return this.enchantments.keys.contains(getNamedEnchantment(name))
    }

    fun getNamedEnchantment(name: String): Enchantment? {
        var enchantment = getOdysseyEnchantmentFromString(name)
        if (enchantment != null) return enchantment
        enchantment = getMinecraftEnchantmentFromString(name)
        return enchantment
    }

    fun getOdysseyEnchantmentFromString(name: String): Enchantment? {
        val registry = RegistryAccess.registryAccess().getRegistry(RegistryKey.ENCHANTMENT)
        return registry.get(NamespacedKey(Odyssey.instance, name))
    }

    fun getMinecraftEnchantmentFromString(name: String): Enchantment? {
        val registry = RegistryAccess.registryAccess().getRegistry(RegistryKey.ENCHANTMENT)
        return registry.get(NamespacedKey.minecraft(name))
    }

    fun ItemStack.addShinyEnchant(enchantment: Enchantment, newLevel: Int) {
        this.setStringTag(ItemDataTags.SHINY_ENCHANT, enchantment.getNameId())
        this.removeEnchantment(enchantment)
        this.addUnsafeEnchantment(enchantment, newLevel)
    }

}
