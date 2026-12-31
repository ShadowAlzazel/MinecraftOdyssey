package me.shadowalzazel.mcodyssey.common.enchantments.registry

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class EnchantmentDescriptionsTest {
    @Test
    fun catalogKeepsVanillaArmorMeleeAndUnknownDescriptions() {
        assertEquals(listOf("- Repairs the item using experience."), EnchantmentDescriptions.lines("mending", 1))
        assertEquals(
            listOf(
                "- Reduce critical hit damage by 20%=[level x 10].",
                "- Reduce smashing damage by 8%=[level x 4].",
            ),
            EnchantmentDescriptions.lines("antibonk", 2),
        )
        assertTrue(EnchantmentDescriptions.lines("aerosion_aspect", 3).single().contains("12%=[level x 4]"))
        assertEquals(listOf("No description for unknown"), EnchantmentDescriptions.lines("unknown", 1))
    }
}
