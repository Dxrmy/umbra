package dev.kmric.umbra.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.kmric.umbra.ShadowPassHelper;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.AbstractSignRenderer;
import net.minecraft.client.renderer.blockentity.state.SignRenderState;
import net.minecraft.world.level.block.entity.SignText;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = AbstractSignRenderer.class, remap = false)
public abstract class AbstractSignRendererMixin {

    @Inject(method = "submitSignText", at = @At("HEAD"), cancellable = true, remap = false)
    private void umbra$skipSignTextInShadowPass(
            SignRenderState state,
            PoseStack poseStack,
            SubmitNodeCollector collector,
            SignText text,
            CallbackInfo ci
    ) {
        if (ShadowPassHelper.isShadowPass()) {
            ci.cancel();
        }
    }
}
