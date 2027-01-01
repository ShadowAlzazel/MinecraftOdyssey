package me.shadowalzazel.mcodyssey.common.mobs

import me.shadowalzazel.mcodyssey.Odyssey
import me.shadowalzazel.mcodyssey.common.boss.BossManager
import me.shadowalzazel.mcodyssey.common.enchantments.registry.OdysseyEnchantments
import me.shadowalzazel.mcodyssey.common.items.ToolMaterial
import me.shadowalzazel.mcodyssey.common.items.ToolType
import me.shadowalzazel.mcodyssey.util.EquipmentGenerator
import me.shadowalzazel.mcodyssey.util.constants.AttributeTags
import me.shadowalzazel.mcodyssey.util.constants.EliteMobsData
import me.shadowalzazel.mcodyssey.util.constants.EntityTags
import net.kyori.adventure.text.Component
import org.bukkit.Material
import org.bukkit.enchantments.Enchantment
import org.bukkit.inventory.ItemStack
import org.bukkit.entity.*
import java.util.Random

internal object MobArchetypes : EquipmentGenerator {

    val BOSS_HOG_RIDER = MobArchetype(
        id = "hog_rider",
        predicate = { type, tags -> type == EntityType.PIGLIN_BRUTE && "odyssey.hog_rider" in tags },
        definition = MobDefinition(EntityNode(finish = { mob ->
            BossManager.summon(Odyssey.instance, "hog_rider", mob.location)
        })),
    )

    val TRIAL_ELITE_SHINY = MobArchetype(
        id = "trial_elite_shiny",
        predicate = hasTag(EntityTags.TRIAL_ELITE),
        definition = shinyDefinition(
            entity = EntityNode(stats = statProfile {
                attack(4.0, AttributeTags.MOB_ATTACK_DAMAGE)
                step(1.5, AttributeTags.MOB_STEP_HEIGHT)
            }),
            preset = EquipmentPresets::shadowElite,
        ),
    )

    val GIANT = MobArchetype(
        id = "giant",
        predicate = hasTag(EntityTags.GIANT),
        definition = MobDefinition(EntityNode(stats = statProfile {
            health(62.0, AttributeTags.MOB_HEALTH)
            reach(1.5, AttributeTags.MOB_REACH)
            attack(14.0, AttributeTags.MOB_ATTACK_DAMAGE)
            scale(2.0, AttributeTags.MOB_SCALE)
        })),
    )

    val GIANT_SPIDER = GIANT.onlyIf(isA<Spider>()).copy(id = "giant_spider")

    val VANGUARD = MobArchetype(
        id = "vanguard",
        predicate = hasTag(EntityTags.VANGUARD),
        definition = MobDefinition(
            entity = EntityNode(afterGear = { mob, _ -> MobEquipment.applyArmoredTraits(mob) }, stats = statProfile {
                health(30.0, AttributeTags.MOB_HEALTH)
                attack(3.0, AttributeTags.MOB_ATTACK_DAMAGE)
                scale(0.1, AttributeTags.MOB_SCALE)
                step(1.5, AttributeTags.MOB_STEP_HEIGHT)
            }),
            gear = gearNode(WeaponNode(::buildVanguardWeapon)) { mob, weapon ->
                mob.equipment?.also {
                    it.setItemInOffHand(ItemStack(Material.SHIELD))
                    it.setItemInMainHand(weapon)
                    it.itemInMainHandDropChance = 0.03F
                }
                MobEquipment.equipArmored(mob, EquipmentPresets.vanguard(), enchantWeapon = true, replaceOldWeapon = false)
            },
        ),
    )

    private val prepareArmedMob: (LivingEntity) -> Unit = { mob ->
        mob.canPickupItems = true
        mob.clearActiveItem()
    }

    val SAVAGE = MobArchetype(
        id = "savage",
        predicate = hasTag(EntityTags.SAVAGE),
        definition = MobDefinition(
            entity = EntityNode(prepare = prepareArmedMob, stats = statProfile { health(50.0, AttributeTags.MOB_HEALTH) }),
            gear = gearNode(WeaponNode(::buildSavageWeapon)) { mob, weapon ->
                mob.equipment?.also {
                    it.setItemInMainHand(weapon)
                    it.setItemInOffHand(requireNotNull(weapon).clone())
                }
            },
        ),
    )

    val RUINED = armedMob("ruined", EntityTags.RUINED, 50.0, ::buildRuinedWeapon)
    val PREACHER = armedMob("preacher", EntityTags.PREACHER, 130.0, ::buildPreacherWeapon)

    private fun armedMob(id: String, tag: String, health: Double, weapon: () -> ItemStack) =
        MobArchetype(
            id = id,
            predicate = hasTag(tag),
            definition = MobDefinition(
                entity = EntityNode(prepare = prepareArmedMob, stats = statProfile {
                    health(health, AttributeTags.MOB_HEALTH)
                }),
                gear = gearNode(WeaponNode(weapon)) { mob, item -> mob.equipment?.setItemInMainHand(item) },
            ),
        )

    val SHADOW_BASIC = MobArchetype(
        id = "shadow_basic",
        predicate = { _, tags -> tags.isEmpty() },
        definition = armoredDefinition(
            entity = EntityNode(stats = statProfile {
                attack(4.0, AttributeTags.MOB_ATTACK_DAMAGE)
                health(10.0, AttributeTags.MOB_HEALTH)
                armor(2.0, AttributeTags.MOB_ARMOR)
                step(0.5, AttributeTags.MOB_STEP_HEIGHT)
            }),
            preset = EquipmentPresets::shadowBasic,
        ),
    )

    val TERMINAL_GRID_BASIC = MobArchetype(
        id = "terminal_grid_basic",
        predicate = { _, _ -> true },
        definition = armoredDefinition(
            entity = EntityNode(stats = statProfile {
                attack(1.0, AttributeTags.MOB_ATTACK_DAMAGE)
                health(10.0, AttributeTags.MOB_HEALTH)
            }),
            preset = EquipmentPresets::terminalGrid,
        ),
    )

    val HYPERCUBIC_GUARD = MobArchetype(
        id = "hypercubic_guard",
        predicate = isA<Skeleton>(),
        definition = armoredDefinition(
            entity = EntityNode(stats = statProfile {
                attack(1.0, AttributeTags.MOB_ATTACK_DAMAGE)
                health(10.0, AttributeTags.MOB_HEALTH)
            }),
            preset = EquipmentPresets::hypercubicGuard,
        ),
    )

    val SUNKEN_GUARD = MobArchetype(
        id = "sunken_guard",
        predicate = { type, _ -> type == EntityType.SKELETON || type == EntityType.WITHER_SKELETON },
        definition = armoredDefinition(
            entity = EntityNode(stats = statProfile {
                attack(3.0, AttributeTags.MOB_ATTACK_DAMAGE)
                health(20.0, AttributeTags.MOB_HEALTH)
                armor(2.0, AttributeTags.MOB_ARMOR)
            }),
            preset = EquipmentPresets::sunkenGuard,
        ),
    )

    val GILDED_MARAUDER = MobArchetype(
        id = "gilded_marauder",
        predicate = { type, tags -> type == EntityType.PIGLIN_BRUTE && "odyssey.hog_rider" !in tags },
        definition = armoredDefinition(
            entity = EntityNode(stats = statProfile {
                health(20.0, AttributeTags.MOB_HEALTH)
                armor(2.0, AttributeTags.MOB_ARMOR)
            }),
            preset = EquipmentPresets::gildedMarauder,
        ),
    )

    fun creaking(health: Double, attack: Double, speed: Double? = null) = MobArchetype(
        id = "creaking",
        predicate = isA<Creaking>(),
        definition = MobDefinition(EntityNode(stats = statProfile {
            health(health, AttributeTags.MOB_HEALTH)
            attack(attack, AttributeTags.MOB_ATTACK_DAMAGE)
            speed?.let { speed(it, AttributeTags.MOB_MOVEMENT_SPEED) }
        })),
    )

    internal fun buildVanguardWeapon(): ItemStack {
        val weapon = generateCompositeWeapon(
            listOf(ToolType.POLEAXE, ToolType.HALBERD), listOf(ToolMaterial.IRON), EliteMobsData.ALL_PARTS,
        )

        val rolled = ItemStack(Material.GOLDEN_SWORD).enchantWithLevels(30, false, Random()).enchantments

        return weapon.apply {
            addUnsafeEnchantment(Enchantment.BREACH, 4)
            addUnsafeEnchantment(Enchantment.KNOCKBACK, 3)
            rolled.filterKeys { it.canEnchantItem(this) }
                .forEach { (enchant, level) -> addEnchantment(enchant, level) }
            updateToolTip()
        }
    }

    internal fun buildSavageWeapon(): ItemStack {
        return createToolStack(ToolMaterial.COPPER, ToolType.DAGGER).apply {
            addUnsafeEnchantment(OdysseyEnchantments.HEMORRHAGE, 4)
            itemMeta.displayName(Component.text("Brutal Dagger"))
        }
    }

    internal fun buildSavageKnightWeapon(): ItemStack {
        return generateCompositeWeapon(
            listOf(ToolType.LONGAXE), listOf(ToolMaterial.COPPER), EliteMobsData.ALL_PARTS,
        ).apply {
            addUnsafeEnchantment(OdysseyEnchantments.HEMORRHAGE, 4)
            itemMeta.displayName(Component.text("Brutal Longaxe"))
        }
    }

    internal fun buildRuinedWeapon(): ItemStack {
        return createToolStack(ToolMaterial.DIAMOND, ToolType.CLAYMORE).apply {
            addUnsafeEnchantment(OdysseyEnchantments.INVOCATIVE, 3)
            itemMeta.displayName(Component.text("Maligned Claymore"))
        }
    }

    internal fun buildPreacherWeapon(): ItemStack {
        return createToolStack(ToolMaterial.NETHERITE, ToolType.CLAYMORE)
    }

}
