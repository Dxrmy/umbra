package dev.kmric.umbra.mixin;

import dev.kmric.umbra.ShadowCullHelper;
import net.caffeinemc.mods.sodium.client.render.SodiumWorldRenderer;
import net.irisshaders.iris.shadows.ShadowRenderer;
import net.minecraft.client.Camera;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.client.renderer.state.level.LevelRenderState;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = ShadowRenderer.class, remap = false)
public abstract class ShadowRendererCullingMixin {

    @Shadow
    private boolean packHasVoxelization;

    @Redirect(
        method = "extractVisibleEntities",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/entity/EntityRenderDispatcher;shouldRender(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/client/renderer/culling/Frustum;DDDF)Z"
        ),
        remap = false
    )
    private boolean umbra$cullShadowEntities(
            EntityRenderDispatcher dispatcher,
            Entity entity,
            Frustum frustum,
            double x,
            double y,
            double z,
            float partialTick
    ) {
        if (ShadowCullHelper.shouldCullEntity(entity, this.packHasVoxelization)) {
            return false;
        }
        return dispatcher.shouldRender(entity, frustum, x, y, z, partialTick);
    }

    @Inject(method = "extractVisibleBlockEntities", at = @At("RETURN"), remap = false)
    private void umbra$cullUndergroundShadowBlockEntities(
            SodiumWorldRenderer worldRenderer,
            float tickDelta,
            Camera camera,
            LevelRenderState levelRenderState,
            boolean lightOnly,
            CallbackInfo ci
    ) {
        if (levelRenderState != null) {
            ShadowCullHelper.cullUndergroundBlockEntities(
                    levelRenderState.blockEntityRenderStates,
                    this.packHasVoxelization
            );
        }
    }
}
