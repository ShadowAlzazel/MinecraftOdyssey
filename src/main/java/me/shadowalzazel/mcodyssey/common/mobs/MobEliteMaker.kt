package me.shadowalzazel.mcodyssey.common.mobs

import io.papermc.paper.datacomponent.DataComponentTypes
import io.papermc.paper.datacomponent.item.ItemArmorTrim
import io.papermc.paper.registry.RegistryKey
import me.shadowalzazel.mcodyssey.Odyssey
import me.shadowalzazel.mcodyssey.common.enchantments.OdysseyEnchantments
import me.shadowalzazel.mcodyssey.common.items.ToolMaterial
import me.shadowalzazel.mcodyssey.common.items.ToolType
import me.shadowalzazel.mcodyssey.util.EquipmentGenerator
import me.shadowalzazel.mcodyssey.util.EquipmentRandomBuilder
import me.shadowalzazel.mcodyssey.util.constants.AttributeTags
import me.shadowalzazel.mcodyssey.util.constants.CustomColors
import me.shadowalzazel.mcodyssey.util.constants.EliteMobsData
import me.shadowalzazel.mcodyssey.util.constants.EntityTags
import me.shadowalzazel.mcodyssey.util.constants.ItemDataTags
import net.kyori.adventure.text.Component
import net.kyori.adventure.text.format.TextColor
import org.bukkit.Material
import org.bukkit.entity.Creeper
import org.bukkit.entity.Entity
import org.bukkit.entity.LivingEntity
import org.bukkit.entity.PigZombie
import org.bukkit.entity.Skeleton
import org.bukkit.entity.Zombie
import org.bukkit.event.entity.CreatureSpawnEvent
import org.bukkit.event.entity.EntityRegainHealthEvent
import org.bukkit.inventory.ItemStack
import org.bukkit.inventory.meta.trim.ArmorTrim
import java.util.Random
import kotlin.collections.forEach
import kotlin.math.absoluteValue

@Suppress("UnstableApiUsage")
interface MobEliteMaker : EquipmentGenerator {

    fun getDistanceDifficulty(entity: Entity): Double {
        val distanceScale = 3000.0
        val distanceFromZero = entity.location.clone().let {
            it.toBlockLocation()
            it.y = 0.0
            it.distance(it.clone().zero()).absoluteValue
        }
        return (distanceFromZero - (distanceScale / 2)).coerceAtLeast(0.0) / distanceScale
    }


    fun mobEliteHandler(event: CreatureSpawnEvent) {
        val mob = event.entity
        if (mob is Creeper) return
        if (mob.scoreboardTags.contains(EntityTags.SPAWN_HANDLED)) return
        val inEdge = mob.location.world == Odyssey.Companion.instance.edge
        val roll = (0..1000).random()
        val difficulty = getDistanceDifficulty(mob)

        val elitePreferenceBonus = if (mob is Zombie && mob !is PigZombie || mob is Skeleton) 15 else 0
        var eliteSpawnChance = 10 + elitePreferenceBonus + (difficulty * 0.5)
        if (inEdge) eliteSpawnChance += 10
        val rolledElite = (eliteSpawnChance > roll)
        if (!rolledElite) return

        val shinyRoll = (0..100).random()
        var shinySpawnChance = 20
        if (inEdge) shinySpawnChance += 5
        val rolledShiny = (shinySpawnChance > shinyRoll)

        if (rolledShiny) {
            val materials = mutableListOf(ToolMaterial.DIAMOND)
            if (inEdge) materials.add(ToolMaterial.MITHRIL)
            if (mob.location.world.key.key == "overworld") materials.add(ToolMaterial.IRIDIUM)
            if (mob.location.world.key.key == "the_nether") materials.add(ToolMaterial.NETHERITE)
            val equipmentRandomBuilder = EquipmentRandomBuilder(
                materials,
                EliteMobsData.ALL_WEAPONS,
                EliteMobsData.ALL_PARTS,
                toStringList(materials),
                EliteMobsData.ELITE_ARMOR_TRIM_MATS,
                EliteMobsData.SHINY_ARMOR_TRIM_PATTERNS
            )
            createShinyMob(mob, equipmentRandomBuilder, true)
        }
        else {
            val materials = mutableListOf(ToolMaterial.SILVER, ToolMaterial.TITANIUM, ToolMaterial.ANODIZED_TITANIUM, ToolMaterial.IRON)
            if (mob.location.world.key.key == "overworld") materials.add(ToolMaterial.COPPER)
            if (mob.location.world.key.key == "the_nether") materials.add(ToolMaterial.GOLDEN)
            if (mob.location.world.key.key == "edge") materials.add(ToolMaterial.CRYSTAL_ALLOY)

            val equipmentRandomBuilder = EquipmentRandomBuilder(
                materials,
                EliteMobsData.ALL_WEAPONS,
                EliteMobsData.ALL_PARTS,
                toStringList(materials) + "chainmail",
                EliteMobsData.ELITE_ARMOR_TRIM_MATS,
                EliteMobsData.ELITE_ARMOR_TRIM_PATTERNS
            )

            val mobs = mutableListOf(mob)
            val name = mob.name
            val prefix = EliteMobsData.DANGER_PREFIXES.random()
            val packSize = (1..(difficulty * 0.5).toInt() + 2).random()

            repeat(packSize) {
                val newMob = mob.world.spawnEntity(
                    mob.location,
                    mob.type,
                    CreatureSpawnEvent.SpawnReason.CUSTOM) as LivingEntity
                mobs.add(newMob)
            }
            mobs.forEach {
                createArmoredMob(it, equipmentRandomBuilder, enchantWeapon = true, replaceOldWeapon = true)
                customizeName(it, "$prefix $name", CustomColors.BLUE.color)
                it.heal(30.0, EntityRegainHealthEvent.RegainReason.CUSTOM)
            }
        }

    }

    private fun customizeName(mob: LivingEntity, name: String, color: TextColor) {
        val newName = Component.text(name).color(color)
        mob.customName(newName)
        mob.isCustomNameVisible = true
    }

    fun createArmoredMob(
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
            canPickupItems = true
            isPersistent = false
            addScoreboardTag(EntityTags.SPAWN_HANDLED)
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
            val modifier = 1.0 * difficulty
            setHealthAttribute(10.0 + (2.5 * modifier), AttributeTags.ELITE_HEALTH)
            heal(10.0 + (2.5 * modifier), EntityRegainHealthEvent.RegainReason.CUSTOM)
            addArmorAttribute(2.0, AttributeTags.ELITE_ARMOR)
            addSpeedAttribute(0.01, AttributeTags.ELITE_SPEED)
        }
    }

    fun createShinyMob(
        mob: LivingEntity,
        equipmentRandomBuilder: EquipmentRandomBuilder,
        replaceOldWeapon: Boolean)
    {
        if (mob is Creeper) return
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
            isPersistent = false
            customName(mobShinyName)
            addScoreboardTag(EntityTags.SPAWN_HANDLED)
            isCustomNameVisible = true
            canPickupItems = true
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
            val modifier = 1.0 * difficulty

            addScaleAttribute(0.2)
            setHealthAttribute(30.0 + (5.0 * modifier), AttributeTags.ELITE_HEALTH)
            addArmorAttribute(2.0, AttributeTags.ELITE_ARMOR)
            addSpeedAttribute(0.015, AttributeTags.ELITE_SPEED)
            addScoreboardTag(EntityTags.ELITE_MOB)
            heal(30.0 + (5.0 * modifier), EntityRegainHealthEvent.RegainReason.CUSTOM)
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
            armorContents = providerEquipment.armorContents
            setItemInMainHand(providerEquipment.itemInMainHand)
            setItemInOffHand(providerEquipment.itemInOffHand)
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


    private fun toStringList(matList: List<ToolMaterial>): List<String> {
        return matList.map { it.nameId }
    }

}