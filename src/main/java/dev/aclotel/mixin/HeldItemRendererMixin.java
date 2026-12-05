package dev.aclotel.mixin;

import dev.aclotel.Modules;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.item.HeldItemRenderer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Arm;
import net.minecraft.util.Hand;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(HeldItemRenderer.class)
public final class HeldItemRendererMixin {

    @Inject(method = "renderFirstPersonItem", at = @At("HEAD"))
    private void aclotel$onRenderFirstPersonItem(
            AbstractClientPlayerEntity player, float tickProgress, float pitch,
            Hand hand, float swingProgress, ItemStack item, float equipProgress,
            MatrixStack matrices, VertexConsumerProvider vertexConsumers, int light,
            CallbackInfo ci
    ) {
        if (!Modules.VIEW_MODEL.enabled || !Modules.UI_MODULE.enabled) return;

        boolean isRight = (hand == Hand.MAIN_HAND && player.getMainArm() == Arm.RIGHT)
                || (hand == Hand.OFF_HAND && player.getMainArm() == Arm.LEFT);
        float side = isRight ? 1.0f : -1.0f;

        matrices.translate(0.12f * side, -0.06f, -0.18f);
        matrices.scale(0.85f, 0.85f, 0.85f);
    }
}
