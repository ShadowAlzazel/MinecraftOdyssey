package me.shadowalzazel.mcodyssey.common.items

import io.papermc.paper.datacomponent.DataComponentTypes
import io.papermc.paper.datacomponent.item.AttackRange
import io.papermc.paper.datacomponent.item.BlocksAttacks
import io.papermc.paper.datacomponent.item.KineticWeapon
import io.papermc.paper.datacomponent.item.PiercingWeapon
import io.papermc.paper.datacomponent.item.SwingAnimation
import io.papermc.paper.datacomponent.item.UseEffects
import io.papermc.paper.datacomponent.item.Weapon
import io.papermc.paper.datacomponent.item.blocksattacks.DamageReduction
import io.papermc.paper.registry.RegistryKey
import me.shadowalzazel.mcodyssey.common.combat.CombatStats
import me.shadowalzazel.mcodyssey.common.combat.DamageClass
import me.shadowalzazel.mcodyssey.common.combat.SwingStyle
import me.shadowalzazel.mcodyssey.common.combat.WeaponStats
import me.shadowalzazel.mcodyssey.util.AttributeManager
import me.shadowalzazel.mcodyssey.util.DataTagManager
import me.shadowalzazel.mcodyssey.util.ToolComponentHelper
import me.shadowalzazel.mcodyssey.util.constants.AttributeTags
import me.shadowalzazel.mcodyssey.util.constants.ItemDataTags
import net.kyori.adventure.text.Component
import net.kyori.adventure.text.format.TextDecoration
import org.bukkit.Material
import org.bukkit.Sound
import org.bukkit.damage.DamageType
import org.bukkit.inventory.ItemStack

@Suppress("UnstableApiUsage")
interface ToolMaker : AttributeManager, DataTagManager, ToolComponentHelper {

    fun createToolStack(material: ToolMaterial, type: ToolType, amount: Int = 1): ItemStack {
        val otherTools = listOf(ToolType.SHURIKEN)
        val minecraftItemKey = if (type in otherTools) {
            type.vanillaBase
        } else {
            "${material.vanillaBase}_${type.vanillaBase}"
        }
        val minecraftMaterial = Material.matchMaterial(minecraftItemKey) ?: return ItemStack(Material.AIR)
        val itemStack = ItemStack(minecraftMaterial, amount).apply {
            val itemName = "${material.nameId}_${type.toolName}"
            val upperName = "${material.customName} ${type.fullName}"
            val customName = Component.text(upperName).decoration(TextDecoration.ITALIC, TextDecoration.State.FALSE)
            val stats = WeaponStats.of(type)
            val damage = material.attackDamage + type.baseDamage
            val maxDurability = material.maxDurability
            var speed = type.baseSpeed
            val bonusRange = type.bonusRange
            val itemModel = createOdysseyKey(itemName)
            if (material == ToolMaterial.IRIDIUM) {
                speed *= 0.9
            }
            else if (material == ToolMaterial.TITANIUM || material == ToolMaterial.ANODIZED_TITANIUM) {
                speed *= 1.1
            }

            this.setData(DataComponentTypes.ITEM_MODEL, itemModel)
            this.setData(DataComponentTypes.CUSTOM_NAME, customName)
            this.setData(DataComponentTypes.ITEM_NAME, Component.text(itemName))
            this.setStringTag("item", itemName)
            this.setStringTag(ItemDataTags.TOOL_TYPE, type.toolName)
            this.setStringTag(ItemDataTags.MATERIAL_TYPE, material.nameId)

            // Shurikens are crafted in stacks, and an item cannot be both stackable and damageable.
            if (maxDurability != null && type != ToolType.SHURIKEN) {
                this.setData(DataComponentTypes.MAX_DAMAGE, maxDurability)
            }
            val mineableTags = getMiningTags(type.toolName)
            if (mineableTags != null) {
                val newToolComponent = newToolComponent(material.nameId, type.toolName)
                if (newToolComponent != null) {
                    this.resetData(DataComponentTypes.TOOL)
                    this.setData(DataComponentTypes.TOOL, newToolComponent)
                }
            }

            this.addAttackDamageAttribute(damage, AttributeTags.ITEM_BASE_ATTACK_DAMAGE)
            this.setNewAttackSpeedAttribute(speed)

            if (mineableTags == null) {
                if (!this.hasData(DataComponentTypes.TOOL)) {
                    val weaponData = Weapon.weapon()
                        .itemDamagePerAttack(1)

                    val disableBlockingTime = stats.shieldDisableTicks
                    if (disableBlockingTime != null) {
                        weaponData.disableBlockingForSeconds(disableBlockingTime / 20F)
                    }
                    this.setData(DataComponentTypes.WEAPON, weaponData.build())
                }
            }

            val damageType = when (stats.damageClass) {
                DamageClass.PIERCING -> DamageType.SPEAR
                DamageClass.BLUNT -> DamageType.MACE_SMASH
                else -> DamageType.PLAYER_ATTACK
            }
            this.setData(DataComponentTypes.DAMAGE_TYPE, damageType)
            if (stats.damageClass == DamageClass.PIERCING) {
                val piercingData = PiercingWeapon.piercingWeapon()
                    .dealsKnockback(true)
                    .build()
                this.setData(DataComponentTypes.PIERCING_WEAPON, piercingData)
            }

            stats.swing?.let { swing ->
                val animationType = when (swing.style) {
                    SwingStyle.STAB -> SwingAnimation.Animation.STAB
                    SwingStyle.WHACK -> SwingAnimation.Animation.WHACK
                }
                val swingAnimation = SwingAnimation.swingAnimation()
                    .type(animationType)
                    .duration(swing.ticks)
                    .build()
                this.setData(DataComponentTypes.ATTACK_ANIMATION, swingAnimation)
                this.setData(DataComponentTypes.INTERACT_ANIMATION, swingAnimation)
            }

            if (bonusRange != null) {
                this.addEntityRangeAttribute(bonusRange, AttributeTags.ITEM_BASE_ENTITY_RANGE)
                val trueRange = (CombatStats.BASE_ATTACK_RANGE + bonusRange).toFloat()
                val attackRange = AttackRange.attackRange()
                    .hitboxMargin(stats.hitboxAssist)
                    .minReach(0.0F)
                    .maxReach(trueRange)
                    .mobFactor(0.85F)
                    .build()
                this.setData(DataComponentTypes.ATTACK_RANGE, attackRange)
            }

            if (type.vanillaBase == "spear" && type != ToolType.SPEAR) {
                this.unsetData(DataComponentTypes.KINETIC_WEAPON)
            }

            if (stats.canCharge) {
                this.unsetData(DataComponentTypes.KINETIC_WEAPON)
                val kineticWeapon = KineticWeapon.kineticWeapon()
                    .delayTicks(10)
                    .damageConditions(
                        KineticWeapon.condition(
                            100,
                            0.0F,
                            0.0F
                        )
                    )
                    .knockbackConditions(
                        KineticWeapon.condition(
                            60,
                            0.0F,
                            0.0F
                        )
                    )
                if (type == ToolType.PIKE) {
                    kineticWeapon.damageMultiplier(1.5F)
                }

                this.setData(DataComponentTypes.KINETIC_WEAPON, kineticWeapon.build())
            }

            if (stats.canParry) {
                val damageReductions = DamageReduction.damageReduction()
                    .base(0.0F)
                    .factor(CombatStats.PARRY_REDUCTION)
                    .type(getTagFromRegistry(
                        RegistryKey.DAMAGE_TYPE,
                        "can_be_parried",
                        "odyssey")
                    )
                    .build()
                val blockingAttacks = BlocksAttacks.blocksAttacks()
                    .disableCooldownScale(1F)
                    .damageReductions(listOf(damageReductions))
                    .blockSound(Sound.BLOCK_ANVIL_PLACE)
                    .build()
                this.setData(DataComponentTypes.BLOCKS_ATTACKS, blockingAttacks)
            }

            stats.minimumCharge?.let { minCharge ->
                this.setData(DataComponentTypes.MINIMUM_ATTACK_CHARGE, minCharge.toFloat())
            }

            if (type.toolName == "battlesaw") {
                this.unsetData(DataComponentTypes.KINETIC_WEAPON)
                val kineticWeapon = KineticWeapon.kineticWeapon()
                    .delayTicks(16)
                    .damageConditions(
                        KineticWeapon.condition(
                            200,
                            0.0F,
                            0.0F
                        )
                    )
                    .knockbackConditions(
                        KineticWeapon.condition(
                            60,
                            0.0F,
                            0.0F
                        )
                    )
                    .build()
                this.setData(DataComponentTypes.KINETIC_WEAPON, kineticWeapon)
                val useEffects = UseEffects.useEffects()
                    .canSprint(true)
                    .speedMultiplier(0.6F)
                    .build()
                this.setData(DataComponentTypes.USE_EFFECTS, useEffects)
            }
        }
        return itemStack
    }

}