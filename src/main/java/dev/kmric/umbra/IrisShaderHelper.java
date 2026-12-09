package dev.kmric.umbra;

import net.fabricmc.loader.api.FabricLoader;
import net.irisshaders.iris.api.v0.IrisApi;
import net.irisshaders.iris.shadows.ShadowRenderingState;

public final class IrisShaderHelper {
    private static final boolean IRIS_LOADED = FabricLoader.getInstance().isModLoaded("iris");

    private IrisShaderHelper() {}

    public static boolean shouldSkipNuitSkybox() {
        return IRIS_LOADED
                && (ShadowRenderingState.areShadowsCurrentlyBeingRendered()
                || IrisApi.getInstance().isShaderPackInUse());
    }
}
