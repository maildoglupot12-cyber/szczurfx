package pl.szczury.szczurfx;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.LivingEntityFeatureRendererRegistrationCallback;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.render.entity.PlayerEntityRenderer;
import net.minecraft.client.util.InputUtil;
import org.lwjgl.glfw.GLFW;

public class SzczurFxClient implements ClientModInitializer {
    private static KeyBinding openMenu;

    @Override
    public void onInitializeClient() {
        FxConfig.load();
        FxEngine.init();
        FxBolt.init();
        FxHud.init();

        openMenu = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.szczurfx.menu", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_K, "key.categories.misc"));

        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            while (openMenu.wasPressed()) {
                mc.setScreen(new FxScreen());
            }
        });

        LivingEntityFeatureRendererRegistrationCallback.EVENT.register((type, renderer, helper, ctx) -> {
            if (renderer instanceof PlayerEntityRenderer pr) {
                helper.register(new CosmeticFeature(pr));
            }
        });
    }
}
