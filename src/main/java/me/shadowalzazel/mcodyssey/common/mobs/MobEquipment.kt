package me.shadowalzazel.mcodyssey.common.mobs

import io.papermc.paper.datacomponent.DataComponentTypes
import io.papermc.paper.datacomponent.item.ItemArmorTrim
import io.papermc.paper.registry.RegistryKey
import me.shadowalzazel.mcodyssey.Odyssey
import me.shadowalzazel.mcodyssey.common.enchantments.registry.OdysseyEnchantments
import me.shadowalzazel.mcodyssey.common.items.ToolType
import me.shadowalzazel.mcodyssey.util.EquipmentGenerator
import me.shadowalzazel.mcodyssey.util.EquipmentRandomBuilder
import me.shadowalzazel.mcodyssey.util.constants.AttributeTags
import me.shadowalzazel.mcodyssey.util.constants.CustomColors
import me.shadowalzazel.mcodyssey.util.constants.EliteMobsData
import me.shadowalzazel.mcodyssey.util.constants.EntityTags
import me.shadowalzazel.mcodyssey.util.constants.ItemDataTags
import net.kyori.adventure.text.Component
import org.bukkit.Material
import org.bukkit.entity.Creeper
import org.bukkit.entity.Entity
import org.bukkit.entity.LivingEntity
import org.bukkit.event.entity.EntityRegainHealthEvent
import org.bukkit.inventory.ItemStack
import org.bukkit.inventory.meta.trim.ArmorTrim
import java.util.Random
import kotlin.collections.forEach
import kotlin.math.absoluteValue

@Suppress("UnstableApiUsage")
internal object MobEquipment : EquipmentGenerator {

    fun getDistanceDifficulty(entity: Entity): Double {
        val distanceScale = 3000.0
        val distanceFromZero = entity.location.clone().let {
            it.toBlockLocation()
            it.y = 0.0
            it.distance(it.clone().zero()).absoluteValue
        }
        return (distanceFromZero - (distanceScale / 2)).coerceAtLeast(0.0) / distanceScale
    }


    fun equipArmored(
        mob: LivingEntity,
        equipmentRandomBuilder: EquipmentRandomBuilder,
        enchantWeapon: Boolean,
        replaceOldWeapon: Boolean)
    {
        val difficulty = getDistanceDifficulty(mob)

        val mainHand: ItemStack = if (replaceOldWeapon) {
            equipmentRandomBuilder.newWeapon()
        } else {
            mob.equipment?.itemInMainHand ?: equipmentRandomBuilder.newWeapon()
        }
        val armorList = equipmentRandomBuilder.newTrimmedArmor()
        val validDualWieldWeapons = equipmentRandomBuilder.toolType in listOf(
            ToolType.DAGGER, ToolType.CHAKRAM, ToolType.SICKLE, ToolType.CUTLASS)

        if (enchantWeapon) {
            if (!mainHand.hasData(DataComponentTypes.ENCHANTMENTS)) enchantItemsRandomly(listOf(mainHand), 10 + difficulty.toInt())
            enchantItemsRandomly(armorList, 10 + difficulty.toInt())
        }
        mainHand.setIntTag(ItemDataTags.EXTRA_ENCHANTABILITY_POINTS, (1..5).random())

        mob.apply {
            setNewArmor(armorList)
            equipment?.also {
                it.setItemInMainHand(mainHand)
                it.itemInMainHandDropChance = 0.05F + (difficulty * 0.01F).toFloat()
                if (validDualWieldWeapons) {
                    it.setItemInOffHand(mainHand.clone())
                    it.itemInOffHandDropChance = 0.05F + (difficulty * 0.01F).toFloat()
                }
            }
            setArmorDropChances(0.05F)
        }
    }

    fun applyArmoredTraits(mob: LivingEntity) = with(mob) {
        val bonusHealth = 10.0 + 2.5 * getDistanceDifficulty(this)
        canPickupItems = true
        isPersistent = false
        addScoreboardTag(EntityTags.SPAWN_HANDLED)
        setHealthAttribute(bonusHealth, AttributeTags.ELITE_HEALTH)
        heal(bonusHealth, EntityRegainHealthEvent.RegainReason.CUSTOM)
        addArmorAttribute(2.0, AttributeTags.ELITE_ARMOR)
        addSpeedAttribute(0.01, AttributeTags.ELITE_SPEED)
    }

    fun equipShiny(
        mob: LivingEntity,
        equipmentRandomBuilder: EquipmentRandomBuilder,
        replaceOldWeapon: Boolean,
    ): Component? {
        if (mob is Creeper) return null
        val shinyColor = CustomColors.SHINY.color
        val difficulty = getDistanceDifficulty(mob)

        val mainHand: ItemStack = if (replaceOldWeapon) {
            equipmentRandomBuilder.newWeapon()
        } else {
            mob.equipment?.itemInMainHand ?: equipmentRandomBuilder.newWeapon()
        }
        val armorList = equipmentRandomBuilder.newTrimmedArmor()
        val validDualWieldWeapons = equipmentRandomBuilder.toolType in listOf(
            ToolType.DAGGER, ToolType.CHAKRAM, ToolType.SICKLE, ToolType.CUTLASS)

        val shinyEnchant = getCollectionFromKey(
            RegistryKey.ENCHANTMENT,
            "can_be_shiny",
            "odyssey").random()


        val shinyMax = if (shinyEnchant.maxLevel != 1) { shinyEnchant.maxLevel + 1 } else { 1 }

        val bonusEnchantTagSet = getTagFromRegistry(
            RegistryKey.ENCHANTMENT,
            "can_be_shiny",
            "odyssey")

        enchantItemsWithTagSet(listOf(mainHand), bonusEnchantTagSet, 20 + difficulty.toInt())
        mainHand.apply {
            addShinyEnchant(shinyEnchant, shinyMax)
            addEnchantment(OdysseyEnchantments.O_SHINY, 1)
            setIntTag(ItemDataTags.EXTRA_ENCHANTABILITY_POINTS, (2..5).random())
            updateToolTip()
        }
        enchantItemsRandomly(armorList, 20 + difficulty.toInt())

        val enchantName = shinyEnchant.displayName(shinyMax).color(shinyColor)
        val dangerPrefixName = EliteMobsData.newName(mob.name)
        val mobShinyName = Component.text(dangerPrefixName).color(shinyColor).append(enchantName)

        mob.apply {
            setNewArmor(armorList)
            equipment?.also {
                it.setItemInMainHand(mainHand)
                it.itemInMainHandDropChance = 0.03F + (difficulty * 0.01F).toFloat()
                if (validDualWieldWeapons) {
                    it.setItemInOffHand(mainHand.clone())
                    it.itemInOffHandDropChance = 0.02F + (difficulty * 0.01F).toFloat()
                }
            }
            setArmorDropChances(0.025F)
        }
        return mobShinyName
    }

    fun applyShinyTraits(mob: LivingEntity, name: Component?) {
        if (name == null) return
        with(mob) {
            val bonusHealth = 30.0 + 5.0 * getDistanceDifficulty(this)
            isPersistent = false
            customName(name)
            addScoreboardTag(EntityTags.SPAWN_HANDLED)
            isCustomNameVisible = true
            canPickupItems = true
            addScaleAttribute(0.2)
            setHealthAttribute(bonusHealth, AttributeTags.ELITE_HEALTH)
            addArmorAttribute(2.0, AttributeTags.ELITE_ARMOR)
            addSpeedAttribute(0.015, AttributeTags.ELITE_SPEED)
            addScoreboardTag(EntityTags.ELITE_MOB)
            heal(bonusHealth, EntityRegainHealthEvent.RegainReason.CUSTOM)
        }
    }

    fun trimMobArmor(entity: LivingEntity, armorTrim: ArmorTrim) {
        val equipment = entity.equipment ?: return
        val armor = getArmorItems(entity) ?: return
        armor.forEach { it.addDataTrim(armorTrim) }
        entity.setNewArmor(armor)
    }


    fun enchantMobWornArmorRandomly(entity: LivingEntity, levelRange: IntRange) {
        val equipment = entity.equipment ?: return
        val random = Random(Odyssey.Companion.instance.seed)
        val armor = getArmorItems(entity) ?: return
        for (x in 0..3) {
            // enchantWithLevels returns a copy; the original is unchanged.
            val item = armor[x]
            if (item.isEmpty) continue
            if (item.type == Material.AIR) continue
            val hasEnchants = item.getData(DataComponentTypes.ENCHANTMENTS)?.enchantments()?.isNotEmpty() == true
            if (hasEnchants) continue
            val enchanted = item.enchantWithLevels(levelRange.random(), false, random)
            armor[x] = enchanted
        }
        entity.setNewArmor(armor)
    }

    fun copyAndSetEquipment(entity: LivingEntity, provider: LivingEntity) {
        val providerEquipment = provider.equipment ?: return
        entity.equipment?.apply {
            armorContents = providerEquipment.armorContents.map { it?.clone() }.toTypedArray()
            setItemInMainHand(providerEquipment.itemInMainHand.clone())
            setItemInOffHand(providerEquipment.itemInOffHand.clone())
            helmetDropChance = providerEquipment.helmetDropChance
            chestplateDropChance = providerEquipment.chestplateDropChance
            leggingsDropChance = providerEquipment.leggingsDropChance
            bootsDropChance = providerEquipment.bootsDropChance
            itemInMainHandDropChance = providerEquipment.itemInMainHandDropChance
            itemInOffHandDropChance = providerEquipment.itemInOffHandDropChance
        }
    }

    private fun ItemStack.addDataTrim(armorTrim: ArmorTrim) {
        if (this.type != Material.AIR) {
            val newArmorTrim = ItemArmorTrim.itemArmorTrim(armorTrim)
            this.setData(DataComponentTypes.TRIM, newArmorTrim)
        }
    }


    private fun LivingEntity.setArmorDropChances(chance: Float) {
        this.equipment?.also {
            it.helmetDropChance = chance
            it.chestplateDropChance = chance
            it.leggingsDropChance = chance
            it.bootsDropChance = chance
        }
    }

    private fun LivingEntity.setNewArmor(list: List<ItemStack>) {
        this.equipment?.also {
            it.setHelmet(list[0])
            it.setChestplate(list[1])
            it.setLeggings(list[2])
            it.setBoots(list[3])
        }
    }

    private fun getArmorItems(entity: LivingEntity): MutableList<ItemStack>? {
        val equipment = entity.equipment ?: return null
        val armorContents = mutableListOf(
            equipment.helmet,
            equipment.chestplate,
            equipment.leggings,
            equipment.boots,
        )
        return armorContents
    }

}

internal fun armoredDefinition(entity: EntityNode, preset: () -> EquipmentRandomBuilder) = MobDefinition(
    entity = entity.copy(afterGear = { mob, name ->
        MobEquipment.applyArmoredTraits(mob)
        entity.afterGear(mob, name)
    }),
    gear = gearNode { mob, _ ->
        MobEquipment.equipArmored(mob, preset(), enchantWeapon = true, replaceOldWeapon = true)
    },
)

internal fun shinyDefinition(entity: EntityNode, preset: () -> EquipmentRandomBuilder) = MobDefinition(
    entity = entity.copy(afterGear = { mob, name ->
        MobEquipment.applyShinyTraits(mob, name)
        entity.afterGear(mob, name)
    }),
    gear = GearNode { mob, _ -> MobEquipment.equipShiny(mob, preset(), replaceOldWeapon = true) },
)
