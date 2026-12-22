package dev.ramiro;

/** Cooldowns in ticks and reach in blocks. Tune here. */
public enum Ability {
    DISINTEGRATION(40, 32), SONIC_WHISTLE(40, 0), MATH_ELIMINATION(100, 32), SONIC_PUNCH(20, 6);

    public final int cooldown;
    public final double reach;

    Ability(int cooldown, double reach) {
        this.cooldown = cooldown;
        this.reach = reach;
    }

    public String key() {
        return "ability.ramiro." + name().toLowerCase(java.util.Locale.ROOT);
    }

    public static Ability byIndex(int i) {
        return i >= 0 && i < values().length ? values()[i] : null;
    }
}
