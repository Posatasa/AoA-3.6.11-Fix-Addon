# AoA3 1.16.5 Fixes

A small patch add-on for [Advent of Ascension 3](https://github.com/Tslat/Advent-Of-Ascension) **1.16.5-3.6.11**.

## What it fixes

- **Skills wiped on the host in LAN worlds.** When another player disconnects from a  
  singleplayer/LAN world, the host's skills, resources and ability keybinds are cleared,
  and the Advent GUI wrongly reports *"Skills have been disabled by the server owner"*.
- **Entity attack range too long.** In Survival the range distance is about ~4.5 blocks
  instead of vanilla's 3.
- **Bonus Smelt Result and Extraction XP settle a stack only once.** Taking a stack of
  smelted items out of a furnace or blast furnace rolled the Extraction skill's
  *Bonus Smelt Result* ability only once and awarded Extraction experience only once,
  instead of doing both once per item as intended.
- **Phantom Staff hits the same target multiple times.** Its piercing shot was meant to
  hit every target once for 24 damage, but the per-target check never actually recorded
  hits, so a target could take 48, or 24 followed by 48. Each entity is now hit once per
  projectile.
- **Observer (Visualent) never attacks.** Its look-randomly AI goal was registered at
  priority 2 ahead of the melee-attack goal at priority 3 and held the LOOK control flag,
  so the attack goal could never start and the boss just stared at the player. The two
  goals' priorities are swapped back (attack 2, look 3).
- **Coral Guardian (Corallus) keeps trying to surface.** The underwater boss inherited the
  land-mob base's vanilla `SwimGoal` at priority 1, so in mid-fight it kept swimming up
  instead of attacking. That goal is no longer registered for Corallus.

## Sides

The first two fixes are client-side. The third one lives in the furnace's result slot and
therefore has to be present on the **server** as well (in singleplayer it is the same
installation). The Phantom Staff fix is server-side logic as well. The mod declares
`side="BOTH"`, so installing it on both sides is all that is needed.
