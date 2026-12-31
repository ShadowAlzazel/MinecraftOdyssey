package me.shadowalzazel.mcodyssey.common.alchemy

import org.bukkit.Material
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BrewingRuleTest {
    @Test
    fun oneBatchCanContainEligibleAndIneligibleBottles() {
        val rule = requireNotNull(BrewingRule.forIngredient(Material.DIAMOND))
        assertTrue(rule.accepts(Material.POTION, enhanced = false, hasBaseEffects = true, hasCustomEffects = false))
        assertFalse(rule.accepts(Material.POTION, enhanced = false, hasBaseEffects = false, hasCustomEffects = false))
        assertFalse(rule.accepts(Material.POTION, enhanced = true, hasBaseEffects = true, hasCustomEffects = true))
        assertFalse(rule.accepts(Material.SPLASH_POTION, enhanced = false, hasBaseEffects = true, hasCustomEffects = false))
        assertFalse(rule.accepts(Material.POTION, enhanced = false, hasBaseEffects = true, hasCustomEffects = false, amount = 2))
    }

    @Test
    fun nativeConversionsAndCustomConversionsKeepTheirInputForms() {
        val splash = BrewingRule.SPLASH
        assertFalse(splash.accepts(Material.POTION, enhanced = false, hasBaseEffects = true, hasCustomEffects = false))
        assertTrue(splash.accepts(Material.POTION, enhanced = true, hasBaseEffects = false, hasCustomEffects = true))
        assertFalse(splash.accepts(Material.LINGERING_POTION, enhanced = true, hasBaseEffects = false, hasCustomEffects = true))
        assertEquals(Material.SPLASH_POTION, splash.outputForm)
        assertTrue(BrewingRule.LINGERING.accepts(Material.SPLASH_POTION, false, false, true))
        assertFalse(BrewingRule.LINGERING.accepts(Material.POTION, false, false, true))
        assertEquals(Material.LINGERING_POTION, BrewingRule.LINGERING.outputForm)
        assertTrue(BrewingRule.BLAST.accepts(Material.SPLASH_POTION, false, true, false))
        assertEquals(Material.SPLASH_POTION, BrewingRule.BLAST.outputForm)
    }

    @Test
    fun convertingAVialRetainsItsRelativeDurationAndSupportsLegacyVials() {
        val tolerance = 0.0001f
        assertEquals(0.4f, PotionVial.scaleForNewForm(0.4f, 1f, 1f), tolerance)
        assertEquals(0.1f, PotionVial.scaleForNewForm(0.4f, 1f, 0.25f), tolerance)
        assertEquals(0.25f, PotionVial.scaleForNewForm(1f, 1f, 0.25f), tolerance)
    }

    @Test
    fun modelsRetainOldBottleAndAdditionalSlotsWhenOnlyCapChanges() {
        val old = listOf("alchemy_potion", "square_bottle", "diamond_cap", "extra")
        assertEquals(
            listOf("alchemy_potion", "square_bottle", "splash_cap", "extra"),
            PotionAppearance.layerStrings(old, PotionStyle(cap = "splash_cap")),
        )
        assertEquals(
            listOf("alchemy_potion", "volumetric_bottle", "cap"),
            PotionAppearance.layerStrings(emptyList(), PotionStyle(bottle = "volumetric_bottle")),
        )
    }
}
