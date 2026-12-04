package me.shadowalzazel.mcodyssey.common.arcane

import me.shadowalzazel.mcodyssey.common.arcane.runes.ArcaneRune
import me.shadowalzazel.mcodyssey.common.arcane.runes.CastingRune
import me.shadowalzazel.mcodyssey.common.arcane.runes.DomainRune
import me.shadowalzazel.mcodyssey.common.arcane.runes.ModifierRune
import me.shadowalzazel.mcodyssey.util.constants.ItemDataTags
import org.bukkit.Material
import org.bukkit.entity.LivingEntity
import org.bukkit.entity.Player
import org.bukkit.inventory.ItemStack

/**
 * Entry points for the rune-spell items. Each resolves a source, builds a caster context and
 * hands off to [ArcaneCasting].
 *   spell scroll used -> castScroll(entity, scroll)
 *   arcane pen used   -> openPenWriter(player, pen)   (interact, not consume)
 *   wand used         -> castWand(entity)
 *   scepter used      -> castScepter(entity)
 */
object ArcaneSpellItems {
    fun castScroll(caster: LivingEntity, scroll: ItemStack): Boolean =
        ArcaneCasting.castFromItem(scroll, ArcaneCasting.basicContext(caster))

    fun openPenWriter(caster: Player, pen: ItemStack) = SpellPenDialog.open(caster, pen)

    private fun castBuiltIn(caster: LivingEntity, spell: String, cooldown: Int): Boolean {
        val equipment = caster.equipment ?: return false
        val tool = equipment.itemInMainHand
        if (caster is Player && caster.getCooldown(tool) > 0) return false
        tool.damage(1, caster)
        val source = ArcaneSource.getSourceFromRawItem(equipment.itemInOffHand) ?: ArcaneSource.Magic
        val ok = ArcaneCasting.castSpellString(
            spell,
            ArcaneCasting.basicContext(caster),
            source)
        if (caster is Player && ok) {
            caster.setCooldown(tool, cooldown)
        }
        return ok
    }

    fun castBuiltInWand(caster: LivingEntity): Boolean = castBuiltIn(
        caster,
        BuiltInSpells.WAND,
        cooldown = 20)

    fun castBuiltInScepter(caster: LivingEntity): Boolean = ArcaneCasting.castSequence(
        source = ArcaneSource.getSourceFromRawItem(caster.equipment?.itemInOffHand ?: ItemStack(Material.AIR)) ?: ArcaneSource.Magic,
        context = ArcaneCasting.basicContext(caster),
        runes = listOf<ArcaneRune>(
            ModifierRune.Range(32.0),
            ModifierRune.Amplify(4.0),
            ModifierRune.Convergence(0.1),
            DomainRune.Direct,
            CastingRune.Zone(),
        )
    )

}

object BuiltInSpells : RuneDataManager {
    const val WAND = "range:16.0;amplify:4.0;convergence:0.35;beam"
    const val SCEPTER = "range:16.0;amplify:3.0;convergence:0.1;direct;zone"

    fun inscribeOnto(item: ItemStack, spell: String) {
        item.setStringTag(ItemDataTags.INSCRIBED_RUNES, spell)
    }
}