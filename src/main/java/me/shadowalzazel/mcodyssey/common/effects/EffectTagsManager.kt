package me.shadowalzazel.mcodyssey.common.effects

import me.shadowalzazel.mcodyssey.Odyssey
import me.shadowalzazel.mcodyssey.util.DataTagManager
import me.shadowalzazel.mcodyssey.util.constants.EffectTags
import me.shadowalzazel.mcodyssey.util.constants.EntityTags
import me.shadowalzazel.mcodyssey.util.constants.ItemDataTags
import org.bukkit.Color
import org.bukkit.NamespacedKey
import org.bukkit.Particle
import org.bukkit.entity.AreaEffectCloud
import org.bukkit.entity.ThrownPotion
import org.bukkit.inventory.ItemStack
import org.bukkit.persistence.PersistentDataType

data class EffectPayload(val id: String, val durationTicks: Int, val amplifier: Int)

interface EffectTagsManager : DataTagManager {
    fun ItemStack.readOdysseyEffect(): EffectPayload? {
        val id = getStringTag(ItemDataTags.ODYSSEY_EFFECT_TAG)?.takeUnless { it == EffectTags.NO_EFFECT } ?: return null
        return EffectPayload(
            id,
            getIntTag(ItemDataTags.ODYSSEY_EFFECT_TIME) ?: 0,
            getIntTag(ItemDataTags.ODYSSEY_EFFECT_AMPLIFIER) ?: 0,
        )
    }

    fun ItemStack.writeOdysseyEffect(effect: EffectPayload) {
        setStringTag(ItemDataTags.ODYSSEY_EFFECT_TAG, effect.id)
        setIntTag(ItemDataTags.ODYSSEY_EFFECT_TIME, effect.durationTicks)
        setIntTag(ItemDataTags.ODYSSEY_EFFECT_AMPLIFIER, effect.amplifier)
    }

    fun AreaEffectCloud.readOdysseyEffect(): EffectPayload? {
        if (EntityTags.CUSTOM_EFFECT_CLOUD !in scoreboardTags) return null
        val data = persistentDataContainer
        val id = data[cloudKey(EntityTags.CUSTOM_EFFECT_TAG), PersistentDataType.STRING]
            ?.takeUnless { it == EffectTags.NO_EFFECT } ?: return null
        return EffectPayload(
            id,
            data[cloudKey(EntityTags.CUSTOM_EFFECT_TIME), PersistentDataType.INTEGER] ?: 1,
            data[cloudKey(EntityTags.CUSTOM_EFFECT_AMPLIFIER), PersistentDataType.INTEGER] ?: 0,
        )
    }

    fun createOdysseyEffectCloud(potion: ThrownPotion, cloud: AreaEffectCloud) {
        val effect = potion.item.readOdysseyEffect() ?: return
        val (tag, color) = when (effect.id) {
            EffectTags.FREEZING -> EntityTags.FREEZING_CLOUD to EffectColors.FREEZING
            EffectTags.ROTTING -> EntityTags.DECAYING_CLOUD to EffectColors.ROTTING
            EffectTags.ABLAZE -> EntityTags.BLAZING_CLOUD to EffectColors.ABLAZE
            EffectTags.IRRADIATED -> EntityTags.IRRADIATED_CLOUD to EffectColors.IRRADIATED
            EffectTags.MIASMA -> EntityTags.MIASMA_CLOUD to EffectColors.MIASMA
            EffectTags.CORRODING -> EntityTags.CORROSION_CLOUD to EffectColors.CORROSION
            EffectTags.ACCURSED -> EntityTags.ACCURSED_CLOUD to EffectColors.ACCURSED
            EffectTags.SOUL_DAMAGE -> EntityTags.TIMED_CLOUD to EffectColors.SOUL
            EffectTags.SHIMMER -> EntityTags.TIMED_CLOUD to EffectColors.SHIMMER
            else -> EntityTags.TIMED_CLOUD to null
        }
        if (effect.id == EffectTags.ABLAZE) cloud.particle = Particle.SMALL_FLAME
        cloud.setColor(color?.toItemColor() ?: Color.WHITE)
        cloud.addScoreboardTag(tag)
        cloud.addScoreboardTag(EntityTags.CUSTOM_EFFECT_CLOUD)
        cloud.persistentDataContainer.apply {
            set(cloudKey(EntityTags.CUSTOM_EFFECT_TAG), PersistentDataType.STRING, effect.id)
            set(cloudKey(EntityTags.CUSTOM_EFFECT_TIME), PersistentDataType.INTEGER, effect.durationTicks)
            set(cloudKey(EntityTags.CUSTOM_EFFECT_AMPLIFIER), PersistentDataType.INTEGER, effect.amplifier)
        }
    }

    private fun cloudKey(tag: String): NamespacedKey = NamespacedKey(Odyssey.instance, tag)
}
