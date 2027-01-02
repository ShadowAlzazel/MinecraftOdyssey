# Odyssey 26.4 changelog

Release candidate for Paper 26.4.1. The release includes MinecraftOdyssey, OdysseyDataPack, and OdysseyResourcePack. Release tracking is in Concierge ODSY-17.

## World and loot

- Reworked the Edge with Riemann-sheet Gills, Spectre Seams, Flower Basins, Doubling Spires, and the Voxel Sponge. Smoothed transitions through the Edgelands, corrected stray columns and terrain pixels, and optimized costly world generation and repeated features. ODSY-3 through ODSY-8.
- Expanded weapon-part loot across dungeons and vanilla chests. Synchronized 392 weapon builders with plugin combat behavior, corrected part slots, and repaired the husk and Trail Ruins loot overrides. Unified the Sunken Library's suspicious gravel loot references. ODSY-9, ODSY-11, ODSY-14.

## Combat and mobs

- Centralized weapon stats and damage calculations so off-hand attacks use the off-hand weapon's stats. Fixed Double Axe off-hand reach, Battlesaw damage classification, and incorrect mining tooltips on older weapons. Added Disarm and Hydrodynamic arrows. ODSY-9 through ODSY-11.
- Unified mob spawning around entity definitions and optional equipment. Natural elites, structure spawns, clones, and admin summons share the same application path. Operators can customize gear, weapons, and stats with [summon command options](ADMIN-SUMMON-MOB.md). ODSY-12.
- Elite poleaxes, halberds, glaives, longaxes, warhammers, and double axes roll styles for all four parts. Vanguards and Savage Knights also receive styled parts on their signature weapons. ODSY-12, ODSY-16.
- Fixed Cluster Shot bursting repeatedly on piercing hits. Its fragments preserve tipped and spectral effects. Mirror Force reacts to genuine arrow blocks, and Guarding Strike and Blowback use the item that actually blocked. Rod enchantments use the rod in the hand that cast or reeled, and Scourer checks for junk. Split enchantment lookup and descriptions from server-side effects. ODSY-18.

- Added Spikes for shield blocks, Reaper for hoe kills, and Bountiful for mature crop harvests. All three have levels I?III.

## Tomes, smithing, and alchemy

- The enchanting desk lets you choose from six Tier I–III tomes for a Blank Tome, lapis, and XP levels. Each resource costs tier plus one. Tier IV remains outside the picker. Finished tomes open a matching smithing desk and confirmation. ODSY-13.
- The Empty Part Upgrade Template opens a parchment weapon workbench. Compare the current weapon and the proposed style, inspect larger renders in Review, then spend one blank template and one carried pattern to apply it. Craft blanks with eight Gold Ingots around Lapis Lazuli, or clone a blank with one ingot. The original smithing recipe remains available. Added nine styles for the new polearm parts and zweihander, and updated the server pack so applied styles render in inventory. ODSY-14, ODSY-16.
- Consolidated brewery recipe registration and per-slot resolution. Drinking a vial discards its bottle. Cauldron recipes match distinct ingredients and refund batches interrupted by heat or water loss. Consolidated custom effects and switched Odyssey's freezing bindings to vanilla Freezing. ODSY-15.
- Added the craftable Cauldron Codex. Its illustrated pages show all 14 cauldron recipes, with labels for heat, yield, and ingredients.
- Added Spectreglass made from Crystal Alloy and Ectoplasm. Wearing a full armor set makes the wearer much harder for susceptible mobs to detect. ODSY-9.
- Added the Spectreglass Chisel. Craft it with one Spectreglass directly above a Stick. Mining leaves the broken block as a non-solid display and spends one durability in survival. Sneak-right-click the display with the chisel to clear it.

## Advancements

- Added **Through a Glass, Darkly**. After earning the Soul Sand Valley Ectoplasm milestone, craft Spectreglass to earn the advancement with its own item icon. The preceding milestone now follows the actual Ectoplasm drop from a kill.
- Corrected the Warden and charged Creeper kill predicates and connected **Full House!** to replicating a book with at least five max-level enchantments. Existing advancement IDs and criterion names are preserved. ODSY-19.

## Admin recipe unlocks

- Use `/odyssey_recipe spectreglass` to unlock one recipe, or `/odyssey_recipe *` to unlock all registered Odyssey recipes for yourself. The operator command tab-completes registered recipes and shares the same grant function as progression rules. Follow-up rules run after Paper confirms discovery. Odyssey restores its runtime recipes after a datapack reload.

## Packaging and release checks

- The resource-pack builder compacts JSON in release archives. The release pack is about 9.63 MB, down from 9.87 MB, with identical parsed JSON and identical non-JSON content.
- The plugin pins the verified release pack by commit and hash. For live verification, use Paper with the matching datapack installed. Check the Ectoplasm drop, regular and shift-click Spectreglass crafts, a Warden in the Deep Dark, a charged Creeper death, and the Replication Tome. The [enchantment](ENCHANTMENTS.md) and [alchemy](ALCHEMY.md) notes cover the other live checks.
