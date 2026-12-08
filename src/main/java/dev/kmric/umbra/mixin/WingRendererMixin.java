package dev.kmric.umbra.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.waveyelytra.elytra.render.WingRenderer;
import dev.kmric.umbra.ShadowPassHelper;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.layers.EquipmentLayerRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = WingRenderer.class, remap = false)
public abstract class WingRendererMixin {

    @Inject(method = "submit", at = @At("HEAD"), cancellable = true, remap = false)
    private static void esopt$skipClothWingsInShadowPass(
            PoseStack poseStack,
            SubmitNodeCollector collector,
            int light,
            AvatarRenderState state,
            EquipmentLayerRenderer equipmentRenderer,
            CallbackInfoReturnable<Boolean> cir
    ) {
        if (ShadowPassHelper.isShadowPass()) {
            cir.setReturnValue(false);
        }
    }
}
