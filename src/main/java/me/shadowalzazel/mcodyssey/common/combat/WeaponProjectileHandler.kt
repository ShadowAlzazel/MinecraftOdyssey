package me.shadowalzazel.mcodyssey.common.combat

import io.papermc.paper.datacomponent.DataComponentTypes
import io.papermc.paper.datacomponent.item.ChargedProjectiles
import io.papermc.paper.event.entity.EntityLoadCrossbowEvent
import me.shadowalzazel.mcodyssey.Odyssey
import me.shadowalzazel.mcodyssey.util.VectorParticles
import me.shadowalzazel.mcodyssey.common.tasks.weapon_tasks.LoadAutoCrossbow
import me.shadowalzazel.mcodyssey.util.DataTagManager
import me.shadowalzazel.mcodyssey.common.enchantments.registry.EnchantmentManager
import me.shadowalzazel.mcodyssey.common.tasks.weapon_tasks.LoadCompactCrossbow
import me.shadowalzazel.mcodyssey.common.tasks.weapon_tasks.LoadCrossbolter
import me.shadowalzazel.mcodyssey.util.constants.EntityTags
import me.shadowalzazel.mcodyssey.util.constants.ItemDataTags
import org.bukkit.Material
import org.bukkit.Particle
import org.bukkit.Sound
import org.bukkit.SoundCategory
import org.bukkit.attribute.Attribute
import org.bukkit.enchantments.Enchantment
import org.bukkit.entity.*
import org.bukkit.event.entity.EntityShootBowEvent
import org.bukkit.event.entity.ProjectileHitEvent
import org.bukkit.inventory.EquipmentSlot
import org.bukkit.inventory.ItemStack
import org.bukkit.potion.PotionEffect
import org.bukkit.potion.PotionEffectType

@Suppress("UnstableApiUsage")
interface WeaponProjectileHandler : DataTagManager, EnchantmentManager, AttackHelper, VectorParticles {
    fun explosiveArrowShootHandler(event: EntityShootBowEvent) {
        event.projectile.also {
            it.addScoreboardTag(EntityTags.EXPLOSIVE_ARROW)
        }
    }

    fun explosiveArrowHitHandler(event: ProjectileHitEvent) {
        val projectile = event.entity
        val location = projectile.location
        explosionHandler(location.getNearbyLivingEntities(3.0), location, 3.0)
    }

    fun dynamiteHitHandler(event: ProjectileHitEvent) {
        val projectile = event.entity
        val location = projectile.location
        explosionHandler(location.getNearbyLivingEntities(3.0), location, 3.0)
    }

    fun autoCrossbowShooting(event: EntityShootBowEvent) {
        val crossbow = event.bow ?: return
        val offhand = event.entity.equipment?.itemInOffHand ?: return
        val itemConsumed = event.consumable ?: return
        val matchingAmmo = offhand.type == itemConsumed.type
        if (!matchingAmmo) return
        if (crossbow.hasTag(ItemDataTags.AUTO_LOADER_LOADING)) return
        val loadedItems = mutableListOf<ItemStack>()
        loadedItems.add(itemConsumed.clone())
        if (crossbow.hasEnchantment(Enchantment.MULTISHOT)) {
            loadedItems.add(itemConsumed.clone())
            loadedItems.add(itemConsumed.clone())
        }
        offhand.subtract(1)
        val task = LoadAutoCrossbow(event.entity, crossbow, loadedItems)
        task.runTaskLater(Odyssey.instance, 1)
    }

    fun crossbolterShooting(event: EntityShootBowEvent) {
        val crossbow = event.bow ?: return
        if (crossbow.type != Material.CROSSBOW) return
        val ammo = event.consumable ?: return
        val ammoCounter = crossbow.getIntTag(ItemDataTags.AMMO_COUNT) ?: return
        if (ammoCounter <= 1) {
            crossbow.removeTag(ItemDataTags.AMMO_COUNT)
        } else {
            crossbow.setIntTag(ItemDataTags.AMMO_COUNT, ammoCounter - 1)
        }
        if (!crossbow.hasTag(ItemDataTags.IS_LOADING_AMMO)) {
            val loadedItems = mutableListOf(ammo.clone())
            crossbow.addTag(ItemDataTags.IS_LOADING_AMMO)
            val task = LoadCrossbolter(event.entity, crossbow, loadedItems)
            task.runTaskLater(Odyssey.instance, 8)
        }
    }

    fun crossbolterLoading(event: EntityLoadCrossbowEvent) {
        if (event.crossbow.hasTag(ItemDataTags.AMMO_COUNT)) return
        val crossbow = event.crossbow
        if (crossbow.hasTag(ItemDataTags.IS_LOADING_AMMO)) return
        if (crossbow == event.entity.equipment?.itemInOffHand) return
        val offhand = event.entity.equipment?.itemInOffHand ?: return
        val ammoCount = minOf(offhand.amount, 7)
        offhand.subtract(ammoCount - 1)
        crossbow.setIntTag(ItemDataTags.AMMO_COUNT, ammoCount)
    }

    private fun isUndeadType(entity: LivingEntity): Boolean {
        val undead = setOf(
            EntityType.ZOMBIE, EntityType.ZOMBIE_VILLAGER, EntityType.HUSK, EntityType.DROWNED,
            EntityType.ZOMBIFIED_PIGLIN, EntityType.SKELETON, EntityType.STRAY, EntityType.WITHER_SKELETON,
            EntityType.BOGGED, EntityType.SKELETON_HORSE, EntityType.ZOMBIE_HORSE, EntityType.ZOGLIN,
            EntityType.WITHER, EntityType.PHANTOM
        )
        return entity.type in undead
    }

    private fun applyPotionEffects(entity: LivingEntity, effects: List<PotionEffect>, shooter: LivingEntity?) {
        for (effect in effects) {
            when (effect.type) {
                PotionEffectType.INSTANT_HEALTH, PotionEffectType.INSTANT_DAMAGE ->
                    applyInstantEffect(entity, effect, shooter)
                else -> entity.addPotionEffect(effect)
            }
        }
    }

    private fun applyInstantEffect(entity: LivingEntity, effect: PotionEffect, shooter: LivingEntity?) {
        val isHealPotion = effect.type == PotionEffectType.INSTANT_HEALTH
        val heals = if (isUndeadType(entity)) {
            !isHealPotion
        } else {
            isHealPotion
        }
        if (heals) {
            val amount = (4 shl effect.amplifier).toDouble()
            val maxHealth = entity.getAttribute(Attribute.MAX_HEALTH)?.value ?: 20.0
            entity.health = (entity.health + amount).coerceAtMost(maxHealth)
        } else {
            val amount = (6 shl effect.amplifier).toDouble()
            if (shooter != null) entity.damage(amount, shooter) else entity.damage(amount)
        }
    }


    fun alchemicalWeaponShooting(event: EntityShootBowEvent, weaponType: String) {
        val crossbow = event.bow ?: return
        if (crossbow.type != Material.CROSSBOW) return
        if (!crossbow.hasTag(ItemDataTags.HAS_POTION_LOADED)) return
        val potionContents = crossbow.getData(DataComponentTypes.POTION_CONTENTS) ?: return
        val chargedProjectiles = crossbow.getData(DataComponentTypes.CHARGED_PROJECTILES) ?: return

        val shooter = event.entity
        val projectile = event.projectile
        var lastShot = false
        var hasAmmo = true
        val multiCounter = crossbow.getIntTag(ItemDataTags.MULTISHOT_TRACKER) ?: 1
        val potionAmmoCount = crossbow.getIntTag(ItemDataTags.POTION_AMMO_AMOUNT) ?: 1
        when(weaponType) {
            "alchemical_driver" -> {
                var thrownPotion: ThrownPotion? = null
                if (multiCounter >= 1) {
                    val potionItem = if (chargedProjectiles.projectiles().isNotEmpty()) chargedProjectiles.projectiles().first() else {
                        val potionType = crossbow.getStringTag(ItemDataTags.LOADED_POTION_TYPE) ?: "splash_potion"
                        val potionMaterial = if (potionType == "lingering_potion") Material.LINGERING_POTION else Material.SPLASH_POTION
                        ItemStack(potionMaterial, 1)
                    }
                    potionItem.setData(DataComponentTypes.POTION_CONTENTS, potionContents)
                    thrownPotion = (shooter.world.spawnEntity(projectile.location, EntityType.SPLASH_POTION) as ThrownPotion).also {
                        it.item = potionItem
                        it.velocity = projectile.velocity.clone().multiply(0.6)
                        it.shooter = shooter
                    }
                    crossbow.setIntTag(ItemDataTags.MULTISHOT_TRACKER, multiCounter - 1)
                    if (multiCounter - 1 <= 0) {
                        lastShot = true
                        hasAmmo = false
                        crossbow.removeTag(ItemDataTags.LOADED_POTION_TYPE)
                    }
                }
                if (thrownPotion != null) {
                    event.projectile = thrownPotion
                }
            }
            "alchemical_diffuser" -> {
                val rads = (45 * Math.PI) / 180
                val entitiesInCone = getEntitiesInArc(shooter, rads, 6.5)
                val effects = potionContents.customEffects() + (potionContents.potion()?.potionEffects ?: mutableListOf())
                if (effects.isEmpty()) return
                val particle = Particle.ENTITY_EFFECT
                val color = potionContents.customColor() ?: effects.first().type.color
                spawnConeParticles(particle, shooter.location, 280, 45.0, 6.0, color)
                for (entity in entitiesInCone) {
                    applyPotionEffects(entity, effects, shooter)
                    val location = entity.location
                    location.world.spawnParticle(particle, location, 15, 0.03, 0.1, 0.03, color)
                    location.world.spawnParticle(particle, location, 5, 0.08, 0.15, 0.08, color)
                }
                crossbow.setIntTag(ItemDataTags.MULTISHOT_TRACKER, multiCounter - 1)
                if (multiCounter - 1 <= 0) lastShot = true
                crossbow.setIntTag(ItemDataTags.POTION_AMMO_AMOUNT, potionAmmoCount - 1)
                if (potionAmmoCount - 1 <= 0) hasAmmo = false
                shooter.world.playSound(shooter.location, Sound.ITEM_GLOW_INK_SAC_USE, SoundCategory.MASTER, 2.3F, 1.3F)
                event.projectile.remove()
            }
            "alchemical_bolter" -> {
                if (projectile is Arrow) {
                    projectile.clearCustomEffects()
                    val effects = potionContents.customEffects() + (potionContents.potion()?.potionEffects ?: mutableListOf())
                    for (effect in effects) {
                        projectile.addCustomEffect(effect, true)
                    }
                    crossbow.setIntTag(ItemDataTags.POTION_AMMO_AMOUNT, potionAmmoCount - 1)
                    if (potionAmmoCount - 1 <= 0) hasAmmo = false
                }
                crossbow.setIntTag(ItemDataTags.MULTISHOT_TRACKER, multiCounter - 1)
                if (multiCounter - 1 <= 0) lastShot = true
            }
        }
        if (lastShot) {
            crossbow.resetData(DataComponentTypes.CHARGED_PROJECTILES)
        }
        if (!hasAmmo) {
            crossbow.removeTag(ItemDataTags.HAS_POTION_LOADED)
            crossbow.resetData(DataComponentTypes.POTION_CONTENTS)
        }
    }

    fun alchemicalWeaponLoading(loader: LivingEntity, crossbow: ItemStack, weaponType: String): Boolean {
        val offhandIsPotion = loader.equipment!!.itemInOffHand.type in listOf(
            Material.SPLASH_POTION, Material.LINGERING_POTION)
        val offhandIsAmmo = loader.equipment!!.itemInOffHand.type == Material.POTION
        if (!offhandIsPotion && !offhandIsAmmo) {
            return false
        }
        val potionOffHand = loader.equipment!!.itemInOffHand
        val potionContents = potionOffHand.getData(DataComponentTypes.POTION_CONTENTS) ?: return false
        if (crossbow.hasTag(ItemDataTags.HAS_POTION_LOADED)) return false
        val multiCounter = if (crossbow.itemMeta.hasEnchant(Enchantment.MULTISHOT)) 3 else 1
        val chargedProjectiles = ChargedProjectiles.chargedProjectiles(listOf(potionOffHand.clone()))
        crossbow.setData(DataComponentTypes.POTION_CONTENTS, potionContents)
        crossbow.setData(DataComponentTypes.CHARGED_PROJECTILES, chargedProjectiles)
        crossbow.addTag(ItemDataTags.HAS_POTION_LOADED)
        when(weaponType) {
            "alchemical_driver" -> {
                crossbow.setIntTag(ItemDataTags.MULTISHOT_TRACKER, multiCounter)
                val potionType = if (potionOffHand.type == Material.LINGERING_POTION) "lingering_potion" else "splash_potion"
                crossbow.setStringTag(ItemDataTags.LOADED_POTION_TYPE, potionType)
            }
            "alchemical_diffuser" -> {
                crossbow.setIntTag(ItemDataTags.MULTISHOT_TRACKER, multiCounter)
                crossbow.setIntTag(ItemDataTags.POTION_AMMO_AMOUNT, 4)
            }
            "alchemical_bolter" -> {
                crossbow.setIntTag(ItemDataTags.MULTISHOT_TRACKER, multiCounter)
                crossbow.setIntTag(ItemDataTags.POTION_AMMO_AMOUNT, 16)
            }
        }
        loader.world.playSound(loader.location, Sound.ITEM_BOTTLE_FILL_DRAGONBREATH, SoundCategory.MASTER, 1.8F, 1.3F)
        loader.equipment!!.itemInOffHand.subtract()
        return false
    }

    fun compactCrossbowLoading(event: EntityLoadCrossbowEvent) {
        val player = event.entity
        if (player !is Player) return
        if (player.inventory.itemInMainHand.type != Material.CROSSBOW) return
        if (player.inventory.itemInOffHand.type != Material.CROSSBOW) return
        if (player.inventory.itemInMainHand.getItemNameFromData() != "compact_crossbow") return
        if (player.inventory.itemInOffHand.getItemNameFromData() != "compact_crossbow") return
        val handToLoad = if (event.hand == EquipmentSlot.HAND) EquipmentSlot.OFF_HAND else EquipmentSlot.HAND
        LoadCompactCrossbow(player, handToLoad).runTask(Odyssey.instance)
    }

    fun tinkeredMusketLoading(event: EntityLoadCrossbowEvent) {
        val player = event.entity
        if (player !is Player) return
        if (player.inventory.itemInMainHand.type != Material.CROSSBOW) return
        if (player.inventory.itemInMainHand.getItemNameFromData() != "tinkered_musket") return
        if (player.inventory.itemInOffHand.getItemNameFromData() == "tinkered_musket") {
            event.isCancelled =true
            return
        }
        val musket = event.crossbow
        val offhand = player.inventory.itemInOffHand
        if (musket.hasTag(ItemDataTags.MUSKET_LOADED_STAGE_2)) {
            event.isCancelled = true
            return
        }
        if (!musket.hasTag(ItemDataTags.MUSKET_LOADED_STAGE_1)) {
            if (offhand.type != Material.GUNPOWDER) {
                event.isCancelled = true
            } else {
                musket.addTag(ItemDataTags.MUSKET_LOADED_STAGE_1)
                offhand.subtract()
                event.isCancelled = true
            }
            return
        }
        if (musket.hasTag(ItemDataTags.MUSKET_LOADED_STAGE_1)) {
            if (offhand.type != Material.IRON_NUGGET) {
                event.isCancelled = true
            } else {
                musket.removeTag(ItemDataTags.MUSKET_LOADED_STAGE_1)
                musket.addTag(ItemDataTags.MUSKET_LOADED_STAGE_2)
                offhand.subtract()
            }
            return
        }
    }

    fun tinkeredMusketShooting(event: EntityShootBowEvent) {
        val entity = event.entity
        val musket = event.bow ?: return
        if (!musket.hasTag(ItemDataTags.MUSKET_LOADED_STAGE_2)) {
            event.isCancelled = true
            return
        }
        else {
            musket.removeTag(ItemDataTags.MUSKET_LOADED_STAGE_2)
            with(event.projectile) {
                val eyeDirection = entity.eyeLocation.direction.clone().normalize().multiply( 1.125)
                val speed = 7.75F
                val aimVector = eyeDirection.add(velocity).normalize().multiply(speed)
                velocity = aimVector
                if (this is Arrow) {
                    damage = 4.0
                }
            }
            val recoilVector = event.projectile.velocity.clone().normalize().multiply(-0.4)
            entity.velocity = entity.velocity.add(recoilVector)
            val location = entity.location
            location.world.playSound(location, Sound.ENTITY_DRAGON_FIREBALL_EXPLODE, SoundCategory.BLOCKS, 0.8F, 1.7F)
        }

    }


}
