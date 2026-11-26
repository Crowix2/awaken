package com.example.awakened;

import com.example.awakened.Elems.Elem;
import net.minecraft.server.level.ServerPlayer;

import static com.example.awakened.Shapes.*;

/** Generated: variants 2-6 of every slot, built from the shared move templates in Shapes. */
public final class ExtraMoves {
    private ExtraMoves() {}

    interface Run { void go(ServerPlayer p); }

    private static final Run[][][] TABLE = new Run[6][4][5];

    static {
        { Elem E = Elems.PYRO;
          TABLE[1][0] = new Run[]{
              p -> dash(p,E,1.9,8f), // Blazing Charge
              p -> fan(p,E,5,50,1.6,5f), // Fire Darts
              p -> slam(p,E,12f,5,0), // Meteor Dive
              p -> meteors(p,E,front(p,8),4,2.5,5f), // Cinder Rain
              p -> trap(p,E,here(p),3.2,9f), // Ember Trap
          };
          TABLE[1][1] = new Run[]{
              p -> wave(p,E,18,9f), // Flame Wave
              p -> whirl(p,E,5,40,4f), // Fire Tornado
              p -> slam(p,E,16f,6.5,0), // Comet Fall
              p -> ascend(p,E,1.9,10f), // Fire Ascent
              p -> aura(p,E,200,2,2), // Inner Fire
          };
          TABLE[1][2] = new Run[]{
              p -> trail(p,E,50,5f), // Trailblazer
              p -> seekers(p,E,6,7f), // Seeking Flames
              p -> slam(p,E,20f,8,100), // Skyfall Inferno
              p -> meteors(p,E,front(p,10),8,3,6f), // Firestorm
              p -> zoneAt(p,E,here(p),7,120,6f), // Lava Field
          };
          TABLE[1][3] = new Run[]{
              p -> dash(p,E,2.4,22f), // Wildfire Rush
              p -> nova(p,E,12,22f), // Solar Flare
              p -> slam(p,E,40f,14,160), // Falling Star
              p -> meteors(p,E,front(p,12),12,3.5,9f), // Sun Strike
              p -> pillar(p,E,here(p),6,16f,4), // Eruption
          };
        }
        { Elem E = Elems.STORM;
          TABLE[2][0] = new Run[]{
              p -> dash(p,E,2.0,8f), // Volt Dash
              p -> beam(p,E,28,1.6,10f), // Thunder Beam
              p -> slam(p,E,12f,5,0), // Thunder Dive
              p -> meteors(p,E,front(p,8),5,2,5f), // Sky Bolts
              p -> trap(p,E,here(p),3.5,9f), // Static Trap
          };
          TABLE[2][1] = new Run[]{
              p -> blinkStrike(p,E,10f), // Arc Rush
              p -> repulse(p,E,6.5,8f), // Shock Burst
              p -> slam(p,E,16f,6.5,0), // Lightning Plunge
              p -> ascend(p,E,2.0,8f), // Updraft
              p -> aura(p,E,200,3,1), // Overdrive
          };
          TABLE[2][2] = new Run[]{
              p -> trail(p,E,50,5f), // Storm Trail
              p -> seekers(p,E,8,6f), // Seeker Sparks
              p -> slam(p,E,20f,8,100), // Cloudburst Slam
              p -> meteors(p,E,front(p,10),10,3,6f), // Thunderhead
              p -> zone(p,E,6,100,5f), // Overcharge Aura
          };
          TABLE[2][3] = new Run[]{
              p -> dash(p,E,2.5,24f), // Mjolnir Rush
              p -> orb(p,E,24f,7,120), // Ball Lightning
              p -> slam(p,E,42f,14,160), // Judgement Dive
              p -> meteors(p,E,front(p,12),14,3.5,9f), // Wrath of Heaven
              p -> pillar(p,E,here(p),7,18f,4), // Ground Zero Strike
          };
        }
        { Elem E = Elems.VOID;
          TABLE[3][0] = new Run[]{
              p -> blinkStrike(p,E,9f), // Warp Rush
              p -> fan(p,E,5,40,1.7,5f), // Void Darts
              p -> slam(p,E,13f,5.5,0), // Abyss Dive
              p -> meteors(p,E,front(p,8),4,2.5,5f), // Dark Rain
              p -> trap(p,E,here(p),3.5,10f), // Rift Mine
          };
          TABLE[3][1] = new Run[]{
              p -> wave(p,E,16,9f), // Gravity Slide
              p -> repulse(p,E,7,9f), // Null Pulse
              p -> slam(p,E,17f,6.5,100), // Void Plunge
              p -> ascend(p,E,1.9,8f), // Levitation Rift
              p -> vortex(p,E,here(p),8,40,0.25,2f), // Gravity Stomp
          };
          TABLE[3][2] = new Run[]{
              p -> trail(p,E,50,5f), // Event Trail
              p -> seekers(p,E,6,8f), // Seeking Rifts
              p -> slam(p,E,21f,8,100), // Collapse Dive
              p -> meteors(p,E,front(p,10),8,3,7f), // Starfall
              p -> vortex(p,E,here(p),10,100,0.3,3f), // Void Pit
          };
          TABLE[3][3] = new Run[]{
              p -> blinkStrike(p,E,26f), // Dimensional Rush
              p -> nova(p,E,13,23f), // Oblivion Nova
              p -> slam(p,E,40f,14,160), // Black Hole Dive
              p -> meteors(p,E,front(p,12),12,3.5,10f), // Cosmic Judgement
              p -> pillar(p,E,here(p),6,16f,4), // World Rift
          };
        }
        { Elem E = Elems.FROST;
          TABLE[4][0] = new Run[]{
              p -> cone(p,E,12,9f), // Blizzard Breath
              p -> fan(p,E,7,60,1.8,4f), // Snow Darts
              p -> slam(p,E,12f,5,0), // Glacier Dive
              p -> meteors(p,E,front(p,8),6,2,4f), // Hailstorm
              p -> trap(p,E,here(p),3.5,9f), // Frost Mine
          };
          TABLE[4][1] = new Run[]{
              p -> wave(p,E,18,9f), // Ice Wave
              p -> repulse(p,E,6.5,8f), // Cold Snap
              p -> slam(p,E,17f,7,0), // Avalanche Drop
              p -> ascend(p,E,1.9,8f), // Frozen Ascent
              p -> barrier(p,E,200), // Ice Armor
          };
          TABLE[4][2] = new Run[]{
              p -> trail(p,E,50,5f), // Frostline
              p -> seekers(p,E,8,6f), // Seeking Shards
              p -> slam(p,E,21f,8,100), // Iceberg Slam
              p -> meteors(p,E,front(p,10),10,3,5f), // Cold Front
              p -> zoneAt(p,E,here(p),8,140,5f), // Frozen Lake
          };
          TABLE[4][3] = new Run[]{
              p -> dash(p,E,2.4,22f), // Whiteout Rush
              p -> nova(p,E,13,22f), // Cryo Nova
              p -> slam(p,E,38f,14,160), // Ice Age Dive
              p -> meteors(p,E,front(p,12),12,3.5,8f), // Deep Freeze Rain
              p -> pillar(p,E,here(p),6,15f,4), // Glacial Eruption
          };
        }
        { Elem E = Elems.SHADOW;
          TABLE[5][0] = new Run[]{
              p -> blinkStrike(p,E,9f), // Phantom Rush
              p -> fan(p,E,5,45,2.0,5f), // Kunai Fan
              p -> slam(p,E,12f,5,0), // Night Dive
              p -> meteors(p,E,front(p,8),4,2.2,5f), // Shadow Rain
              p -> trap(p,E,here(p),3.2,9f), // Shade Snare
          };
          TABLE[5][1] = new Run[]{
              p -> leap(p,E,10f,5), // Pounce
              p -> repulse(p,E,6,8f), // Dusk Burst
              p -> slam(p,E,16f,6,0), // Eclipse Drop
              p -> uppercut(p,E,12f), // Rising Fang
              p -> barrier(p,E,200), // Shadow Cloak
          };
          TABLE[5][2] = new Run[]{
              p -> trail(p,E,50,5f), // Nightfall Trail
              p -> seekers(p,E,6,8f), // Wraith Seekers
              p -> slam(p,E,20f,8,100), // Abyssal Slam
              p -> mark(p,E,14f), // Midnight Mark
              p -> zoneAt(p,E,here(p),7,120,6f), // Shadow Pool
          };
          TABLE[5][3] = new Run[]{
              p -> blinkStrike(p,E,28f), // Reaper Rush
              p -> sweep(p,E,14,20f), // Requiem Sweep
              p -> slam(p,E,40f,14,160), // Doomfall
              p -> mark(p,E,26f), // Death Mark
              p -> pillar(p,E,here(p),6,16f,4), // Grave Eruption
          };
        }
    }

    /** variant is 2..6 */
    static boolean cast(ServerPlayer p, PowerType t, int slot, int variant) {
        Run[][] rows = TABLE[t.ordinal()];
        if (rows == null || rows[slot] == null) return false;
        Run r = rows[slot][variant - 2];
        if (r == null) return false;
        r.go(p);
        return true;
    }
}
