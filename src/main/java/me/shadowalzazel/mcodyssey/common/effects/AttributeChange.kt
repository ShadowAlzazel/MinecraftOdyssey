package me.shadowalzazel.mcodyssey.common.effects

import org.bukkit.attribute.Attribute
import org.bukkit.attribute.AttributeModifier

data class AttributeChange(
    val attribute: Attribute,
    val operation: AttributeModifier.Operation,
    val amount: (level: Double) -> Double
)
