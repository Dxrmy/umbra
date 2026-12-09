package dev.kmric.umbra.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.kmric.umbra.ShadowPassHelper;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.AbstractEndPortalRenderer;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.core.Direction;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Collection;

@Mixin(value = AbstractEndPortalRenderer.class, remap = false)
public abstract class AbstractEndPortalRendererMixin {

    @Inject(
        method = "submitCube(Ljava/util/Collection;Lnet/minecraft/client/renderer/rendertype/RenderType;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;)V",
        at = @At("HEAD"),
        cancellable = true,
        remap = false
    )
    private static void umbra$skipEndPortalInShadowPass(
            Collection<Direction> faces,
            RenderType renderType,
            PoseStack poseStack,
            SubmitNodeCollector collector,
            CallbackInfo ci
    ) {
        if (ShadowPassHelper.isShadowPass()) {
            ci.cancel();
        }
    }
}
