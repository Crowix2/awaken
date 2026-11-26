package com.example.awakened;

/** Generated move-name table: moves[slot][variant] where variant = MoveContext index (7 per slot). */
public enum PowerType {
    NONE("None", 0xFFFFFF, new String[][]{
            {"","","","","","",""},{"","","","","","",""},{"","","","","","",""},{"","","","","","",""}}),
    PYRO("Pyro", 0xFF8A1A, new String[][]{
            {"Flame Burst","Ember Barrage","Blazing Charge","Fire Darts","Meteor Dive","Cinder Rain","Ember Trap"},
            {"Inferno Dash","Phoenix Rise","Flame Wave","Fire Tornado","Comet Fall","Fire Ascent","Inner Fire"},
            {"Fireball","Magma Pillar","Trailblazer","Seeking Flames","Skyfall Inferno","Firestorm","Lava Field"},
            {"Solar Nova","Supernova","Wildfire Rush","Solar Flare","Falling Star","Sun Strike","Eruption"}}),
    STORM("Storm", 0x55CCFF, new String[][]{
            {"Lightning Bolt","Chain Lightning","Volt Dash","Thunder Beam","Thunder Dive","Sky Bolts","Static Trap"},
            {"Thunder Step","Lightning Rush","Arc Rush","Shock Burst","Lightning Plunge","Updraft","Overdrive"},
            {"Tempest","Static Field","Storm Trail","Seeker Sparks","Cloudburst Slam","Thunderhead","Overcharge Aura"},
            {"Thunder God","Skyfall Strike","Mjolnir Rush","Ball Lightning","Judgement Dive","Wrath of Heaven","Ground Zero Strike"}}),
    VOID("Void", 0xB04DFF, new String[][]{
            {"Void Lance","Rift Slash","Warp Rush","Void Darts","Abyss Dive","Dark Rain","Rift Mine"},
            {"Gravity Well","Phase Echo","Gravity Slide","Null Pulse","Void Plunge","Levitation Rift","Gravity Stomp"},
            {"Singularity","Event Horizon","Event Trail","Seeking Rifts","Collapse Dive","Starfall","Void Pit"},
            {"Annihilate","Dark Gravity","Dimensional Rush","Oblivion Nova","Black Hole Dive","Cosmic Judgement","World Rift"}}),
    FROST("Frost", 0x7DD8FF, new String[][]{
            {"Frost Beam","Ice Shards","Blizzard Breath","Snow Darts","Glacier Dive","Hailstorm","Frost Mine"},
            {"Glacial Slide","Frost Leap","Ice Wave","Cold Snap","Avalanche Drop","Frozen Ascent","Ice Armor"},
            {"Blizzard","Ice Prison","Frostline","Seeking Shards","Iceberg Slam","Cold Front","Frozen Lake"},
            {"Absolute Zero","Frozen Comet","Whiteout Rush","Cryo Nova","Ice Age Dive","Deep Freeze Rain","Glacial Eruption"}}),
    SHADOW("Shadow", 0x8E44FF, new String[][]{
            {"Shadow Strike","Dark Combo","Phantom Rush","Kunai Fan","Night Dive","Shadow Rain","Shade Snare"},
            {"Vanish","Smoke Leap","Pounce","Dusk Burst","Eclipse Drop","Rising Fang","Shadow Cloak"},
            {"Shadow Spikes","Soul Drain","Nightfall Trail","Wraith Seekers","Abyssal Slam","Midnight Mark","Shadow Pool"},
            {"Eclipse","Execution","Reaper Rush","Requiem Sweep","Doomfall","Death Mark","Grave Eruption"}});

    public final String display;
    public final int color;
    /** moves[slot][variant]: 0 Standing, 1 Sneak, 2 Sprint, 3 Air, 4 Air+Sneak, 5 Look Up, 6 Look Down */
    public final String[][] moves;

    PowerType(String display, int color, String[][] moves) {
        this.display = display;
        this.color = color;
        this.moves = moves;
    }

    public static PowerType byName(String s) {
        for (PowerType t : values()) if (t.name().equalsIgnoreCase(s)) return t;
        return NONE;
    }
}
