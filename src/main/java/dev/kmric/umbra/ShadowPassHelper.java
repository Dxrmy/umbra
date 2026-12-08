package dev.kmric.umbra;

import net.fabricmc.loader.api.FabricLoader;
import net.irisshaders.iris.shadows.ShadowRenderingState;

public final class ShadowPassHelper {
    private static final boolean IRIS_LOADED = FabricLoader.getInstance().isModLoaded("iris");

    private ShadowPassHelper() {}

    public static boolean isShadowPass() {
        return UmbraConfig.shadowPassSkips && IRIS_LOADED && ShadowRenderingState.areShadowsCurrentlyBeingRendered();
    }
}
