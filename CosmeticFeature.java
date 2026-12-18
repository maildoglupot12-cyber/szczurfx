package pl.szczury.szczurfx;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.model.ModelPart;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.feature.FeatureRenderer;
import net.minecraft.client.render.entity.feature.FeatureRendererContext;
import net.minecraft.client.render.entity.model.PlayerEntityModel;
import net.minecraft.client.render.entity.state.PlayerEntityRenderState;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Identifier;

public class CosmeticFeature extends FeatureRenderer<PlayerEntityRenderState, PlayerEntityModel> {
    private static final Identifier TEXTURE = Identifier.of("szczurfx", "textures/entity/cosmetics.png");

    private final ModelPart parts = CosmeticParts.build();

    public CosmeticFeature(FeatureRendererContext<PlayerEntityRenderState, PlayerEntityModel> ctx) {
        super(ctx);
    }

    /** Kosmetyki widzisz tylko na sobie (mod jest po stronie klienta). */
    private static boolean isSelf(PlayerEntityRenderState s) {
        ClientPlayerEntity p = MinecraftClient.getInstance().player;
        if (p == null) return false;
        double dx = s.x - p.getX(), dy = s.y - p.getY(), dz = s.z - p.getZ();
        return dx * dx + dy * dy + dz * dz < 1.0;
    }

    @Override
    public void render(MatrixStack m, VertexConsumerProvider vp, int light,
                       PlayerEntityRenderState s, float limbAngle, float limbDistance) {
        FxConfig c = FxConfig.I;
        if (c.head == FxData.Head.NONE && c.back == FxData.Back.NONE) return;
        if (!isSelf(s)) return;

        VertexConsumer vc = vp.getBuffer(RenderLayer.getEntityCutoutNoCull(TEXTURE));
        int ov = OverlayTexture.DEFAULT_UV;

        // głowa
        if (c.head != FxData.Head.NONE) {
            m.push();
            getContextModel().head.rotate(m);
            switch (c.head) {
                case RAT_EARS -> {
                    parts.getChild("ear_l").render(m, vc, light, ov);
                    parts.getChild("ear_r").render(m, vc, light, ov);
                }
                case HALO -> parts.getChild("halo").render(m, vc, 15728880, ov);
                case CROWN -> parts.getChild("crown").render(m, vc, 15728880, ov);
                default -> {}
            }
            m.pop();
        }

        // plecy
        if (c.back != FxData.Back.NONE) {
            m.push();
            getContextModel().body.rotate(m);
            switch (c.back) {
                case RAT_TAIL -> {
                    ModelPart seg = parts.getChild("tail0");
                    float sway = (float) Math.sin(s.age * 0.12f) * 0.25f;
                    seg.yaw = sway * 0.5f;
                    for (int i = 1; i < 6; i++) {
                        seg = seg.getChild("tail" + i);
                        seg.yaw = sway * (0.6f + i * 0.1f);
                    }
                    parts.getChild("tail0").render(m, vc, light, ov);
                }
                case CHEESE -> parts.getChild("cheese").render(m, vc, light, ov);
                default -> {}
            }
            m.pop();
        }
    }
}
