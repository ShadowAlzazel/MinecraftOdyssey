package me.shadowalzazel.mcodyssey.common.enchantments.effects

import me.shadowalzazel.mcodyssey.common.enchantments.effects.melee.ProjectileBlockEffects
import me.shadowalzazel.mcodyssey.common.enchantments.effects.ranged.ClusterShot
import org.bukkit.util.Vector
import org.junit.Assert.assertEquals
import org.junit.Test

class ProjectileAndFishingEffectsTest {
    @Test
    fun clusterShotProducesFourEvenlySpacedFragmentsPerLevel() {
        val velocities = ClusterShot.velocities(3)
        assertEquals(12, velocities.size)
        velocities.forEach { assertEquals(1.77, it.length(), 1e-9) }
        val sum = velocities.fold(Vector(), Vector::add)
        assertEquals(0.0, sum.x, 1e-9)
        assertEquals(0.0, sum.z, 1e-9)
        assertEquals(0, ClusterShot.velocities(0).size)
    }

    @Test
    fun mirrorForceReversesOriginalVelocityAndScalesItByLevel() {
        val incoming = Vector(3.0, 1.0, -2.0)
        val reflected = ProjectileBlockEffects.reflectedVelocity(incoming, 2)
        assertEquals(0.8 * incoming.length(), reflected.length(), 1e-9)
        assertEquals(-1.0, reflected.clone().normalize().dot(incoming.clone().normalize()), 1e-9)
        assertEquals(Vector(3.0, 1.0, -2.0), incoming)
    }

    @Test
    fun yankAddsHalfOfTheVanillaPullPerLevel() {
        val hookToOwner = Vector(10.0, 4.0, -6.0)
        val extra = FishingEnchantments.extraPull(hookToOwner, 2)
        assertEquals(1.0, extra.x, 1e-9)
        assertEquals(0.4, extra.y, 1e-9)
        assertEquals(-0.6, extra.z, 1e-9)
        assertEquals(Vector(10.0, 4.0, -6.0), hookToOwner)
    }
}
