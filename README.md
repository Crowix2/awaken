# Awakened Powers (Forge 1.20.1)

Right-click an Awakening Crystal (craft it, or `/give @s awakened:awakening_crystal`) to awaken a random power:
Pyro, Storm, Void, Frost or Shadow.

## Controls
Z / X / C / V cast abilities 1-4, G triggers Awakening (all rebindable under Controls -> Awakened Powers).
Abilities unlock at levels 1 / 3 / 5 / 8. Level cap 10. Kill monsters and cast abilities for XP.

### 7 moves per ability
Which move fires depends on your stance when you press the key:

| Stance | How |
|---|---|
| Standing | on the ground, looking ahead |
| Sneak | hold Shift |
| Sprint | sprinting |
| Air | jumping / falling |
| Air+Sneak | in the air holding Shift (dive moves) |
| Look Up | on the ground, pitch looking up |
| Look Down | on the ground, pitch looking down |

The HUD shows the move your current stance will cast. `/power moves` lists everything for your power.

## Awakening
Landing ability hits fills the gold gauge. At 100% and level 5+, press **G**: for 30-40 seconds all moves deal 60% more damage,
blasts are 25% bigger, cooldowns are halved, energy costs drop and regen triples, plus Strength/Speed/Resistance/Regen and a big aura.

## Commands
- `/power moves` (anyone)
- OP: `/power set <pyro|storm|void|frost|shadow>`, `/power level <1-10>`, `/power reset`, `/power awaken`
- OP: `/power cooldowns <on|off>` (off = no cooldowns), `/power energy <normal|infinite>`

## Build
Push this repo to GitHub (the included workflow builds the jar under Actions -> Artifacts),
or use the Forge 1.20.1 MDK: copy `src/` in, merge build files, run `./gradlew build` with JDK 17.
