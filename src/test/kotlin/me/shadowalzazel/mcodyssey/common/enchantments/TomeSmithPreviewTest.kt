package me.shadowalzazel.mcodyssey.common.enchantments

import org.bukkit.inventory.ItemStack
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TomeSmithPreviewTest {
    @Test
    fun confirmationRejectsAChangedTomeOrTarget() {
        val target = TestItem("original sword")
        val preview = TomeSmithPreview(TomeKind.PROMOTION, target, TestItem("promoted sword"))

        assertTrue(preview.matches(TomeKind.PROMOTION, TestItem("original sword")))
        assertFalse(preview.matches(TomeKind.DISCHARGE, target))
        assertFalse(preview.matches(TomeKind.PROMOTION, TestItem("different sword")))
        assertFalse(preview.matches(TomeKind.PROMOTION, null))
    }

    private class TestItem(private val identity: String) : ItemStack() {
        override fun isSimilar(stack: ItemStack?): Boolean = stack is TestItem && stack.identity == identity
    }
}
