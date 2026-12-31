package me.shadowalzazel.mcodyssey.common.alchemy

internal object CauldronIngredients {
    /** Returns the distinct input index assigned to each recipe slot, in recipe order. */
    fun assign(candidates: List<List<Int>>, inputCount: Int): List<Int>? {
        if (candidates.size != inputCount || candidates.any { it.isEmpty() }) return null

        val used = BooleanArray(inputCount)
        val assignment = IntArray(inputCount)
        val slots = candidates.indices.sortedBy { candidates[it].size }

        fun assignSlot(depth: Int): Boolean {
            if (depth == slots.size) return true
            val slot = slots[depth]
            for (input in candidates[slot]) {
                if (used[input]) continue
                used[input] = true
                assignment[slot] = input
                if (assignSlot(depth + 1)) return true
                used[input] = false
            }
            return false
        }

        return if (assignSlot(0)) assignment.toList() else null
    }
}
