package pl.szczury.szczurfx;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;
import pl.szczury.szczurfx.FxData.*;

import java.nio.file.Files;
import java.nio.file.Path;

public class FxConfig {
    public Jump jump = Jump.RING;
    public Crit crit = Crit.MINI_BOLT;
    public Kill kill = Kill.BLUE_BOLT;
    public Snd critSound = Snd.BELL;
    public Snd killSound = Snd.STORM;
    public Head head = Head.RAT_EARS;
    public Back back = Back.RAT_TAIL;
    public Palette color = Palette.CYAN;
    public boolean popup = true;

    public static FxConfig I = new FxConfig();

    private static Path path() {
        return FabricLoader.getInstance().getConfigDir().resolve("szczurfx.json");
    }

    public static void load() {
        try {
            if (Files.exists(path())) {
                FxConfig c = new Gson().fromJson(Files.readString(path()), FxConfig.class);
                if (c != null) I = c;
            }
        } catch (Exception e) {
            I = new FxConfig();
        }
    }

    public static void save() {
        try {
            Files.writeString(path(), new GsonBuilder().setPrettyPrinting().create().toJson(I));
        } catch (Exception ignored) {}
    }
}
