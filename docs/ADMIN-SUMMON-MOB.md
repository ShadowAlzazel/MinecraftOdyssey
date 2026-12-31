# Summoning mobs for testing

Use this command as an in-game operator. Mobs spawn at your position. Tab completion lists mob IDs and the available option names and presets.

~~~text
/summon_mob <mob> [key=value ...]
~~~

Use an Odyssey ID such as *savage_knight* or a vanilla ID such as *spider*. The *odyssey:* and *minecraft:* prefixes are optional.

## Try these

~~~text
/summon_mob savage_knight name=The_Red_Knight hp=90
/summon_mob wither_skeleton profile=sunken_library name=Sunken_Guard
/summon_mob creaking profile=sunken_library ai=false
/summon_mob spider profile=sunken_library giant=true
/summon_mob zombie gear=none weapon=golden_axe hp=40 damage=6 scale=1.4 count=3
/summon_mob skeleton gear=sunken weapon=bow ai=false
~~~

| Option | Meaning |
|---|---|
| count=1 | Spawn 1 to 16 mobs. Each rolls its own equipment. |
| name=Vault_Guard | Set the visible name. Use underscores for spaces. |
| hp=40 | Set base max health and heal to the resulting maximum. Two health points equal one heart. |
| damage=6 | Set base attack damage on mobs with that attribute. |
| scale=1.4 | Set base size. The default vanilla scale is 1. |
| ai=false | Disable AI. Use ai=true to enable it. |
| profile=sunken_library | Apply Odyssey's structure spawn rules to a vanilla mob anywhere. |
| giant=true | Add the Giant trait to a vanilla mob. With a profile, the profile decides how to use the Giant tag. |
| gear=sunken | Apply a gear preset. Use gear=none to clear equipment. |
| weapon=bow | Put a vanilla item in the main hand after applying gear. Use weapon=none to clear the main hand. |

Structure profiles include *sunken_library*, *shadow_chambers*, *terminal_grid*, *hypercubic_chamber*, and *gilded_arena*. The Sunken Library profile equips skeletons and wither skeletons as guards. Creaking and tagged spiders receive their traits and the structure bonus without a gear preset.

Gear presets include *sunken*, *shadow*, *vanguard*, *terminal*, *hypercubic*, and *gilded*. Leave out the gear and weapon options to keep the source mob's loadout. Existing stat modifiers still apply to the base values set by the command.

Odyssey IDs include *savage*, *savage_knight*, *vanguard*, *vanguard_knight*, *preacher*, *ruined*, *treasure_pig*, and *dubious_dealer*. Add options to a mounted summon to customize the rider. The mount uses the named summon?s definition.

See [Developer architecture](DEVELOPMENT.md) for how these options reach the mob.
