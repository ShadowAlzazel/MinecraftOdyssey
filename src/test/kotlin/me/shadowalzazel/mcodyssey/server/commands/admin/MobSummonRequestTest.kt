package me.shadowalzazel.mcodyssey.server.commands.admin

import org.bukkit.Material
import org.bukkit.entity.EntityType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class MobSummonRequestTest {
    @Test
    fun plainNamedSummonsStillWork() {
        val request = MobSummonRequest.parse(arrayOf("savage_knight"))
        assertEquals(SummonSource.Named("savage_knight"), request.source)
        assertEquals(1, request.count)
        assertNull(request.gear)
        assertNull(request.weapon)
        assertFalse(request.giant)
    }

    @Test
    fun vanillaMobsCanSelectARealStructureProfileAndOverrides() {
        val request = MobSummonRequest.parse(arrayOf(
            "minecraft:spider", "profile=sunken_library", "giant=true", "name=Library_Spider",
            "hp=40", "damage=8", "scale=2", "count=2", "ai=false", "gear=none", "weapon=none",
        ))
        assertEquals(SummonSource.Vanilla(EntityType.SPIDER), request.source)
        assertEquals("sunken_library", request.profile?.key)
        assertTrue(request.giant)
        assertEquals("Library Spider", request.name)
        assertEquals(40.0, request.health)
        assertEquals(8.0, request.damage)
        assertEquals(2.0, request.scale)
        assertEquals(2, request.count)
        assertEquals(false, request.ai)
        assertEquals(SummonGear.NONE, request.gear)
        assertEquals(Material.AIR, request.weapon)
    }

    @Test
    fun invalidOptionsFailBeforeTheCommandSpawnsAnything() {
        for (bad in listOf("count=17", "hp=NaN", "scale=0", "ai=maybe", "gear=unknown", "hp", "setting=1")) {
            assertThrows(bad, IllegalArgumentException::class.java) {
                MobSummonRequest.parse(arrayOf("spider", bad))
            }
        }
        assertThrows(IllegalArgumentException::class.java) {
            MobSummonRequest.parse(arrayOf("vanguard", "profile=sunken_library"))
        }
        assertThrows(IllegalArgumentException::class.java) {
            MobSummonRequest.parse(arrayOf("spider", "hp=20", "hp=30"))
        }
    }

    @Test
    fun completionSuggestsMatchingProfileAndNamedMobIds() {
        assertEquals(listOf("profile=sunken_library"), MobSummonRequest.suggest(arrayOf("spider", "profile=sun")))
        assertTrue("odyssey:savage_knight" in MobSummonRequest.suggest(arrayOf("odyssey:sav")))
    }
}
