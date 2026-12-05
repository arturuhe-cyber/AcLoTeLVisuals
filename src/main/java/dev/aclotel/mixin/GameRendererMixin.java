package dev.aclotel.mixin;

import dev.aclotel.Modules;
import net.minecraft.client.render.GameRenderer;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(GameRenderer.class)
public final class GameRendererMixin {

    @Inject(method = "getBasicProjectionMatrix", at = @At("RETURN"), cancellable = true)
    private void aclotel$onProjectionMatrix(float fovDegrees, CallbackInfoReturnable<Matrix4f> cir) {
        if (!Modules.ASPECT_RATIO.enabled || !Modules.UI_MODULE.enabled) return;

        Matrix4f matrix = new Matrix4f(cir.getReturnValue());
        // Растягиваем кадр по горизонтали (эффект 4:3 / 16:10)
        float stretch = Modules.aspectValue / 1.77f;
        matrix.scale(stretch, 1.0f, 1.0f);
        cir.setReturnValue(matrix);
    }
}
