package dev.kmric.umbra.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.kmric.umbra.ShadowPassHelper;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import punchy.client.modelparts.ModelPartsParticleSystem;

@Mixin(value = ModelPartsParticleSystem.class, remap = false)
public abstract class ModelPartsParticleSystemMixin {

    @Inject(method = "renderReleasedParticlesInWorld", at = @At("HEAD"), cancellable = true, remap = false)
    private static void psopt$skipInShadowPass(
            Minecraft mc,
            SubmitNodeCollector collector,
            PoseStack poseStack,
            CallbackInfo ci
    ) {
        if (ShadowPassHelper.isShadowPass()) {
            ci.cancel();
        }
    }
}
