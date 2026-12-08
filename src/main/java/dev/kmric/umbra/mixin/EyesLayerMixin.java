package dev.kmric.umbra.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.kmric.umbra.ShadowPassHelper;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.layers.EyesLayer;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = EyesLayer.class, remap = false)
public abstract class EyesLayerMixin {

    @Inject(method = "submit", at = @At("HEAD"), cancellable = true, remap = false)
    private void umbra$skipEyesInShadowPass(
            PoseStack poseStack,
            SubmitNodeCollector collector,
            int light,
            EntityRenderState state,
            float yRot,
            float xRot,
            CallbackInfo ci
    ) {
        if (ShadowPassHelper.isShadowPass()) {
            ci.cancel();
        }
    }
}
