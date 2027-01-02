package me.shadowalzazel.mcodyssey.common.recipes

import me.shadowalzazel.mcodyssey.common.items.ToolMaterial
import me.shadowalzazel.mcodyssey.common.items.ToolType
import me.shadowalzazel.mcodyssey.common.recipes.UnlockTrigger.CRAFT
import me.shadowalzazel.mcodyssey.common.recipes.UnlockTrigger.DISCOVER
import me.shadowalzazel.mcodyssey.common.recipes.UnlockTrigger.JOIN
import me.shadowalzazel.mcodyssey.common.recipes.UnlockTrigger.PICKUP

object OdysseyUnlocks {
    private fun armorSet(prefix: String) =
        listOf("helmet", "chestplate", "leggings", "boots").map { "${prefix}_$it" }

    fun register() {
        RecipeUnlocks.clear()
        RecipeUnlocks.debug = false
        RecipeUnlocks.defaultNamespace = "odyssey"

        registerGroups()
        registerToolVariants()
        registerMaterialGates()
        registerSimpleTable()
        registerBaseline()
    }

    private fun registerGroups() = with(RecipeUnlocks) {
        group(
            "arcane_basics",
            "crystal_alloy_ingot", "arcane_pen", "arcane_scepter",
            "arcane_wand", "crystal_alloy_trimmers")
        group("starter_gear",
            "wooden_dagger", "bundle")
        group("titanium_equipment",
            "tinkered_musket", "builders_gauntlet")

        group("part_upgrade_kit",
            "empty_part_upgrade_template", "empty_part_upgrade_template_replicate",
            "blade_part_upgrade_template", "hilt_part_upgrade_template",
            "handle_part_upgrade_template", "pommel_part_upgrade_template",
            "blade_part_upgrade_template_replicate", "hilt_part_upgrade_template_replicate",
            "handle_part_upgrade_template_replicate", "pommel_part_upgrade_template_replicate")

        group("boba_teas",
            "earl_lily_boba_tea", "oolong_orchid_boba_tea", "matcha_melon_boba_tea",
            "thai_tulip_boba_tea", "allium_jade_boba_tea", "cornflower_ceylon_boba_tea")
    }

    // Crafting a vanilla tool unlocks every custom variant with the same vanilla base and material.

    private fun registerToolVariants() = RecipeUnlocks.rule("tool_variants") {
        on(DISCOVER, CRAFT)
        requireToolMaterial()
        requireVanillaTool()
        grantEach { ctx ->
            ToolType.entries
                .filter { it.vanillaBase == ctx.toolType!!.vanillaBase && it != ctx.toolType }
                .map { "${ctx.toolMaterial!!.nameId}_${it.toolName}" }
        }
    }

    private fun registerMaterialGates() = with(RecipeUnlocks) {

        rule("diamond_to_arcana") {
            onAnyTrigger()
            whenToolMaterial(ToolMaterial.DIAMOND)
            grantGroup("arcane_basics")
        }

        rule("silver_gear") {
            on(DISCOVER, PICKUP, CRAFT)
            whenIdIs("silver_ingot", "silver_nugget")
            grant("alchemical_diffuser", "silver_ingot", "silver_nugget")
        }

        rule("mithril_gear") {
            on(DISCOVER, PICKUP, CRAFT)
            whenIdIs("mithril_ingot")
            grant("mithril_upgrade_template")
        }

        rule("titanium_gear") {
            on(DISCOVER, PICKUP, CRAFT)
            whenIdIs("titanium_ingot")
            grant("titanium_upgrade_template")
            grantGroup("titanium_equipment")
        }

        rule("iridium_gear") {
            on( DISCOVER, PICKUP, CRAFT)
            whenIdIs("iridium_ingot", "iridium_nugget")
            grant("iridium_upgrade_template", "iridium_ingot", "iridium_nugget")
        }

        rule("crystal_alloy_gear") {
            on(DISCOVER, PICKUP, CRAFT)
            whenIdIs("crystal_alloy_ingot")
            grant("crystal_alloy_upgrade_template")
            grantGroup("arcane_basics")
        }

        rule("soul_steel_gear") {
            on(DISCOVER, PICKUP, CRAFT)
            whenIdIs("soul_steel_ingot", "soul_sand", "soul_soil", "ectoplasm")
            grant("soul_steel_upgrade_template")
        }

        rule("spectreglass") {
            on(DISCOVER, PICKUP, CRAFT)
            whenIdIs("crystal_alloy_ingot", "ectoplasm")
            grant("spectreglass")
        }

        rule("spectreglass_gear") {
            on(DISCOVER, PICKUP, CRAFT)
            whenIdIs("spectreglass")
            grant(armorSet("spectreglass") + "spectreglass_chisel")
        }

        rule("weapon_part_patterns_and_upgrades") {
            on(DISCOVER, PICKUP, CRAFT)
            whenIdContains("part_pattern")
            grantGroup("part_upgrade_kit")
        }

        rule("part_pattern_replicas") {
            on(DISCOVER, PICKUP, CRAFT)
            whenIdMatches(Regex("^(\\w+)_part_pattern$"))
            grantEach { ctx -> listOf(ctx.id + "_replicate") }
        }

        rule("armor_trim_smithing_template_replicas") {
            on(DISCOVER, PICKUP, CRAFT)
            whenIdMatches(Regex("^(\\w+)_armor_trim_smithing_template$"))
            grantEach { ctx -> listOf("odyssey:" + ctx.id + "_replicate") }
        }

        rule("cocoa_boba") {
            on(DISCOVER, PICKUP, CRAFT)
            whenIdIs("cocoa_beans")
            grantGroup("boba_teas")
        }
    }

    private fun registerSimpleTable() = RecipeUnlocks.table(
        "wheat"   to listOf("tonkatsu", "french_toast"),
        "cooked_beef"      to listOf("steak_and_eggs"),
        "amethyst_shard"   to listOf("crystal_alloy_ingot", "blank_tome", "cauldron_codex", "crystal_candy",
            "crystalline_compost", "prismatic_name_tag"),
        "book"             to listOf("blank_tome", "cauldron_codex"),
        "empty_part_upgrade_template" to listOf("empty_part_upgrade_template_replicate"),
        "gold_ingot"       to listOf("empty_part_upgrade_template"),
        "lapis_lazuli"     to listOf("empty_part_upgrade_template"),
        "netherite_ingot"  to listOf("auto_crossbow"),
        "heavy_core"       to listOf("auto_crossbow", "tinkered_musket"),
        "gunpowder"        to listOf("sulfur_powder", "gunpowder_from_sulfur", "explosive_arrow"),
        "cocoa_beans"      to listOf("chocolate_mochi", "coffee"),
        "cooked_cod"       to listOf("fish_n_chips"),
        "salmon"           to listOf("salmon_roll"),
        "sweet_berries"    to listOf("fruit_bowl", "crystal_candy"),
        "cooked_chicken"   to listOf("shoyu_ramen"),
        "spider_eye"       to listOf("spider_eye_boba"),
        "bone"             to listOf("dog_spinach", "dog_milk_bone"),
        "crossbow"         to listOf("compact_crossbow", "auto_crossbow", "chain_hook"),
        "shield"           to listOf("wooden_buckler", "iron_buckler", "diamond_buckler", "netherite_buckler", "iridium_buckler"),
    )

    private fun registerBaseline() = RecipeUnlocks.rule("baseline") {
        on(JOIN)
        grantGroup("starter_gear")
    }
}