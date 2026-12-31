package me.shadowalzazel.mcodyssey.common.alchemy

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CauldronIngredientsTest {
    @Test
    fun aDuplicateIngredientCannotStandInForARequiredDifferentOne() {
        assertNull(CauldronIngredients.assign(listOf(listOf(0, 1), emptyList()), 2))
        assertNull(CauldronIngredients.assign(listOf(listOf(0), listOf(0)), 2))
    }

    @Test
    fun overlappingPotionRequirementsCanMatchInEitherDropOrder() {
        // One multi-effect potion could satisfy either slot, the other can satisfy only the first.
        assertEquals(listOf(1, 0), CauldronIngredients.assign(listOf(listOf(0, 1), listOf(0)), 2))
        assertEquals(listOf(0, 1), CauldronIngredients.assign(listOf(listOf(0, 1), listOf(1)), 2))
        assertEquals(listOf(1, 0, 2), CauldronIngredients.assign(listOf(listOf(0, 1), listOf(0, 2), listOf(0, 2)), 3))
    }

    @Test
    fun anUnrelatedDropMakesTheBatchIneligible() {
        assertNull(CauldronIngredients.assign(listOf(listOf(0), listOf(1)), 3))
    }

    @Test
    fun customAndNamedConcoctionsKeepTheirConcentrationProgression() {
        assertEquals(listOf(1.0, 0.8, 0.6, 0.4), (2..5).map(ConcoctionBlend.CUSTOM::concentration))
        assertEquals(1.25, ConcoctionBlend.NAMED.concentration(2), 0.0)
    }
}
