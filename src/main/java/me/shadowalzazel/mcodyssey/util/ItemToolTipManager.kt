package me.shadowalzazel.mcodyssey.util

import io.papermc.paper.datacomponent.DataComponentTypes
import me.shadowalzazel.mcodyssey.common.enchantments.EnchantabilityHandler
import me.shadowalzazel.mcodyssey.util.constants.AttributeTags
import me.shadowalzazel.mcodyssey.util.constants.CustomColors
import me.shadowalzazel.mcodyssey.util.constants.ItemDataTags
import me.shadowalzazel.mcodyssey.util.constants.WeaponMaps
import net.kyori.adventure.text.Component
import net.kyori.adventure.text.TextComponent
import net.kyori.adventure.text.format.TextDecoration
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer
import org.bukkit.attribute.Attribute
import org.bukkit.attribute.AttributeModifier
import org.bukkit.enchantments.Enchantment
import org.bukkit.inventory.ItemFlag
import org.bukkit.inventory.ItemStack
import kotlin.math.round

private const val MINING_TOOL_LINE = "- Also a tool that can mine blocks"

@Suppress("UnstableApiUsage")
interface ItemToolTipManager : DataTagManager, EnchantabilityHandler, ToolComponentHelper {
    fun ItemStack.updateToolTip(toggleDescriptions: Boolean = true, forceUpdate: Boolean = false): Boolean {
        val hasAttributes = this.getData(DataComponentTypes.ATTRIBUTE_MODIFIERS) != null
        val weaponType = getWeaponType()
        val isCustomWeapon = weaponType != null
        val enchantments = this.getData(DataComponentTypes.ENCHANTMENTS)?.enchantments()
        val storedEnchantments = this.getData(DataComponentTypes.STORED_ENCHANTMENTS)?.enchantments()
        val hasEnchants = enchantments != null && enchantments.isNotEmpty()
        val hasStoredEnchants = storedEnchantments != null && storedEnchantments.isNotEmpty()

        if (!forceUpdate) {
            if (!(isCustomWeapon || hasEnchants || hasStoredEnchants)) return false
        }

        val oldLore = this.lore()
        val newToolTip = mutableListOf<Component>()

        var usedEnchantabilityPoints = 0
        val enchantabilityMax = getMaxEnchantabilityPoints()
        var showDescriptions: Boolean = false
        var toolTipIndex = 0
        var startingIndex = 0

        fun addEnchantToolTip(
            enchantment: MutableMap.MutableEntry<Enchantment, Int>
        ) {
            val level = enchantment.value
            val enchant = enchantment.key
            val pointCost = enchant.enchantabilityCost(level)
            val enchantComponent = createEnchantComponent(
                enchant,
                level,
                pointCost
            )
            newToolTip.add(enchantComponent)
            toolTipIndex++
            if (showDescriptions) {
                val enchantDescription = enchant.getDescription(level)
                for (x in enchantDescription) {
                    newToolTip.add(toolTipIndex, x)
                    toolTipIndex++
                }
            }
        }

        usedEnchantabilityPoints = this.getUsedEnchantabilityPoints()

        showDescriptions = this.getBoolTag(ItemDataTags.SHOW_TOOL_TIP_DESCRIPTIONS) ?: false
        if (toggleDescriptions) {
            showDescriptions = !showDescriptions
            this.setBoolTag(ItemDataTags.SHOW_TOOL_TIP_DESCRIPTIONS, showDescriptions)
        }

        if (oldLore != null) {
            if (oldLore.contains(toolTipSeperator)) {
                startingIndex = oldLore.indexOf(toolTipSeperator) - 1
            }
        }
        startingIndex = maxOf(startingIndex, 0)

        newToolTip.add(0, createEnchantHeader(usedEnchantabilityPoints, enchantabilityMax))
        newToolTip.add(1, toolTipSeperator)

        toolTipIndex = 2
        if (enchantments != null && hasEnchants) {
            for (enchantment in enchantments) {
                addEnchantToolTip(enchantment)
            }
            this.addItemFlags(ItemFlag.HIDE_ENCHANTS)
        } else if (storedEnchantments != null && hasStoredEnchants) {
            for (enchantment in storedEnchantments) {
                addEnchantToolTip(enchantment)
            }
            this.addItemFlags(ItemFlag.HIDE_STORED_ENCHANTS)
        }

        if (usedEnchantabilityPoints < enchantabilityMax) {
        }

        if (isCustomWeapon && showDescriptions && weaponType != null) {
            newToolTip.add(toolTipIndex++, smallToolTipSeperator)
            newToolTip.add(toolTipIndex++, createWeaponHeader(weaponType))
            if (weaponType in WeaponMaps.PIERCING_WEAPONS) {
                newToolTip.add(toolTipIndex++,
                    darkGrayTextComponent("- Piercing Damage (Deals damage along a ray)"))
            } else if (weaponType in WeaponMaps.SLASHING_WEAPONS) {
                newToolTip.add(toolTipIndex++,
                    darkGrayTextComponent("- Slashing Damage (Can do AoE damage slashes)"))
            } else if (weaponType in WeaponMaps.BLUNT_WEAPONS) {
                newToolTip.add(toolTipIndex++,
                    darkGrayTextComponent("- Blunt Damage (Can do AoE damage smashes)"))
            }

            if (weaponType in WeaponMaps.CAN_PARRY) {
                newToolTip.add(
                    toolTipIndex++,
                    darkGrayTextComponent("- Parry (Hold to mitigate 50% incoming melee damage)"))
            }
            if (weaponType in WeaponMaps.DUAL_WIELDABLE) {
                newToolTip.add(
                    toolTipIndex++,
                    darkGrayTextComponent("- Dual Wieldable (Can attack from Off-Hand)"))
            }
            if (weaponType in WeaponMaps.THROWABLE) {
                newToolTip.add(
                    toolTipIndex++,
                    darkGrayTextComponent("- Throwable (Can throw weapon as projectile)"))
            }
            if (weaponType in WeaponMaps.CAN_KINETIC_CHARGE) {
                newToolTip.add(
                    toolTipIndex++,
                    darkGrayTextComponent("- Chargeable (Hold weapon to do a charge attack)"))
            }

            if (weaponType in WeaponMaps.BONUS_CRIT_DAMAGE) {
                val critModifier = WeaponMaps.BONUS_CRIT_DAMAGE[weaponType]!! + 0.5F
                newToolTip.add(
                    toolTipIndex++,
                    darkGrayTextComponent("- Critical Damage Modifier is ${"%.2f".format(1 + critModifier)}%"))
            }
            if (weaponType in WeaponMaps.DISABLE_SHIELDS) {
                val disableTime = WeaponMaps.DISABLE_SHIELDS[weaponType]!! / 20
                newToolTip.add(
                    toolTipIndex++,
                    darkGrayTextComponent("- Can disable Blocking for ${disableTime} seconds"))
            }
            if (this.isMiningTool()) {
                newToolTip.add(
                    toolTipIndex++,
                    darkGrayTextComponent(MINING_TOOL_LINE))
            }

        }

        if (isCustomWeapon) {
            var flatAttackSpeed = 0.0
            var percentAttackSpeed = 0.0
            var flatAttackDamage = 0.0
            var percentAttackDamage = 0.0
            var attacksPerSecond = 0.0
            var damagePerSecond = 0.0
            var attackRange = 3.0

            val modifiers = this.getData(DataComponentTypes.ATTRIBUTE_MODIFIERS)
            if (modifiers != null) {
                for (x in modifiers.modifiers()) {
                    if (x.attribute() == Attribute.ATTACK_SPEED) {
                        if (x.modifier().key.key == AttributeTags.ITEM_RESET_ATTACK_SPEED) {
                            continue
                        } else {
                        }
                        if (x.modifier().operation == AttributeModifier.Operation.ADD_NUMBER) {
                            flatAttackSpeed += x.modifier().amount
                        }
                        else if (x.modifier().operation == AttributeModifier.Operation.ADD_SCALAR) {
                            percentAttackSpeed += x.modifier().amount
                        }
                    }
                    if (x.attribute() == Attribute.ATTACK_DAMAGE) {
                        if (x.modifier().operation == AttributeModifier.Operation.ADD_NUMBER) {
                            flatAttackDamage += x.modifier().amount
                        }
                        else if (x.modifier().operation == AttributeModifier.Operation.ADD_SCALAR) {
                            percentAttackDamage += x.modifier().amount
                        }
                    }
                    if (x.attribute() == Attribute.ENTITY_INTERACTION_RANGE) {
                        if (x.modifier().operation == AttributeModifier.Operation.ADD_NUMBER) {
                            attackRange += x.modifier().amount
                        }
                    }
                }
            }
            if (hasEnchants) {
                for (enchant in enchantments) {
                    when(enchant.key.getNameId()) {
                        "sharpness" -> {
                            flatAttackDamage += (0.5 * enchant.value + 0.5)
                        }
                        "agile" -> {
                            percentAttackSpeed += (0.05 * enchant.value)
                        }
                    }
                }

            }

            val speedFinal = flatAttackSpeed * (1 + percentAttackSpeed)
            attacksPerSecond = (20 / (round(20 / speedFinal)))
            val attackFinal = flatAttackDamage * (1 + percentAttackDamage)
            damagePerSecond = ((0.2 + 0.8) * flatAttackDamage) * attacksPerSecond

            newToolTip.add(toolTipIndex++,darkGrayTextComponent(""))
            newToolTip.add(
                toolTipIndex++,
                grayTextComponent("When in Main Hand: "))
            newToolTip.add(
                toolTipIndex++,
                blueTextComponent("${"%.1f".format(damagePerSecond)} Damage Per Second"))
            newToolTip.add(
                toolTipIndex++,
                darkGrayTextComponent(" | ${"%.1f".format(attackFinal)} Damage per Hit"))
            newToolTip.add(
                toolTipIndex++,
                darkGrayTextComponent(" | ${"%.2f".format(attacksPerSecond)} Attacks per Second"))
            if (showDescriptions) {
                newToolTip.add(
                    toolTipIndex++,
                    darkGrayTextComponent(" | ${"%.2f".format(attackRange)} Attack Range"))
            }

            this.addItemFlags(ItemFlag.HIDE_ATTRIBUTES)
        }

        if (oldLore != null) {
            var oldSeperatorIndex = oldLore.indexOf(toolTipSeperator)
            if (oldSeperatorIndex == -1) {

            }
            else {

            }
        }

        this.lore(newToolTip)

        return true
    }

    // Weapons made before the mining line was limited to real mining tools still carry it in their saved lore.
    fun ItemStack.removeFalseMiningLine() {
        if (getWeaponType() == null || isMiningTool()) return
        val oldLore = this.lore() ?: return
        val newLore = oldLore.filterNot { PlainTextComponentSerializer.plainText().serialize(it) == MINING_TOOL_LINE }
        if (newLore.size != oldLore.size) this.lore(newLore)
    }

    private fun ItemStack.getWeaponType(): String? {
       return this.getStringTag(ItemDataTags.TOOL_TYPE)
    }

    private val toolTipSeperator: TextComponent
        get() = Component.text("-----------*-----------", CustomColors.DARK_GRAY.color).decoration(TextDecoration.ITALIC, TextDecoration.State.FALSE)

    private val smallToolTipSeperator: TextComponent
        get() = Component.text("---------------*", CustomColors.DARK_GRAY.color).decoration(TextDecoration.ITALIC, TextDecoration.State.FALSE)

    private val toolTipFooter: TextComponent
        get() = Component.text("                       ", CustomColors.DARK_GRAY.color).decoration(TextDecoration.ITALIC, TextDecoration.State.FALSE)

    private val emptyGildedSlot: TextComponent
        get() = Component.text("+ Empty Gilded Slot", CustomColors.GILDED.color).decoration(TextDecoration.ITALIC, TextDecoration.State.FALSE)

    private val emptyEnchantSlot: TextComponent
        get() = Component.text("+ Empty Enchant Slot", CustomColors.GRAY.color).decoration(TextDecoration.ITALIC, TextDecoration.State.FALSE)

    private fun darkGrayTextComponent(text: String): TextComponent {
        return Component.text(text, CustomColors.DARK_GRAY.color).decoration(TextDecoration.ITALIC, TextDecoration.State.FALSE)
    }

    private fun grayTextComponent(text: String): TextComponent {
        return Component.text(text, CustomColors.GRAY.color).decoration(TextDecoration.ITALIC, TextDecoration.State.FALSE)
    }

    private fun blueTextComponent(text: String): TextComponent {
        return Component.text(text, CustomColors.BLUE.color).decoration(TextDecoration.ITALIC, TextDecoration.State.FALSE)
    }

    private fun createEnchantHeader(used: Int, total: Int = 35): TextComponent {
        return Component.text("Enchantability Points: ", CustomColors.GRAY.color).decoration(TextDecoration.ITALIC, TextDecoration.State.FALSE)
            .append(Component.text("[$used/$total]", CustomColors.ENCHANT.color).decoration(TextDecoration.ITALIC, TextDecoration.State.FALSE))
    }

    private fun createWeaponHeader(text: String): TextComponent {
        return Component.text("Weapon Attributes: ", CustomColors.GRAY.color).decoration(TextDecoration.ITALIC, TextDecoration.State.FALSE)
            .append(Component.text("[${text.toTitleCase()}]", CustomColors.BLUE.color))
    }

    private fun String.toTitleCase(): String {
        return split('_', '-', ' ')
            .filter { it.isNotEmpty() }
            .joinToString(" ") { it.replaceFirstChar { c -> c.titlecase() } }
    }

    private fun createEnchantComponent(enchantment: Enchantment, level: Int, pointCost: Int): Component {
        val color = if (enchantment.isCursed) {
            CustomColors.CURSED.color
        }
        else if (enchantment.maxLevel < level) {
            CustomColors.SHINY.color
        }
        else {
            CustomColors.GRAY.color
        }
        return enchantment
            .displayName(level).color(color)
            .append(Component.text(" [$pointCost]").color(CustomColors.ENCHANT.color))
            .decoration(TextDecoration.ITALIC, TextDecoration.State.FALSE)
    }



}