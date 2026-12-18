package pl.szczury.szczurfx;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;
import pl.szczury.szczurfx.FxData.*;

import java.util.function.Supplier;

public class FxScreen extends Screen {
    public FxScreen() {
        super(Text.literal("Szczur FX"));
    }

    private void cycle(int x, int y, String name, Supplier<String> value, Runnable advance) {
        addDrawableChild(ButtonWidget.builder(Text.literal(name + ": " + value.get()), b -> {
            advance.run();
            b.setMessage(Text.literal(name + ": " + value.get()));
        }).dimensions(x, y, 180, 20).build());
    }

    @Override
    protected void init() {
        FxConfig c = FxConfig.I;
        int lx = width / 2 - 185, rx = width / 2 + 5, y = height / 4;
        int step = 24;

        cycle(lx, y, "Efekt skoku", () -> c.jump.label, () -> c.jump = FxData.next(c.jump));
        cycle(lx, y + step, "Efekt krytyka", () -> c.crit.label, () -> c.crit = FxData.next(c.crit));
        cycle(lx, y + step * 2, "Efekt zabicia", () -> c.kill.label, () -> c.kill = FxData.next(c.kill));
        cycle(lx, y + step * 3, "Kolor efektów", () -> c.color.label, () -> c.color = FxData.next(c.color));

        cycle(rx, y, "Dźwięk krytyka", () -> c.critSound.label, () -> c.critSound = FxData.next(c.critSound));
        cycle(rx, y + step, "Dźwięk zabicia", () -> c.killSound.label, () -> c.killSound = FxData.next(c.killSound));
        cycle(rx, y + step * 2, "Nakrycie głowy", () -> c.head.label, () -> c.head = FxData.next(c.head));
        cycle(rx, y + step * 3, "Plecy", () -> c.back.label, () -> c.back = FxData.next(c.back));

        addDrawableChild(ButtonWidget.builder(Text.literal("Test efektów"), b -> FxEngine.test())
                .dimensions(width / 2 - 100, y + step * 4 + 10, 200, 20).build());
        addDrawableChild(ButtonWidget.builder(Text.literal("Gotowe"), b -> close())
                .dimensions(width / 2 - 100, y + step * 5 + 10, 200, 20).build());
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        super.render(ctx, mouseX, mouseY, delta);
        ctx.drawCenteredTextWithShadow(textRenderer, title, width / 2, height / 4 - 24, 0xFFFFFF);
    }

    @Override
    public void close() {
        FxConfig.save();
        super.close();
    }
}
