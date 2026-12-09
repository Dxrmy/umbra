package dev.kmric.umbra.mixin;

import com.mojang.renderpearl.api.buffers.GpuBufferSlice;
import dev.kmric.umbra.IrisShaderHelper;
import me.flashyreese.mods.nuit.SkyboxManager;
import net.minecraft.client.Camera;
import net.minecraft.client.renderer.SkyRenderer;
import org.joml.Matrix4fStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = SkyboxManager.class, remap = false)
public abstract class SkyboxManagerMixin {

    @Inject(method = "renderSkyboxes", at = @At("HEAD"), cancellable = true, remap = false)
    private void nsopt$skipNuitWhenIrisShaderActive(
            SkyRenderer skyRenderer,
            Matrix4fStack modelViewStack,
            float tickDelta,
            Camera camera,
            GpuBufferSlice fogParams,
            CallbackInfo ci
    ) {
        if (IrisShaderHelper.shouldSkipNuitSkybox()) {
            ci.cancel();
        }
    }
}
