package dev.kmric.umbra.mixin;

import dev.kmric.umbra.ShadowPassHelper;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import traben.entity_texture_features.features.texture_handlers.ETFTexture;
import traben.entity_texture_features.utils.ETFUtils2;
import traben.entity_texture_features.utils.URenderTypeToVertexConsumer;

@Mixin(value = ETFUtils2.class, remap = false)
public abstract class ETFEmissiveShadowMixin {

    @Inject(method = "renderEmissive", at = @At("HEAD"), cancellable = true, remap = false)
    private static void umbra$skipEtfEmissiveInShadowPass(
            ETFTexture texture,
            URenderTypeToVertexConsumer bufferProvider,
            ETFUtils2.RenderMethodForOverlay renderMethod,
            CallbackInfoReturnable<Boolean> cir
    ) {
        if (ShadowPassHelper.isShadowPass()) {
            cir.setReturnValue(false);
        }
    }
}
