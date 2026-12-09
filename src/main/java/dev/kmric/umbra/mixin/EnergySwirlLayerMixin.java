package dev.kmric.umbra.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.kmric.umbra.ShadowPassHelper;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.layers.EnergySwirlLayer;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = EnergySwirlLayer.class, remap = false)
public abstract class EnergySwirlLayerMixin {

    @Inject(method = "submit", at = @At("HEAD"), cancellable = true, remap = false)
    private void umbra$skipEnergySwirlInShadowPass(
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
