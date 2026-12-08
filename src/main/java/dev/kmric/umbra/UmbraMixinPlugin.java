package dev.kmric.umbra;

import net.fabricmc.loader.api.FabricLoader;
import org.objectweb.asm.tree.ClassNode;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;

import java.util.List;
import java.util.Set;

public final class UmbraMixinPlugin implements IMixinConfigPlugin {
    @Override public void onLoad(String mixinPackage) {}
    @Override public String getRefMapperConfig() { return null; }
    @Override public void acceptTargets(Set<String> myTargets, Set<String> otherTargets) {}
    @Override public List<String> getMixins() { return null; }
    @Override public void preApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {}
    @Override public void postApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {}

    @Override
    public boolean shouldApplyMixin(String targetClassName, String mixinClassName) {
        FabricLoader loader = FabricLoader.getInstance();
        boolean iris = loader.isModLoaded("iris");
        if (!iris) {
            return false;
        }

        if (mixinClassName.endsWith("EMFModelPartRootMixin") || mixinClassName.endsWith("EMFCubeMixin")) {
            return loader.isModLoaded("entity_model_features");
        }
        if (mixinClassName.endsWith("ETFTextureMultipleMixin") || mixinClassName.endsWith("ETFEmissiveShadowMixin")) {
            return loader.isModLoaded("entity_texture_features");
        }
        if (mixinClassName.endsWith("SkinLayersShadowMixin")) {
            return loader.isModLoaded("skinlayers3d");
        }
        if (mixinClassName.endsWith("WingRendererMixin")) {
            return loader.isModLoaded("waveyelytra");
        }
        if (mixinClassName.endsWith("ModelPartsParticleSystemMixin")) {
            return loader.isModLoaded("punchy");
        }
        if (mixinClassName.endsWith("DamageOverlayLayerMixin")) {
            return loader.isModLoaded("visual_health");
        }
        if (mixinClassName.endsWith("SkyboxManagerMixin")) {
            return loader.isModLoaded("nuit");
        }
        return true;
    }
}
