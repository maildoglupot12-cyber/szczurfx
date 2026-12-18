package pl.szczury.szczurfx;

import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.RenderTickCounter;

/** Animowany napis "ZABITO" po zabiciu. */
public final class FxHud {
    private FxHud() {}

    public static void init() {
        HudRenderCallback.EVENT.register(FxHud::render);
    }

    private static void render(DrawContext ctx, RenderTickCounter tc) {
        if (!FxConfig.I.popup) return;
        long age = System.currentTimeMillis() - FxEngine.popupStart;
        if (age < 0 || age > 1700) return;
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.options.hudHidden) return;

        float t = age / 1700f;
        int alpha = (int) (255 * (1f - t * t * t));
        if (alpha < 8) return;
        float pop = age < 160 ? (1f - age / 160f) * 1.1f : 0f;
        float scale = 2.6f + pop - t * 0.5f;

        int cx = mc.getWindow().getScaledWidth() / 2;
        int cy = mc.getWindow().getScaledHeight() / 3;
        int main = (alpha << 24) | 0x5CC8FF;
        int shadow = (alpha << 24) | 0xFFFFFF;

        ctx.getMatrices().push();
        ctx.getMatrices().translate(cx, cy, 0);
        ctx.getMatrices().scale(scale, scale, 1f);
        ctx.drawCenteredTextWithShadow(mc.textRenderer, "ZABITO", 0, 0, age < 120 ? shadow : main);
        ctx.getMatrices().pop();

        if (!FxEngine.popupName.isEmpty()) {
            ctx.drawCenteredTextWithShadow(mc.textRenderer, FxEngine.popupName, cx, cy + 26, (alpha << 24) | 0xBFE6FF);
        }
    }
}
