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
}
