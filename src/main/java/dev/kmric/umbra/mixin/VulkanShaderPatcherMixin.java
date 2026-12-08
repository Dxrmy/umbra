package dev.kmric.umbra.mixin;

import dev.kmric.umbra.UmbraConfig;
import dev.kmric.umbra.VulkanDiscoveryCache;
import net.irisshaders.iris.pipeline.transform.PatchShaderType;
import net.irisshaders.iris.pipeline.transform.PatchedShader;
import net.irisshaders.iris.pipeline.transform.vulkan.VulkanShaderPatcher;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Map;

@Mixin(value = VulkanShaderPatcher.class, remap = false)
public abstract class VulkanShaderPatcherMixin {

    @Inject(method = "discover", at = @At("HEAD"), cancellable = true, remap = false)
    private static void umbra$checkVulkanDiscoveryCache(
            Map<PatchShaderType, String> sources,
            CallbackInfoReturnable<PatchedShader> cir
    ) {
        if (!UmbraConfig.shaderDiskCache) {
            return;
        }
        String key = VulkanDiscoveryCache.computeKey(sources);
        PatchedShader cached = VulkanDiscoveryCache.get(key);
        if (cached != null) {
            cir.setReturnValue(cached);
        }
    }

    @Inject(method = "discover", at = @At("RETURN"), remap = false)
    private static void umbra$storeVulkanDiscoveryCache(
            Map<PatchShaderType, String> sources,
            CallbackInfoReturnable<PatchedShader> cir
    ) {
        PatchedShader result = cir.getReturnValue();
        if (result != null) {
            if (!UmbraConfig.shaderDiskCache) {
            return;
        }
        String key = VulkanDiscoveryCache.computeKey(sources);
            VulkanDiscoveryCache.putAsync(key, result);
        }
    }
}
