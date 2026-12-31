package me.shadowalzazel.mcodyssey.common.enchantments

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class TomeKindTest {
    @Test
    fun enchantingTableOffersOnlyTheExistingThreeTiers() {
        assertEquals(
            mapOf(
                1 to listOf(TomeKind.DISCHARGE, TomeKind.PROMOTION),
                2 to listOf(TomeKind.IMITATION, TomeKind.EXPENDITURE),
                3 to listOf(TomeKind.AVARICE, TomeKind.HARMONY),
            ),
            TomeKind.tableChoices.groupBy { it.tier },
        )
    }

    @Test
    fun rareTomesStillHaveSmithingDefinitions() {
        for (tome in listOf(TomeKind.EXTRACTION, TomeKind.REPLICATION)) {
            assertEquals(tome, TomeKind.forId(tome.id))
            assertNotNull(tome.afterTake)
            assertNull(tome.tier)
        }
        assertNull(TomeKind.forId("blank_tome"))
    }
}
