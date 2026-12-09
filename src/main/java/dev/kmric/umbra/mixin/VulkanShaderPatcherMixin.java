package dev.kmric.umbra.mixin;

import dev.kmric.umbra.UmbraConfig;
import dev.kmric.umbra.VulkanDiscoveryCache;
import net.irisshaders.iris.pipeline.transform.PatchShaderType;
import net.irisshaders.iris.pipeline.transform.PatchedShader;
import net.irisshaders.iris.pipeline.transform.vulkan.VulkanShaderPatcher;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Map;

@Mixin(value = VulkanShaderPatcher.class, remap = false)
public abstract class VulkanShaderPatcherMixin {

    @Unique
    private static final ThreadLocal<String> umbra$pendingKey = new ThreadLocal<>();

    @Inject(method = "discover", at = @At("HEAD"), cancellable = true, remap = false)
    private static void umbra$checkVulkanDiscoveryCache(
            Map<PatchShaderType, String> sources,
            CallbackInfoReturnable<PatchedShader> cir
    ) {
        if (!UmbraConfig.shaderDiskCache) {
            umbra$pendingKey.remove();
            return;
        }
        String key = VulkanDiscoveryCache.computeKey(sources);
        PatchedShader cached = VulkanDiscoveryCache.get(key);
        if (cached != null) {
            cir.setReturnValue(cached);
        } else {
            umbra$pendingKey.set(key);
        }
    }

    @Inject(method = "discover", at = @At("RETURN"), remap = false)
    private static void umbra$storeVulkanDiscoveryCache(
            Map<PatchShaderType, String> sources,
            CallbackInfoReturnable<PatchedShader> cir
    ) {
        String key = umbra$pendingKey.get();
        umbra$pendingKey.remove();
        if (!UmbraConfig.shaderDiskCache || key == null) {
            return;
        }
        PatchedShader result = cir.getReturnValue();
        if (result != null) {
            VulkanDiscoveryCache.putAsync(key, result);
        }
    }
}
