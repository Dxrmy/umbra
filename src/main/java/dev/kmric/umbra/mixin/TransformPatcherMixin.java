package dev.kmric.umbra.mixin;

import dev.kmric.umbra.GlslDiskCache;
import dev.kmric.umbra.UmbraConfig;
import net.irisshaders.iris.pipeline.transform.PatchShaderType;
import net.irisshaders.iris.pipeline.transform.TransformPatcher;
import net.irisshaders.iris.pipeline.transform.parameter.Parameters;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.EnumMap;
import java.util.Map;

@Mixin(value = TransformPatcher.class, remap = false)
public abstract class TransformPatcherMixin {

    @Unique
    private static final ThreadLocal<String> igc$pendingKey = new ThreadLocal<>();

    @Inject(method = "transformInternal", at = @At("HEAD"), cancellable = true, remap = false)
    private static void igc$checkDiskCache(
            String name,
            Map<PatchShaderType, String> inputs,
            Parameters parameters,
            CallbackInfoReturnable> cir
    ) {
        if (!UmbraConfig.shaderDiskCache) {
            igc$pendingKey.remove();
            return;
        }
        String key = GlslDiskCache.computeKey(name, inputs, parameters);
        EnumMap<PatchShaderType, String> cached = GlslDiskCache.get(key);
        if (cached != null) {
            if (parameters != null) {
                parameters.name = name;
            }
            cir.setReturnValue(cached);
        } else {
            igc$pendingKey.set(key);
        }
    }

    @Inject(method = "transformInternal", at = @At("RETURN"), remap = false)
    private static void igc$storeDiskCache(
            String name,
            Map<PatchShaderType, String> inputs,
            Parameters parameters,
            CallbackInfoReturnable> cir
    ) {
        String key = igc$pendingKey.get();
        igc$pendingKey.remove();
        if (!UmbraConfig.shaderDiskCache || key == null) {
            return;
        }
        Map<PatchShaderType, String> result = cir.getReturnValue();
        if (result != null && !result.isEmpty()) {
            GlslDiskCache.putAsync(key, result);
        }
    }
}
