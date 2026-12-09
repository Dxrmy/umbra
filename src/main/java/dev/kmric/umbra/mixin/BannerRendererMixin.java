package dev.kmric.umbra.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.kmric.umbra.ShadowPassHelper;
import net.minecraft.client.model.Model;
import net.minecraft.client.renderer.OrderedSubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BannerRenderer;
import net.minecraft.client.resources.model.sprite.SpriteGetter;
import net.minecraft.client.resources.model.sprite.SpriteId;
import net.minecraft.world.item.DyeColor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = BannerRenderer.class, remap = false)
public abstract class BannerRendererMixin {

    @Inject(method = "submitPatternLayer", at = @At("HEAD"), cancellable = true, remap = false)
    private static <S> void umbra$skipBannerPatternsInShadowPass(
            SpriteGetter sprites,
            PoseStack poseStack,
            OrderedSubmitNodeCollector collector,
            int light,
            int overlay,
            Model<S> model,
            S state,
            SpriteId sprite,
            DyeColor color,
            CallbackInfo ci
    ) {
        if (ShadowPassHelper.isShadowPass()) {
            ci.cancel();
        }
    }
}
