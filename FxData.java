package pl.szczury.szczurfx;

public final class FxData {
    private FxData() {}

    public static <E extends Enum<E>> E next(E e) {
        E[] v = e.getDeclaringClass().getEnumConstants();
        return v[(e.ordinal() + 1) % v.length];
    }

    public enum Jump {
        NONE("Brak"), RING("Kręgi pod nogami"), SPIRAL("Spirala"), FLAME("Płomienie"),
        HEARTS("Serca"), NOTES("Nutki"), CLOUD("Chmurka"), ELECTRIC("Elektryczny krąg");
        public final String label;
        Jump(String l) { label = l; }
    }

    public enum Crit {
        NONE("Brak"), STARS("Gwiazdki"), FLAME("Płomienie"), SPARKS("Iskry"),
        HEARTS("Serca"), NOTES("Nutki"), BURST("Kolorowy wybuch"), MINI_BOLT("Mini piorun");
        public final String label;
        Crit(String l) { label = l; }
    }

    public enum Kill {
        NONE("Brak"), BLUE_BOLT("Niebieski piorun"), BURST("Wybuch"), TOTEM("Totem"), SOULS("Dusze"), FLAME("Ogień"),
        FIREWORK("Fajerwerki"), HEARTS("Serca"), BOLT("Piorun (iskry)"), COLOR("Kolorowy wybuch");
        public final String label;
        Kill(String l) { label = l; }
    }

    public record Layer(String id, float pitch, float vol, int delay) {}

    private static Layer L(String id, float pitch, float vol, int delay) {
        return new Layer(id, pitch, vol, delay);
    }

    /** Dźwięki złożone z warstw (kolejne nuty z opóźnieniem w tickach). Id z rejestru gry. */
    public enum Snd {
        NONE("Brak"),
        BELL("Dzwon", L("block.bell.use", 1.7f, 0.9f, 0), L("block.bell.resonate", 1.7f, 0.5f, 2)),
        BELLS("Dzwonki (arpeggio)", L("block.amethyst_block.chime", 1.0f, 1.0f, 0), L("block.amethyst_block.chime", 1.26f, 1.0f, 2),
                L("block.amethyst_block.chime", 1.5f, 1.0f, 4), L("block.amethyst_block.chime", 2.0f, 1.0f, 6)),
        CRYSTAL("Kryształ", L("block.amethyst_cluster.break", 1.3f, 1.0f, 0), L("block.amethyst_block.resonate", 1.6f, 0.7f, 1)),
        MAGIC("Magia", L("block.enchantment_table.use", 1.6f, 0.8f, 0), L("block.amethyst_block.chime", 1.8f, 0.7f, 2)),
        BEACON("Latarnia", L("block.beacon.power_select", 1.5f, 0.8f, 0)),
        ALLAY("Allay", L("entity.allay.item_given", 1.6f, 0.8f, 0)),
        DING("Ding", L("entity.experience_orb.pickup", 1.6f, 0.8f, 0)),
        CHIME("Dzwoneczek", L("block.amethyst_block.chime", 1.4f, 1.0f, 0)),
        SLASH("Cięcie", L("entity.player.attack.crit", 1.0f, 1.0f, 0)),
        ARROW("Trafienie", L("entity.arrow.hit_player", 1.2f, 0.7f, 0)),
        ANVIL("Kowadło", L("block.anvil.land", 1.5f, 0.4f, 0)),
        SQUEAK("Pisk", L("entity.bat.ambient", 1.8f, 0.8f, 0)),
        TRIDENT("Trójząb", L("item.trident.thunder", 1.4f, 0.5f, 0)),
        BOOM("Sonic boom", L("entity.warden.sonic_boom", 1.5f, 0.3f, 0)),
        LEVELUP("Level up", L("entity.player.levelup", 1.0f, 0.8f, 0)),
        CHALLENGE("Osiągnięcie", L("ui.toast.challenge_complete", 1.0f, 0.6f, 0)),
        THUNDER("Grzmot", L("entity.lightning_bolt.thunder", 1.2f, 0.6f, 0)),
        STORM("Burza", L("entity.lightning_bolt.thunder", 1.0f, 0.7f, 0), L("entity.lightning_bolt.impact", 1.3f, 0.4f, 0),
                L("item.trident.thunder", 1.0f, 0.5f, 1)),
        EPIC("Epicki", L("entity.player.levelup", 1.0f, 0.7f, 0), L("block.bell.use", 1.3f, 0.8f, 3),
                L("block.amethyst_block.chime", 1.8f, 1.0f, 5)),
        FIREWORK("Fajerwerk", L("entity.firework_rocket.blast", 1.0f, 0.8f, 0)),
        TWINKLE("Błysk", L("entity.firework_rocket.twinkle", 1.0f, 0.9f, 0)),
        GROWL("Ryk", L("entity.ender_dragon.growl", 1.5f, 0.5f, 0)),
        WING("Skrzydła", L("entity.bat.takeoff", 1.2f, 0.8f, 0));
        public final String label; public final Layer[] layers;
        Snd(String l, Layer... ls) { label = l; layers = ls; }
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
