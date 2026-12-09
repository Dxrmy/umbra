package dev.kmric.umbra.mixin;

import dev.kmric.umbra.PoseCache;
import dev.kmric.umbra.ShadowPassHelper;
import net.minecraft.client.model.geom.ModelPart;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import traben.entity_model_features.EMFManager;
import traben.entity_model_features.models.animation.state.EMFEntityRenderState;
import traben.entity_model_features.models.animation.state.EMFState;
import traben.entity_model_features.models.parts.EMFModelPartRoot;
import traben.entity_model_features.models.parts.EMFModelPartWithState;

import java.util.List;
import java.util.UUID;

@Mixin(value = EMFModelPartRoot.class, remap = false)
public abstract class EMFModelPartRootMixin {

    @Shadow
    private Runnable animation;

    @Shadow
    private long lastMobCountAnimatedOn;

    @Unique
    private ModelPart[] emfsopt$cachedParts;

    @Unique
    private int emfsopt$cachedPartsVariant = Integer.MIN_VALUE;

    @Unique
    private long emfsopt$lastCapturedRenderCount = Long.MIN_VALUE;

    @Unique
    private final PoseCache emfsopt$poseCache = new PoseCache();

    @Unique
    private ModelPart[] emfsopt$getPartsArray(int currentVariant) {
        if (emfsopt$cachedParts == null || emfsopt$cachedPartsVariant != currentVariant) {
            List<ModelPart> list = ((ModelPart) (Object) this).getAllParts();
            emfsopt$cachedParts = list.toArray(new ModelPart[0]);
            emfsopt$cachedPartsVariant = currentVariant;
        }
        return emfsopt$cachedParts;
    }

    @Inject(method = "animate", at = @At("HEAD"), cancellable = true, remap = false)
    private void emfsopt$onAnimateHead(CallbackInfo ci) {
        if (this.animation == null) {
            return;
        }

        // Fast-path: EMFModelPartWithState.render() calls root.animate() for EVERY child bone (10-20x per mob).
        // If this root already animated for the current entityRenderCount, skip immediately in 2 instructions!
        long renderCount = EMFManager.getInstance().entityRenderCount;
        if (this.lastMobCountAnimatedOn == renderCount) {
            ci.cancel();
            return;
        }

        if (!ShadowPassHelper.isShadowPass()) {
            return;
        }

        EMFEntityRenderState state = EMFState.state();
        if (state == null) {
            return;
        }
        UUID uuid = state.uuid();
        if (uuid == null) {
            return;
        }

        int currentVariant = ((EMFModelPartWithState) (Object) this).currentModelVariant;
        ModelPart[] parts = emfsopt$getPartsArray(currentVariant);
        if (emfsopt$poseCache.tryApplyForShadowPass(uuid, currentVariant, parts)) {
            this.lastMobCountAnimatedOn = renderCount;
            this.emfsopt$lastCapturedRenderCount = renderCount;
            ci.cancel();
        }
    }

    @Inject(method = "animate", at = @At("RETURN"), remap = false)
    private void emfsopt$onAnimateReturn(CallbackInfo ci) {
        if (this.animation == null) {
            return;
        }

        // Only capture once per entity render, never 10-20x per child bone
        long renderCount = EMFManager.getInstance().entityRenderCount;
        if (this.emfsopt$lastCapturedRenderCount == renderCount) {
            return;
        }
        this.emfsopt$lastCapturedRenderCount = renderCount;

        EMFEntityRenderState state = EMFState.state();
        if (state == null) {
            return;
        }
        UUID uuid = state.uuid();
        if (uuid == null) {
            return;
        }

        int currentVariant = ((EMFModelPartWithState) (Object) this).currentModelVariant;
        ModelPart[] parts = emfsopt$getPartsArray(currentVariant);
        emfsopt$poseCache.capture(uuid, currentVariant, !ShadowPassHelper.isShadowPass(), parts);
    }

    @Inject(method = "checkIfShouldExpireEntity", at = @At("HEAD"), cancellable = true, remap = false)
    private void emfsopt$skipVariantExpireInShadowPass(EMFEntityRenderState entity, UUID id, CallbackInfo ci) {
        if (ShadowPassHelper.isShadowPass()) {
            ci.cancel();
        }
    }
}
