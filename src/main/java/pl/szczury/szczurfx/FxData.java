package pl.szczury.szczurfx;

import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;

public final class FxData {
    private FxData() {}

    public static <E extends Enum<E>> E next(E e) {
        E[] v = e.getDeclaringClass().getEnumConstants();
        return v[(e.ordinal() + 1) % v.length];
    }

    public enum Jump {
        NONE("Brak"), RING("Kręgi pod nogami"), SPIRAL("Spirala"), FLAME("Płomienie"),
        HEARTS("Serca"), NOTES("Nutki"), CLOUD("Chmurka");
        public final String label;
        Jump(String l) { label = l; }
    }

    public enum Crit {
        NONE("Brak"), STARS("Gwiazdki"), FLAME("Płomienie"), SPARKS("Iskry"),
        HEARTS("Serca"), NOTES("Nutki"), BURST("Kolorowy wybuch");
        public final String label;
        Crit(String l) { label = l; }
    }

    public enum Kill {
        NONE("Brak"), BURST("Wybuch"), TOTEM("Totem"), SOULS("Dusze"), FLAME("Ogień"),
        FIREWORK("Fajerwerki"), HEARTS("Serca"), BOLT("Piorun (iskry)"), COLOR("Kolorowy wybuch");
        public final String label;
        Kill(String l) { label = l; }
    }

    public enum Snd {
        NONE("Brak", null, 1f, 1f),
        DING("Ding", SoundEvents.ENTITY_EXPERIENCE_ORB_PICKUP, 1.6f, 0.8f),
        SLASH("Cięcie", SoundEvents.ENTITY_PLAYER_ATTACK_CRIT, 1.0f, 1.0f),
        CHIME("Dzwoneczek", SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME, 1.4f, 1.0f),
        ARROW("Trafienie", SoundEvents.ENTITY_ARROW_HIT_PLAYER, 1.2f, 0.7f),
        ANVIL("Kowadło", SoundEvents.BLOCK_ANVIL_LAND, 1.5f, 0.4f),
        SQUEAK("Pisk", SoundEvents.ENTITY_BAT_AMBIENT, 1.8f, 0.8f),
        LEVELUP("Level up", SoundEvents.ENTITY_PLAYER_LEVELUP, 1.0f, 0.8f),
        CHALLENGE("Osiągnięcie", SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, 1.0f, 0.6f),
        THUNDER("Grzmot", SoundEvents.ENTITY_LIGHTNING_BOLT_THUNDER, 1.2f, 0.6f),
        FIREWORK("Fajerwerk", SoundEvents.ENTITY_FIREWORK_ROCKET_BLAST, 1.0f, 0.8f),
        TWINKLE("Błysk", SoundEvents.ENTITY_FIREWORK_ROCKET_TWINKLE, 1.0f, 0.9f),
        GROWL("Ryk", SoundEvents.ENTITY_ENDER_DRAGON_GROWL, 1.5f, 0.5f),
        WING("Skrzydła", SoundEvents.ENTITY_BAT_TAKEOFF, 1.2f, 0.8f);
        public final String label; public final SoundEvent event; public final float pitch, volume;
        Snd(String l, SoundEvent e, float p, float v) { label = l; event = e; pitch = p; volume = v; }
    }

    public enum Head {
        NONE("Brak"), RAT_EARS("Uszy szczura"), HALO("Aureola"), CROWN("Korona");
        public final String label;
        Head(String l) { label = l; }
    }

    public enum Back {
        NONE("Brak"), RAT_TAIL("Ogon szczura"), CHEESE("Serek na plecach");
        public final String label;
        Back(String l) { label = l; }
    }

    public enum Palette {
        GOLD("Złoty", 0xFFD24A), RED("Czerwony", 0xFF3B3B), CYAN("Błękitny", 0x3BE0FF),
        PURPLE("Fioletowy", 0xB04BFF), GREEN("Zielony", 0x4BFF6A), PINK("Różowy", 0xFF7AC8),
        WHITE("Biały", 0xFFFFFF);
        public final String label; public final int rgb;
        Palette(String l, int c) { label = l; rgb = c; }
    }
}
