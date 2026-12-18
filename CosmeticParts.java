package pl.szczury.szczurfx;

import net.minecraft.client.model.*;

/**
 * Własne modele kosmetyków budowane z kodu (bez plików .json).
 * Tekstura 64x64: lewy-górny kwadrant = szary, prawy-górny = złoty,
 * lewy-dolny = różowy, prawy-dolny = ser (żółty z dziurami).
 */
public final class CosmeticParts {
    private CosmeticParts() {}

    private static final int GRAY_U = 0, GRAY_V = 0;
    private static final int GOLD_U = 32, GOLD_V = 0;
    private static final int PINK_U = 0, PINK_V = 32;
    private static final int CHEESE_U = 32, CHEESE_V = 32;

    public static ModelPart build() {
        ModelData data = new ModelData();
        ModelPartData root = data.getRoot();

        // ---- uszy szczura (przyczepione do głowy)
        for (int side = -1; side <= 1; side += 2) {
            String n = side < 0 ? "ear_l" : "ear_r";
            ModelPartData ear = root.addChild(n,
                    ModelPartBuilder.create().uv(GRAY_U, GRAY_V).cuboid(-2f, -2f, -0.5f, 4, 4, 1),
                    ModelTransform.of(side * 3.6f, -9.6f, 0.5f, 0f, side * 0.15f, side * 0.45f));
            ear.addChild(n + "_in",
                    ModelPartBuilder.create().uv(PINK_U, PINK_V).cuboid(-1.2f, -1.2f, -0.6f, 2.4f, 2.4f, 0.2f),
                    ModelTransform.NONE);
        }

        // ---- aureola
        ModelPartData halo = root.addChild("halo", ModelPartBuilder.create(), ModelTransform.pivot(0f, -12f, 0f));
        halo.addChild("h_f", ModelPartBuilder.create().uv(GOLD_U, GOLD_V).cuboid(-4f, -0.5f, -4.5f, 8, 1, 1), ModelTransform.NONE);
        halo.addChild("h_b", ModelPartBuilder.create().uv(GOLD_U, GOLD_V).cuboid(-4f, -0.5f, 3.5f, 8, 1, 1), ModelTransform.NONE);
        halo.addChild("h_l", ModelPartBuilder.create().uv(GOLD_U, GOLD_V).cuboid(-4.5f, -0.5f, -3.5f, 1, 1, 7), ModelTransform.NONE);
        halo.addChild("h_r", ModelPartBuilder.create().uv(GOLD_U, GOLD_V).cuboid(3.5f, -0.5f, -3.5f, 1, 1, 7), ModelTransform.NONE);

        // ---- korona
        ModelPartData crown = root.addChild("crown", ModelPartBuilder.create(), ModelTransform.pivot(0f, -8.6f, 0f));
        crown.addChild("c_f", ModelPartBuilder.create().uv(GOLD_U, GOLD_V).cuboid(-4.5f, -1.5f, -4.5f, 9, 2, 1), ModelTransform.NONE);
        crown.addChild("c_b", ModelPartBuilder.create().uv(GOLD_U, GOLD_V).cuboid(-4.5f, -1.5f, 3.5f, 9, 2, 1), ModelTransform.NONE);
        crown.addChild("c_l", ModelPartBuilder.create().uv(GOLD_U, GOLD_V).cuboid(-4.5f, -1.5f, -3.5f, 1, 2, 7), ModelTransform.NONE);
        crown.addChild("c_r", ModelPartBuilder.create().uv(GOLD_U, GOLD_V).cuboid(3.5f, -1.5f, -3.5f, 1, 2, 7), ModelTransform.NONE);
        float[][] spikes = {{-4.5f, -4.5f}, {3.5f, -4.5f}, {-4.5f, 3.5f}, {3.5f, 3.5f}, {-0.5f, -4.5f}, {-0.5f, 3.5f}};
        for (int i = 0; i < spikes.length; i++) {
            crown.addChild("c_s" + i, ModelPartBuilder.create().uv(GOLD_U, GOLD_V)
                    .cuboid(spikes[i][0], -3.5f, spikes[i][1], 1, 2, 1), ModelTransform.NONE);
        }

        // ---- ogon szczura (łańcuch segmentów, przyczepiony do ciała)
        ModelPartData seg = root.addChild("tail0",
                ModelPartBuilder.create().uv(PINK_U, PINK_V).cuboid(-0.5f, -0.5f, 0f, 1, 1, 3),
                ModelTransform.of(0f, 11f, 2f, -0.7f, 0f, 0f));
        for (int i = 1; i < 6; i++) {
            seg = seg.addChild("tail" + i,
                    ModelPartBuilder.create().uv(PINK_U, PINK_V).cuboid(-0.5f, -0.5f, 0f, 1, 1, 3),
                    ModelTransform.of(0f, 0f, 3f, 0.38f, 0f, 0f));
        }

        // ---- serek na plecach
        root.addChild("cheese",
                ModelPartBuilder.create().uv(CHEESE_U, CHEESE_V).cuboid(-3.5f, 1f, 2f, 7, 8, 3),
                ModelTransform.NONE);

        return TexturedModelData.of(data, 64, 64).createModel();
    }
}
