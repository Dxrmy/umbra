package dev.kmric.umbra.mixin;

import dev.kmric.umbra.ShadowPassHelper;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import traben.entity_texture_features.features.state.ETFEntityRenderState;

import java.util.UUID;

@Mixin(targets = "traben.entity_texture_features.features.texture_handlers.ETFTextureVariator$ETFTextureMultiple", remap = false)
public abstract class ETFTextureMultipleMixin {

    @Inject(method = "checkIfShouldExpireEntity", at = @At("HEAD"), cancellable = true, remap = false)
    private void emfsopt$skipTextureExpireInShadowPass(ETFEntityRenderState etfEntity, UUID id, CallbackInfo ci) {
        if (ShadowPassHelper.isShadowPass()) {
            ci.cancel();
        }
    }
}
