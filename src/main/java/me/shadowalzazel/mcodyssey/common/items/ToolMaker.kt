package me.shadowalzazel.mcodyssey.common.items

import io.papermc.paper.datacomponent.DataComponentBuilder
import io.papermc.paper.datacomponent.DataComponentTypes
import io.papermc.paper.datacomponent.item.AttackRange
import io.papermc.paper.datacomponent.item.BlocksAttacks
import io.papermc.paper.datacomponent.item.Consumable
import io.papermc.paper.datacomponent.item.KineticWeapon
import io.papermc.paper.datacomponent.item.PiercingWeapon
import io.papermc.paper.datacomponent.item.SwingAnimation
import io.papermc.paper.datacomponent.item.UseEffects
import io.papermc.paper.datacomponent.item.Weapon
import io.papermc.paper.datacomponent.item.blocksattacks.DamageReduction
import io.papermc.paper.datacomponent.item.consumable.ItemUseAnimation
import io.papermc.paper.registry.RegistryKey
import io.papermc.paper.registry.TypedKey
import io.papermc.paper.registry.keys.DamageTypeKeys
import io.papermc.paper.registry.set.RegistryKeySet
import io.papermc.paper.registry.set.RegistrySet
import me.shadowalzazel.mcodyssey.util.AttributeManager
import me.shadowalzazel.mcodyssey.util.DataTagManager
import me.shadowalzazel.mcodyssey.util.ToolComponentHelper
import me.shadowalzazel.mcodyssey.util.constants.AttributeTags
import me.shadowalzazel.mcodyssey.util.constants.ItemDataTags
import me.shadowalzazel.mcodyssey.util.constants.WeaponMaps
import net.kyori.adventure.key.Namespaced
import net.kyori.adventure.sound.Sound
import net.kyori.adventure.text.Component
import net.kyori.adventure.text.format.TextDecoration
import net.minecraft.sounds.SoundEvent
import org.bukkit.Material
import org.bukkit.NamespacedKey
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

            if (maxDurability != null) this.setData(DataComponentTypes.MAX_DAMAGE, maxDurability)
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

                    val disableBlockingTime = WeaponMaps.DISABLE_SHIELDS[type.toolName]
                    if (disableBlockingTime != null) {
                        weaponData.disableBlockingForSeconds(disableBlockingTime / 20F)
                    }
                    this.setData(DataComponentTypes.WEAPON, weaponData.build())
                }
            }

            val defaultDamageType = DamageType.PLAYER_ATTACK
            if (type.toolName in WeaponMaps.PIERCING_WEAPONS) {
                val piercingDamageType = DamageType.SPEAR
                this.setData(DataComponentTypes.DAMAGE_TYPE, piercingDamageType)
                val piercingData = PiercingWeapon.piercingWeapon()
                    .dealsKnockback(true)
                    .build()
                this.setData(DataComponentTypes.PIERCING_WEAPON, piercingData)
            }
            else if (type.toolName in WeaponMaps.SLASHING_WEAPONS) {
                val slashingDamageType = DamageType.PLAYER_ATTACK
                this.setData(DataComponentTypes.DAMAGE_TYPE, slashingDamageType)
            }
            else if (type.toolName in WeaponMaps.BLUNT_WEAPONS) {
                val bluntDamageType = DamageType.MACE_SMASH
                this.setData(DataComponentTypes.DAMAGE_TYPE, bluntDamageType)
            } else {
                this.setData(DataComponentTypes.DAMAGE_TYPE, defaultDamageType)
            }

            if (type.hasSwingAnimation()) {
                var animationDuration = 12
                var animationType = SwingAnimation.Animation.WHACK
                if (WeaponMaps.STAB_ANIMATION.contains(type.toolName)) {
                    animationType = SwingAnimation.Animation.STAB
                    animationDuration = WeaponMaps.STAB_ANIMATION[type.toolName]!!
                } else if (WeaponMaps.WHACK_ANIMATION.contains(type.toolName)) {
                    animationDuration = WeaponMaps.WHACK_ANIMATION[type.toolName]!!
                }
                val swingAnimation = SwingAnimation.swingAnimation()
                    .type(animationType)
                    .duration(animationDuration)
                    .build()
                this.setData(DataComponentTypes.ATTACK_ANIMATION, swingAnimation)
                this.setData(DataComponentTypes.INTERACT_ANIMATION, swingAnimation)
            }

            if (bonusRange != null) {
                this.addEntityRangeAttribute(bonusRange, AttributeTags.ITEM_BASE_ENTITY_RANGE)
                val trueRange = (3.0 + bonusRange).toFloat()
                val hitboxAssist = WeaponMaps.HITBOX_ASSIST[type.toolName] ?: 0.3F
                val attackRange = AttackRange.attackRange()
                    .hitboxMargin(hitboxAssist)
                    .minReach(0.0F)
                    .maxReach(trueRange)
                    .mobFactor(0.85F)
                    .build()
                this.setData(DataComponentTypes.ATTACK_RANGE, attackRange)
            }

            if (type.vanillaBase == "spear" && type != ToolType.SPEAR) {
                this.unsetData(DataComponentTypes.KINETIC_WEAPON)
            }

            if (type.canKineticCharge()) {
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

            if (type.canParry()) {
                val damageReductions = DamageReduction.damageReduction()
                    .base(0.0F)
                    .factor(0.5F)
                    .type(getTagFromRegistry(
                        RegistryKey.DAMAGE_TYPE,
                        "can_be_parried",
                        "odyssey")
                    )
                    .build()
                val blockingAttacks = BlocksAttacks.blocksAttacks()
                    .disableCooldownScale(1F)
                    .damageReductions(listOf(damageReductions))
                    .blockSound(NamespacedKey.minecraft("block.anvil.place"))
                    .build()
                this.setData(DataComponentTypes.BLOCKS_ATTACKS, blockingAttacks)
            }

            if (WeaponMaps.MINIMUM_CHARGE.containsKey(type.toolName)) {
                val minCharge = WeaponMaps.MINIMUM_CHARGE[type.toolName]!!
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