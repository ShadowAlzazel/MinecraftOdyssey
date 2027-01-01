package me.shadowalzazel.mcodyssey.common.smithing

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class WeaponPartChangeTest {
    @Test
    fun changeUsesTheSamePatternAndPartKeysAsSmithing() {
        val change = WeaponPartChange.fromIds("voyager_part_pattern", "handle_part_upgrade_template")
        assertNotNull(change)
        requireNotNull(change)
        assertEquals("handle", change.part)
        assertEquals(2, change.index)
        assertEquals("voyager_handle", change.model)
        assertEquals("Standard", change.currentPart(emptyList()))
        assertEquals("Danger", change.currentPart(listOf("longsword", "blade", "danger_handle")))
        assertNull(WeaponPartChange.fromIds("unknown", "handle_part_upgrade_template"))
    }

    @Test
    fun aPartChangeKeepsOtherModelSlotsAndExtras() {
        val original = listOf("longsword", "blade", "danger_handle", "hilt", "pommel", "no_trim", "extra")
        val result = WeaponModelParts.replaceSlot(original, "longsword", 2, "voyager_handle")

        assertEquals(listOf("longsword", "blade", "voyager_handle", "hilt", "pommel", "no_trim", "extra"), result)
        assertEquals("danger_handle", original[2])
    }

    @Test
    fun aLegacyShortListGetsDefaultsBeforeReplacingItsPart() {
        val result = WeaponModelParts.replaceSlot(listOf("longsword", "danger_blade"), "longsword", 4, "voyager_pommel")
        assertEquals(listOf("longsword", "danger_blade", "handle", "hilt", "voyager_pommel", "no_trim"), result)
    }

    @Test
    fun workbenchExposesOnlyPartSlotsWithResourcePackVariants() {
        assertEquals(listOf("blade", "hilt", "pommel"), WeaponPartCatalog.partsFor("longsword"))
        assertEquals(listOf("blade", "hilt", "pommel"), WeaponPartCatalog.partsFor("zweihander"))
        for (polearm in listOf("double_axe", "glaive", "halberd", "longaxe", "pike", "poleaxe", "warhammer")) {
            assertEquals(listOf("blade", "hilt", "pommel", "handle"), WeaponPartCatalog.partsFor(polearm))
        }
        assertEquals(listOf("hilt"), WeaponPartCatalog.partsFor("broadsword"))
        assertEquals(emptyList<String>(), WeaponPartCatalog.partsFor("chakram"))
        assertEquals(emptyList<String>(), WeaponPartCatalog.partsFor(null))
    }

    @Test
    fun spawnedWeaponsRollOnlyPartsTheirModelsSupport() {
        val pattern = listOf("voyager")
        assertEquals(
            listOf("poleaxe", "voyager_blade", "voyager_handle", "voyager_hilt", "voyager_pommel", "no_trim"),
            WeaponModelParts.styledSlots(emptyList(), "poleaxe", pattern),
        )
        assertEquals(
            listOf("longsword", "voyager_blade", "handle", "voyager_hilt", "voyager_pommel", "jade", "extra"),
            WeaponModelParts.styledSlots(
                listOf("longsword", "blade", "handle", "hilt", "pommel", "jade", "extra"), "longsword", pattern,
            ),
        )
        assertEquals(emptyList<String>(), WeaponModelParts.styledSlots(emptyList(), "scythe", pattern))
    }

    @Test
    fun workbenchAndRecipeResolveTheSameChange() {
        val recipeChange = WeaponPartChange.fromIds("voyager_part_pattern", "hilt_part_upgrade_template")
        assertNotNull(recipeChange)
        assertEquals(recipeChange, WeaponPartChange.fromPart("hilt", "voyager_part_pattern"))
        assertNull(WeaponPartChange.fromPart("hilt", "empty_part_pattern"))
    }
}
