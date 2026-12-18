package pl.szczury.szczurfx;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.ingame.InventoryScreen;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import pl.szczury.szczurfx.FxData.*;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.function.Consumer;
import java.util.function.Function;

/** Własne, rysowane ręcznie menu: zakładki, "chipy" wyboru, podgląd postaci, animacje. */
public class FxScreen extends Screen {
    private static final int W = 390, H = 310;
    private static final String[] TABS = {"Efekty", "Dźwięki", "Kosmetyki", "Kolor"};

    private record Hit(int x, int y, int w, int h, Runnable action) {}

    private final List<Hit> hits = new ArrayList<>();
    private final Map<String, Float> hover = new HashMap<>();
    private final long openTime = System.currentTimeMillis();
    private int tab = 0;
    private float tabAnim = 0f;
    private float gAlpha = 1f, uiScale = 1f, lmx, lmy;

    public FxScreen() {
        super(Text.literal("Szczur FX"));
    }

    @Override
    public boolean shouldPause() { return false; }

    // ------------------------------------------------------------ helpers

    private int al(int argb, float m) {
        int a = (int) (((argb >>> 24) & 0xFF) * m * gAlpha);
        a = Math.max(0, Math.min(255, a));
        return (a << 24) | (argb & 0xFFFFFF);
    }

    private static int rgb(int c) { return 0xFF000000 | (c & 0xFFFFFF); }

    private static int mix(int a, int b, float t) {
        t = Math.max(0f, Math.min(1f, t));
        int r = (int) (((a >> 16) & 255) * (1 - t) + ((b >> 16) & 255) * t);
        int g = (int) (((a >> 8) & 255) * (1 - t) + ((b >> 8) & 255) * t);
        int bl = (int) ((a & 255) * (1 - t) + (b & 255) * t);
        return 0xFF000000 | (r << 16) | (g << 8) | bl;
    }

    private boolean over(int x, int y, int w, int h) {
        return lmx >= x && lmx < x + w && lmy >= y && lmy < y + h;
    }

    private float hov(String key, boolean target) {
        float cur = hover.getOrDefault(key, 0f);
        cur += ((target ? 1f : 0f) - cur) * 0.3f;
        hover.put(key, cur);
        return cur;
    }

    /** Prostokąt z zaokrąglonymi rogami. */
    private void rr(DrawContext c, int x, int y, int w, int h, int r, int color) {
        r = Math.min(r, Math.min(w, h) / 2);
        c.fill(x + r, y, x + w - r, y + h, color);
        c.fill(x, y + r, x + r, y + h - r, color);
        c.fill(x + w - r, y + r, x + w, y + h - r, color);
        for (int i = 0; i < r; i++) {
            double dy = r - i - 0.5;
            int dx = (int) Math.round(r - Math.sqrt(Math.max(0, r * r - dy * dy)));
            c.fill(x + dx, y + i, x + r, y + i + 1, color);
            c.fill(x + w - r, y + i, x + w - dx, y + i + 1, color);
            c.fill(x + dx, y + h - i - 1, x + r, y + h - i, color);
            c.fill(x + w - r, y + h - i - 1, x + w - dx, y + h - i, color);
        }
    }

    private void glow(DrawContext c, int x, int y, int w, int h, int r, int color, int layers, float strength) {
        for (int i = layers; i >= 1; i--) {
            rr(c, x - i, y - i, w + i * 2, h + i * 2, r + i, al((color & 0xFFFFFF) | 0xFF000000, strength / i));
        }
    }

    // ------------------------------------------------------------ widgets

    private void chip(DrawContext c, int x, int y, int w, int h, String text, boolean selected,
                      String key, int accent, long now, Runnable action) {
        boolean ov = over(x, y, w, h);
        float hv = hov(key, ov);
        if (selected) {
            float pulse = (float) (Math.sin(now / 280.0) * 0.5 + 0.5);
            glow(c, x, y, w, h, 4, accent, 2, 0.22f + pulse * 0.12f);
            rr(c, x, y, w, h, 4, al(mix(accent, 0x000000, 0.25f), 1f));
            rr(c, x + 1, y + 1, w - 2, h / 2, 3, al(mix(accent, 0xFFFFFF, 0.18f + hv * 0.1f) & 0x00FFFFFF | 0xFF000000, 0.55f));
            c.drawTextWithShadow(textRenderer, text, x + 6, y + (h - 8) / 2, al(0xFFFFFFFF, 1f));
        } else {
            rr(c, x, y, w, h, 4, al(mix(0xFF1B2138, 0xFF2B3558, hv), 1f));
            if (hv > 0.02f) rr(c, x, y + h - 1, w, 1, 0, al(mix(accent, 0xFFFFFF, 0.2f), hv * 0.8f));
            c.drawTextWithShadow(textRenderer, text, x + 6, y + (h - 8) / 2, al(mix(0xFFA9B6D8, 0xFFFFFFFF, hv), 1f));
        }
        hits.add(new Hit(x, y, w, h, action));
    }

    private <E extends Enum<E>> int chips(DrawContext c, int x, int y, int maxW, String label, E[] vals,
                                          Function<E, String> name, E cur, Consumer<E> set, int accent, long now) {
        c.drawTextWithShadow(textRenderer, label, x, y, al(0xFF7F93C4, 1f));
        y += 12;
        int cx = x, cy = y;
        for (E v : vals) {
            String s = name.apply(v);
            int w = textRenderer.getWidth(s) + 12;
            if (cx + w > x + maxW) { cx = x; cy += 18; }
            final E vv = v;
            chip(c, cx, cy, w, 15, s, v == cur, label + s, accent, now, () -> set.accept(vv));
            cx += w + 4;
        }
        return cy + 15 + 9;
    }

    private void button(DrawContext c, int x, int y, int w, int h, String text, int accent, boolean primary, Runnable action) {
        boolean ov = over(x, y, w, h);
        float hv = hov("btn" + text, ov);
        int base = primary ? mix(accent, 0x000000, 0.35f) : 0xFF222A47;
        int top = primary ? mix(accent, 0xFFFFFF, 0.1f) : 0xFF2E3960;
        if (primary) glow(c, x, y, w, h, 5, accent, 3, 0.10f + hv * 0.18f);
        rr(c, x, y, w, h, 5, al(mix(base, top, hv), 1f));
        rr(c, x + 1, y + 1, w - 2, h / 2 - 1, 4, al(0xFFFFFFFF, 0.07f + hv * 0.08f));
        c.drawCenteredTextWithShadow(textRenderer, text, x + w / 2, y + (h - 8) / 2, al(0xFFFFFFFF, 1f));
        hits.add(new Hit(x, y, w, h, action));
    }

    // ------------------------------------------------------------ render

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        super.render(ctx, mouseX, mouseY, delta);   // tło (rozmycie) rysuje Screen
        hits.clear();

        long now = System.currentTimeMillis();
        float t = Math.min(1f, (now - openTime) / 260f);
        float ease = 1f - (1f - t) * (1f - t) * (1f - t);
        gAlpha = ease;
        int oy = (int) ((1f - ease) * 16f);

        uiScale = Math.min(1f, Math.min((height - 8) / (float) H, (width - 8) / (float) W));
        lmx = (float) ((mouseX - width / 2.0) / uiScale + width / 2.0);
        lmy = (float) ((mouseY - height / 2.0) / uiScale + height / 2.0);

        FxConfig cfg = FxConfig.I;
        int accent = rgb(cfg.color.rgb);

        ctx.getMatrices().push();
        ctx.getMatrices().translate(width / 2f, height / 2f, 0f);
        ctx.getMatrices().scale(uiScale, uiScale, 1f);
        ctx.getMatrices().translate(-width / 2f, -height / 2f, 0f);

        int x = (width - W) / 2, y = (height - H) / 2 + oy;

        // panel + poświata
        glow(ctx, x, y, W, H, 8, accent, 5, 0.13f);
        rr(ctx, x, y, W, H, 8, al(0xFF0E1222, 0.97f));
        rr(ctx, x, y, W, 38, 8, al(0xFF171E38, 1f));
        ctx.fill(x, y + 28, x + W, y + 38, al(0xFF171E38, 1f));

        // tytuł z falującym kolorem
        String title = "SZCZUR FX";
        float time = now / 380f;
        ctx.getMatrices().push();
        ctx.getMatrices().translate(x + 16, y + 11, 0f);
        ctx.getMatrices().scale(1.7f, 1.7f, 1f);
        int tx = 0;
        for (int i = 0; i < title.length(); i++) {
            String ch = String.valueOf(title.charAt(i));
            float k = (float) (Math.sin(time + i * 0.55) * 0.5 + 0.5);
            ctx.drawTextWithShadow(textRenderer, ch, tx, 0, al(mix(accent, 0xFFFFFF, k * 0.85f), 1f));
            tx += textRenderer.getWidth(ch);
        }
        ctx.getMatrices().pop();
        String hint = "klawisz K  •  Minecraft 1.21.4";
        ctx.drawTextWithShadow(textRenderer, hint, x + W - 14 - textRenderer.getWidth(hint), y + 15, al(0xFF6F7FAA, 1f));

        // elektryczna linia pod nagłówkiem
        Random er = new Random(now / 80);
        for (int i = 0; i < W; i += 3) {
            int dy = (int) Math.round((er.nextDouble() - 0.5) * 4);
            ctx.fill(x + i, y + 37 + dy, x + i + 3, y + 38 + dy, al(mix(accent, 0xFFFFFF, 0.45f), 0.9f));
        }

        // zakładki
        int tabW = 89, tabH = 22, tabY = y + 46;
        tabAnim += (tab - tabAnim) * 0.25f;
        int pillX = x + 14 + Math.round(tabAnim * (tabW + 2));
        glow(ctx, pillX, tabY, tabW, tabH, 5, accent, 3, 0.15f);
        rr(ctx, pillX, tabY, tabW, tabH, 5, al(mix(accent, 0x000000, 0.4f), 1f));
        rr(ctx, pillX + 1, tabY + 1, tabW - 2, tabH / 2, 4, al(mix(accent, 0xFFFFFF, 0.2f), 0.55f));
        for (int i = 0; i < TABS.length; i++) {
            int tx2 = x + 14 + i * (tabW + 2);
            boolean ov = over(tx2, tabY, tabW, tabH);
            float hv = hov("tab" + i, ov);
            int col = i == tab ? 0xFFFFFFFF : mix(0xFF8795BE, 0xFFFFFFFF, hv);
            ctx.drawCenteredTextWithShadow(textRenderer, TABS[i], tx2 + tabW / 2, tabY + 7, al(col, 1f));
            final int ti = i;
            hits.add(new Hit(tx2, tabY, tabW, tabH, () -> tab = ti));
        }

        // zawartość
        int cx = x + 14, cy = y + 78, cw = W - 28;
        rr(ctx, cx - 4, cy - 4, cw + 8, H - 78 - 38 + 4, 6, al(0xFF121830, 0.9f));
        switch (tab) {
            case 0 -> tabEffects(ctx, cfg, cx + 2, cy + 2, cw - 4, accent, now);
            case 1 -> tabSounds(ctx, cfg, cx + 2, cy + 2, cw - 4, accent, now);
            case 2 -> tabCosmetics(ctx, cfg, cx + 2, cy + 2, cw - 4, accent, now);
            default -> tabColor(ctx, cfg, cx + 2, cy + 2, cw - 4, accent, now);
        }

        // stopka
        int fy = y + H - 32;
        button(ctx, x + 14, fy, 130, 22, "Test efektów", accent, true, FxEngine::test);
        button(ctx, x + W - 14 - 130, fy, 130, 22, "Gotowe", accent, false, this::close);
        String auto = "zapisuje się automatycznie";
        ctx.drawCenteredTextWithShadow(textRenderer, auto, x + W / 2, fy + 7, al(0xFF566494, 1f));

        ctx.getMatrices().pop();
    }

    // ------------------------------------------------------------ zakładki

    private void tabEffects(DrawContext c, FxConfig cfg, int x, int y, int w, int accent, long now) {
        y = chips(c, x, y, w, "Efekt skoku", Jump.values(), e -> e.label, cfg.jump, v -> cfg.jump = v, accent, now);
        y = chips(c, x, y, w, "Efekt krytyka", Crit.values(), e -> e.label, cfg.crit, v -> cfg.crit = v, accent, now);
        chips(c, x, y, w, "Efekt zabicia", Kill.values(), e -> e.label, cfg.kill, v -> cfg.kill = v, accent, now);
    }

    private int soundTarget = 0;

    private void tabSounds(DrawContext c, FxConfig cfg, int x, int y, int w, int accent, long now) {
        int hw = (w - 6) / 2;
        chip(c, x, y, hw, 18, "Dźwięk krytyka", soundTarget == 0, "st0", accent, now, () -> soundTarget = 0);
        chip(c, x + hw + 6, y, hw, 18, "Dźwięk zabicia", soundTarget == 1, "st1", accent, now, () -> soundTarget = 1);
        Snd cur = soundTarget == 0 ? cfg.critSound : cfg.killSound;
        chips(c, x, y + 28, w, "Wybierz dźwięk  (kliknięcie = podgląd)", Snd.values(), e -> e.label, cur,
                v -> {
                    if (soundTarget == 0) cfg.critSound = v; else cfg.killSound = v;
                    FxEngine.playSound(v);
                }, accent, now);
    }

    private void tabCosmetics(DrawContext c, FxConfig cfg, int x, int y, int w, int accent, long now) {
        int left = 196;
        int ny = chips(c, x, y, left, "Nakrycie głowy", Head.values(), e -> e.label, cfg.head, v -> cfg.head = v, accent, now);
        chips(c, x, ny + 6, left, "Plecy", Back.values(), e -> e.label, cfg.back, v -> cfg.back = v, accent, now);

        int px = x + left + 14, pw = w - left - 14, ph = 164;
        glow(c, px, y, pw, ph, 6, accent, 2, 0.18f);
        rr(c, px, y, pw, ph, 6, al(0xFF0A0E1C, 1f));
        c.fillGradient(px + 2, y + 2, px + pw - 2, y + ph - 2, al(0xFF1B2547, 1f), al(0xFF0A0E1C, 1f));
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player != null) {
            InventoryScreen.drawEntity(c, px + 2, y + 2, px + pw - 2, y + ph - 2, 58, 0.0625f, lmx, lmy, mc.player);
        }
        String hint = "podgląd (ruszaj myszką)";
        c.drawCenteredTextWithShadow(textRenderer, hint, px + pw / 2, y + ph + 4, al(0xFF566494, 1f));
    }

    private void tabColor(DrawContext c, FxConfig cfg, int x, int y, int w, int accent, long now) {
        c.drawTextWithShadow(textRenderer, "Kolor efektów i menu", x, y, al(0xFF7F93C4, 1f));
        y += 14;
        Palette[] pal = Palette.values();
        int size = 40, gap = 10;
        int total = pal.length * size + (pal.length - 1) * gap;
        int sx = x + (w - total) / 2;
        for (int i = 0; i < pal.length; i++) {
            Palette p = pal[i];
            int bx = sx + i * (size + gap);
            boolean sel = p == cfg.color;
            boolean ov = over(bx, y, size, size);
            float hv = hov("sw" + i, ov);
            int by = y - Math.round(hv * 3);
            int col = rgb(p.rgb);
            if (sel) {
                float pulse = (float) (Math.sin(now / 250.0) * 0.5 + 0.5);
                glow(c, bx, by, size, size, 6, col, 4, 0.2f + pulse * 0.15f);
                rr(c, bx - 2, by - 2, size + 4, size + 4, 8, al(0xFFFFFFFF, 1f));
            } else if (hv > 0.02f) {
                glow(c, bx, by, size, size, 6, col, 2, 0.15f * hv);
            }
            rr(c, bx, by, size, size, 6, al(col, 1f));
            rr(c, bx + 2, by + 2, size - 4, size / 2 - 2, 4, al(0xFFFFFFFF, 0.22f));
            hits.add(new Hit(bx, y - 3, size, size + 3, () -> cfg.color = p));
        }
        c.drawCenteredTextWithShadow(textRenderer, cfg.color.label, x + w / 2, y + size + 10, al(mix(accent, 0xFFFFFF, 0.3f), 1f));

        int oy = y + size + 36;
        c.drawTextWithShadow(textRenderer, "Inne", x, oy, al(0xFF7F93C4, 1f));
        oy += 12;
        String on = cfg.popup ? "Napis ZABITO na ekranie: włączony" : "Napis ZABITO na ekranie: wyłączony";
        int cw = textRenderer.getWidth(on) + 16;
        chip(c, x, oy, cw, 17, on, cfg.popup, "popup", accent, now, () -> cfg.popup = !cfg.popup);
    }

    // ------------------------------------------------------------ input

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (button == 0) {
            double lx = (mx - width / 2.0) / uiScale + width / 2.0;
            double ly = (my - height / 2.0) / uiScale + height / 2.0;
            for (int i = hits.size() - 1; i >= 0; i--) {
                Hit h = hits.get(i);
                if (lx >= h.x() && lx < h.x() + h.w() && ly >= h.y() && ly < h.y() + h.h()) {
                    h.action().run();
                    MinecraftClient.getInstance().getSoundManager().play(
                            PositionedSoundInstance.master(SoundEvents.ENTITY_EXPERIENCE_ORB_PICKUP, 2.0f, 0.25f));
                    return true;
                }
            }
        }
        return super.mouseClicked(mx, my, button);
    }

    @Override
    public void close() {
        FxConfig.save();
        super.close();
    }
}
