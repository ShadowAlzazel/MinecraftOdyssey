package me.shadowalzazel.mcodyssey.common.mobs

import me.shadowalzazel.mcodyssey.Odyssey
import me.shadowalzazel.mcodyssey.common.items.ToolMaterial
import me.shadowalzazel.mcodyssey.util.EquipmentRandomBuilder
import me.shadowalzazel.mcodyssey.util.constants.CustomColors
import me.shadowalzazel.mcodyssey.util.constants.EliteMobsData
import me.shadowalzazel.mcodyssey.util.constants.EntityTags
import net.kyori.adventure.text.Component
import org.bukkit.entity.Creeper
import org.bukkit.entity.LivingEntity
import org.bukkit.entity.PigZombie
import org.bukkit.entity.Skeleton
import org.bukkit.entity.Zombie
import org.bukkit.event.entity.EntityRegainHealthEvent.RegainReason

internal object NaturalElites {
    fun applyTo(mob: LivingEntity) {
        if (mob is Creeper || EntityTags.SPAWN_HANDLED in mob.scoreboardTags) return
        val inEdge = mob.world == Odyssey.instance.edge
        val difficulty = MobEquipment.getDistanceDifficulty(mob)
        val preference = if ((mob is Zombie && mob !is PigZombie) || mob is Skeleton) 15 else 0
        val eliteChance = 10 + preference + difficulty * 0.5 + if (inEdge) 10 else 0
        if (eliteChance <= (0..1000).random()) return

        val dimension = mob.world.key.key
        val shinyChance = if (inEdge) 25 else 20
        if (shinyChance > (0..100).random()) {
            val materials = buildList {
                add(ToolMaterial.DIAMOND)
                if (inEdge) add(ToolMaterial.MITHRIL)
                if (dimension == "overworld") add(ToolMaterial.IRIDIUM)
                if (dimension == "the_nether") add(ToolMaterial.NETHERITE)
            }
            val definition = shinyDefinition(EntityNode()) {
                EquipmentRandomBuilder(
                    materials, EliteMobsData.ALL_WEAPONS, EliteMobsData.ALL_PARTS,
                    materials.map { it.nameId }, EliteMobsData.ELITE_ARMOR_TRIM_MATS,
                    EliteMobsData.SHINY_ARMOR_TRIM_PATTERNS,
                )
            }
            definition.resolve().applyTo(mob)
            return
        }

        val materials = buildList {
            addAll(listOf(ToolMaterial.SILVER, ToolMaterial.TITANIUM, ToolMaterial.ANODIZED_TITANIUM, ToolMaterial.IRON))
            if (dimension == "overworld") add(ToolMaterial.COPPER)
            if (dimension == "the_nether") add(ToolMaterial.GOLDEN)
            if (dimension == "edge") add(ToolMaterial.CRYSTAL_ALLOY)
        }
        // The pack shares a rolled preset. Each member still builds its own item stacks.
        val preset = EquipmentRandomBuilder(
            materials, EliteMobsData.ALL_WEAPONS, EliteMobsData.ALL_PARTS,
            materials.map { it.nameId } + "chainmail", EliteMobsData.ELITE_ARMOR_TRIM_MATS,
            EliteMobsData.ELITE_ARMOR_TRIM_PATTERNS,
        )
        val name = Component.text(EliteMobsData.DANGER_PREFIXES.random() + " " + mob.name, CustomColors.BLUE.color)
        val count = (1..(difficulty * 0.5).toInt() + 2).random()
        val vector = armoredDefinition(
            entity = EntityNode(type = mob.type, finish = { member ->
                member.customName(name)
                member.isCustomNameVisible = true
                member.heal(30.0, RegainReason.CUSTOM)
            }),
            preset = { preset },
        ).resolve()

        // Spawn everyone first, as before, then apply the shared definition in order.
        val members = List(count) { vector.createEntity(mob.world, mob.location) }
        vector.applyTo(mob)
        members.forEach(vector::applyTo)
    }
}
