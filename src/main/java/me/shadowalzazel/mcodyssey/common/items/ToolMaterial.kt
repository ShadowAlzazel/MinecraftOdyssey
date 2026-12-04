package me.shadowalzazel.mcodyssey.common.items

enum class ToolMaterial(
    val nameId: String,
    val customName: String,
    val attackDamage: Double,
    val vanillaBase: String,
    val maxDurability: Int? = null
) {
    WOODEN("wooden", "Wooden", 1.0, "wooden"),
    GOLDEN("golden", "Golden", 1.5, "golden"),
    COPPER("copper", "Copper", 2.5, "copper"),
    STONE("stone", "Stone", 2.0, "stone"),
    IRON("iron", "Iron", 3.0, "iron"),
    DIAMOND("diamond", "Diamond", 4.0, "diamond"),
    NETHERITE("netherite", "Netherite", 5.0, "netherite"),

    SILVER("silver", "Silver", 3.0, "iron", 337),
    SOUL_STEEL("soul_steel", "Soul Steel", 4.0, "iron", 666),
    TITANIUM("titanium", "Titanium", 4.0, "iron", 1002),
    ANODIZED_TITANIUM("anodized_titanium", "Anodized Titanium", 4.0, "iron", 1002),
    IRIDIUM("iridium", "Iridium", 5.0, "diamond", 3108),
    MITHRIL("mithril", "Mithril", 6.0, "diamond", 1789),
    CRYSTAL_ALLOY("crystal_alloy", "Crystal Alloy", 4.0, "iron", 1123);

}