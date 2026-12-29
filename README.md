# AoA3 1.16.5 Fixes (1.1.4)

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
  goals' priorities are swapped back (attack 2, look 3). Its target goal is also replaced so
  it no longer needs to be damaged before it will select a player: the Observer now
  proactively attacks any eligible Survival player.
- **Coral Guardian (Corallus) does not pursue underwater.** The underwater boss inherited the
  land-mob base's vanilla `SwimGoal` (priority 1), which continuously jumps it upward while
  submerged; that goal is no longer registered. Its 2D land navigator and water momentum also
  carried it past a submerged player instead of settling into melee range. While both Corallus
  and its target are underwater it now steers directly toward the target in 3D at a capped
  speed, slows down near melee range, and still pauses pursuit during its periodic leap and
  projectile barrage.
- **Millennium Greatblade and Lunar Greatblade ignore the attack cooldown.** Their damage is
  rolled inside `getDamageForAttack`; the roll's ceiling was fixed at the item's maximum
  regardless of swing strength, so spam-clicking dealt nearly full-charge damage. The weapon
  damage roll now uses the same attack-strength factor as vanilla damage (a full swing deals
  the documented range, an empty swing deals 20% of it).

## Testing the boss fixes

- Both bosses ignore **Creative and Spectator** players by design. Their targeting goes through
  `MobEntity#canAttack` and, for the Observer, through AoA's `PlayerUtil.shouldPlayerBeAffected`;
  those checks reject players who have `abilities.invulnerable` set (Creative/Spectator). Test in
  **Survival**, not Creative.
- The Observer now selects eligible Survival players on its own, without needing to be hit
  first. This is an intentional behaviour change from unmodified 3.6.11.

## Sides

The first two fixes are client-side. The third one lives in the furnace's result slot and
therefore has to be present on the **server** as well (in singleplayer it is the same
installation). The Phantom Staff, boss AI and greatblade damage fixes are server-side logic as
well. The mod declares `side="BOTH"`, so installing it on both sides is all that is needed.
