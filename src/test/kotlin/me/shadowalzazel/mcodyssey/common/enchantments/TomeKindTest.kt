package me.shadowalzazel.mcodyssey.common.enchantments

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class TomeKindTest {
    @Test
    fun enchantingTableOffersOnlyTheExistingThreeTiers() {
        assertEquals(
            mapOf(
                TomeTier.I to listOf(TomeKind.DISCHARGE, TomeKind.PROMOTION),
                TomeTier.II to listOf(TomeKind.IMITATION, TomeKind.EXPENDITURE),
                TomeTier.III to listOf(TomeKind.AVARICE, TomeKind.HARMONY),
            ),
            TomeKind.tableOffers.groupBy({ it.tier }, { it.tome }),
        )
    }

    @Test
    fun everyOfferCostsOneMoreThanItsTier() {
        assertEquals(
            mapOf(TomeTier.I to setOf(2), TomeTier.II to setOf(3), TomeTier.III to setOf(4)),
            TomeKind.tableOffers.groupBy { it.tier }.mapValues { (_, offers) -> offers.map { it.cost }.toSet() },
        )
    }

    @Test
    fun rareTomesStillHaveSmithingDefinitions() {
        for (tome in listOf(TomeKind.EXTRACTION, TomeKind.REPLICATION)) {
            assertEquals(tome, TomeKind.forId(tome.id))
            assertNotNull(tome.smithing.afterTake)
            assertFalse(TomeKind.tableOffers.any { it.tome == tome })
        }
        assertNull(TomeKind.forId("blank_tome"))
    }
}
