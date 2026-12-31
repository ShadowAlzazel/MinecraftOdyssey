package me.shadowalzazel.mcodyssey


import me.shadowalzazel.mcodyssey.common.alchemy.BrewingRule
import me.shadowalzazel.mcodyssey.common.alchemy.CauldronManager
import me.shadowalzazel.mcodyssey.common.effects.EffectListeners
import me.shadowalzazel.mcodyssey.common.effects.HemorrhagePotion
import me.shadowalzazel.mcodyssey.common.enchantments.TomeSmithTable
import me.shadowalzazel.mcodyssey.common.smithing.WeaponPartWorkbench
import me.shadowalzazel.mcodyssey.common.enchantments.TomeSmithing
import me.shadowalzazel.mcodyssey.common.enchantments.TomeTable
import me.shadowalzazel.mcodyssey.common.StructureDetector
import me.shadowalzazel.mcodyssey.common.arcane.MobSpellCastManager
import me.shadowalzazel.mcodyssey.common.boss.BossListener
import me.shadowalzazel.mcodyssey.common.boss.BossManager
import me.shadowalzazel.mcodyssey.common.boss.hog_rider.HogRider
import me.shadowalzazel.mcodyssey.common.boss.slime_king.SlimeKing
import me.shadowalzazel.mcodyssey.common.boss.the_ambassador.AmbassadorListeners
import me.shadowalzazel.mcodyssey.common.boss.the_ambassador.TheAmbassador
import me.shadowalzazel.mcodyssey.common.combat.AttackTracker
import me.shadowalzazel.mcodyssey.common.effects.StatusEffectManager
import me.shadowalzazel.mcodyssey.common.listeners.*
import me.shadowalzazel.mcodyssey.common.enchantments.effects.*
import me.shadowalzazel.mcodyssey.common.enchantments.effects.armor.ArmorListeners
import me.shadowalzazel.mcodyssey.common.enchantments.effects.melee.MeleeListeners
import me.shadowalzazel.mcodyssey.common.recipes.OdysseyUnlocks
import me.shadowalzazel.mcodyssey.datagen.RecipeLoader
import me.shadowalzazel.mcodyssey.server.commands.admin.*
import me.shadowalzazel.mcodyssey.common.world_events.WorldEventsManager
import me.shadowalzazel.mcodyssey.server.commands.ShowItem
import net.kyori.adventure.text.Component
import org.bukkit.command.TabCompleter
import org.bukkit.Bukkit
import org.bukkit.NamespacedKey
import org.bukkit.World
import org.bukkit.event.Listener
import org.bukkit.plugin.java.JavaPlugin
import java.io.File
import java.io.FileNotFoundException
import java.net.URI
import me.shadowalzazel.mcodyssey.common.enchantments.effects.OtherListeners

@Suppress("UnstableApiUsage")
class Odyssey : JavaPlugin() {
    val worldEventManager: WorldEventsManager
    lateinit var structureDetector: StructureDetector

    lateinit var overworld: World
    lateinit var edge: World
    var seed: Long = 0

    companion object {
        lateinit var instance : Odyssey
    }

    init {
        instance = this
        worldEventManager = WorldEventsManager(this)
    }

    private fun registerEventListeners(listener: Listener) {
        server.pluginManager.registerEvents(listener, this@Odyssey)
    }

    // Startup order matters: the datapack must be found before the Edge world is looked up,
    // and bosses/effects/recipes are registered before listeners that use them.
    //   config -> main world -> datapack check -> Edge world -> bosses -> spell casters
    //   -> status effects -> recipes + unlocks -> potion mixes -> listeners -> commands -> server links
    // New listeners go in the list below; new commands also need an entry in plugin.yml.
    override fun onEnable() {
        val timerStart: Long = System.currentTimeMillis()

        saveResource("config.yml",false)
        saveDefaultConfig()

        val datapackManager = OdysseyDatapack(this)

        logger.info("Finding Main World...")
        for (world in server.worlds) {
            overworld = world
            try {
                val folderPath = File("${world.worldFolder}/datapacks")
                logger.info("Datapacks in $folderPath")
                break
            }
            catch (ex: FileNotFoundException) {
                continue
            }
        }
        seed = overworld.seed

        logger.info("Finding Odyssey Datapack...")
        val foundPack = datapackManager.findOdysseyDatapack()
        if (!foundPack) {
            logger.info("Disabling Odyssey Plugin! Can Not Find Datapack!")
            server.pluginManager.disablePlugin(this)
            return
        }

        edge = server.getWorld(NamespacedKey(instance, "edge")) ?: run {
            logger.severe("Disabling Odyssey Plugin! World odyssey:edge is missing; install OdysseyDataPack in the world's datapacks folder.")
            server.pluginManager.disablePlugin(this)
            return
        }

        logger.info("Waking up the big bosses...")
        BossManager.register(TheAmbassador.KEY) { plugin, loc -> TheAmbassador(plugin, loc) }
        BossManager.register(HogRider.KEY) { plugin, loc -> HogRider(plugin, loc) }
        BossManager.register(SlimeKing.KEY) { plugin, loc -> SlimeKing(plugin, loc) }

        logger.info("Drawing Magic Circles...")
        MobSpellCastManager.init(this)

        logger.info("Checking the status of the effects...")
        StatusEffectManager.init(this)

        logger.info("Enabling Enchantments...")

        logger.info("Crafting Recipes...")
        OdysseyUnlocks.register()
        RecipeLoader().createAllRecipes().forEach {
            Bukkit.addRecipe(it)
        }

        logger.info("Mixing Brews...")
        (BrewingRule.recipes() + HemorrhagePotion.recipe()).forEach { recipe ->
            if (!Bukkit.addRecipe(recipe)) logger.warning("Could not register brewing recipe ${recipe.key}")
        }

        logger.info("Registering Events...")
        listOf(
            OdysseyListeners,
            BossListener(),
            AmbassadorListeners,

            ArcaneListeners,
            SmithingListeners,
            AlchemyListeners,
            EnchantingListeners,
            TomeSmithing,
            TomeSmithTable,
            WeaponPartWorkbench,
            TomeTable,
            DisarmListeners,
            ArmorListeners,
            MeleeListeners,
            ToolListeners,
            OtherListeners,
            FishingEnchantments,
            RangedListeners,
            MiscListeners,
            ScoreboardTagListeners,
            LootListeners,
            WeaponListeners,
            AttackTracker,
            WeaponDamageListeners,
            SpawningListeners,
            VillagerListeners,
            ItemListeners,
            MobListeners,
            SnifferListeners,
            ArtisanListeners,
            GlyphListeners,
            EffectListeners,
            PetListener,
            InventoryListeners,
            SpectreglassListeners,
            WorldEventsListener,
            StructureListeners,
            RecipeListeners,
            WeaponAnimationListeners
        ).forEach {
            registerEventListeners(it)
        }

        logger.info("Setting Commands...")
        mapOf(
            "summon_boss" to SummonBoss(),
            "summon_mob" to SummonMob(),
            "show_item" to ShowItem(),
            "equip_to_mob" to EquipToMob(),
            "ender_dragon_boss_battle" to EnderDragonBossBattle()
        ).forEach { (name, handler) ->
            getCommand(name)?.apply {
                setExecutor(handler)
                if (handler is TabCompleter) tabCompleter = handler
            }
        }

        logger.info("Initializing World Events...")

        structureDetector = StructureDetector(this)
        structureDetector.runTaskTimer(this, 20L, 20 * 10)

        val wikiLink = "https://odyssey-wiki.netlify.app/"
        val wikiLinkDisplay = Component.text("Odyssey Wiki")
        server.serverLinks.addLink(wikiLinkDisplay, URI(wikiLink))
        val pluginLink = "https://github.com/ShadowAlzazel/MinecraftOdyssey"
        val pluginLinkDisplay = Component.text("Github - Odyssey Plugin")
        server.serverLinks.addLink(pluginLinkDisplay, URI(pluginLink))
        if (config.get("server-map.enabled") == true) {
            val mapLink = config.get("server-map.link") as String
            val mapLinkDisplay = Component.text(config.get("server-map.name") as String)
            server.serverLinks.addLink(mapLinkDisplay, URI(mapLink))
        }

        val timeElapsed = (System.currentTimeMillis() - timerStart).div(1000.0)
        logger.info("Odyssey start up sequence in ($timeElapsed) seconds!")
        logger.info("The Odyssey has just begun! Good luck.")
    }

    override fun onDisable() {
        logger.info("The Odyssey will wait another day...")
        CauldronManager.shutdown()
        StatusEffectManager.shutdown()
        MobSpellCastManager.shutdown()
    }

}
