package dev.kmric.umbra;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.AreaEffectCloud;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.Interaction;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.Marker;
import net.minecraft.world.entity.decoration.LeashFenceKnotEntity;
import net.minecraft.world.entity.projectile.FishingHook;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.phys.AABB;

import java.util.Iterator;
import java.util.List;

/**
 * Mathematically lossless shadow-pass culling for Iris ShadowRenderer.
 * Skips entities and block entities that cannot affect the sun/moon shadow map:
 *  1. Non-shadow-casting entity types (XP orbs, text displays, markers, etc.)
 *  2. Underground/enclosed entities & block entities with skyLight == 0
 *     (only when shaderpack has no voxelization and dimension has sky light).
 */
public final class ShadowCullHelper {
    private static final ThreadLocal<BlockPos.MutableBlockPos> MUTABLE_POS =
            ThreadLocal.withInitial(BlockPos.MutableBlockPos::new);

    private ShadowCullHelper() {}

    public static boolean shouldCullEntity(Entity entity, boolean packHasVoxelization) {
        if (!UmbraConfig.undergroundShadowCulling || entity == null) {
            return false;
        }
        // 1. Non-shadow-casting entity types (no opaque shadow geometry)
        if (entity instanceof ExperienceOrb
                || entity instanceof AreaEffectCloud
                || entity instanceof Marker
                || entity instanceof Interaction
                || entity instanceof Display.TextDisplay
                || entity instanceof LightningBolt
                || entity instanceof FishingHook
                || entity instanceof LeashFenceKnotEntity) {
            return true;
        }

        // 2. Underground / enclosed skylight == 0 culling (only when no voxelization & dimension has sky light)
        if (packHasVoxelization) {
            return false;
        }
        ClientLevel level = Minecraft.getInstance().level;
        if (level == null || !level.dimensionType().hasSkyLight()) {
            return false;
        }

        AABB box = entity.getBoundingBox();
        int bx = Mth.floor((box.minX + box.maxX) * 0.5);
        int bz = Mth.floor((box.minZ + box.maxZ) * 0.5);
        int minY = Mth.floor(box.minY);
        int maxY = Mth.floor(box.maxY);

        BlockPos.MutableBlockPos pos = MUTABLE_POS.get();
        pos.set(bx, minY, bz);
        if (level.getBrightness(LightLayer.SKY, pos) > 0) {
            return false;
        }
        if (maxY != minY) {
            pos.set(bx, maxY, bz);
            if (level.getBrightness(LightLayer.SKY, pos) > 0) {
                return false;
            }
        }
        // Check one block above head for entities right under a thin lip/gap
        pos.set(bx, maxY + 1, bz);
        return level.getBrightness(LightLayer.SKY, pos) == 0;
    }

    public static void cullUndergroundBlockEntities(List<BlockEntityRenderState> states, boolean packHasVoxelization) {
        if (!UmbraConfig.undergroundShadowCulling || packHasVoxelization || states == null || states.isEmpty()) {
            return;
        }
        ClientLevel level = Minecraft.getInstance().level;
        if (level == null || !level.dimensionType().hasSkyLight()) {
            return;
        }

        BlockPos.MutableBlockPos pos = MUTABLE_POS.get();
        Iterator<BlockEntityRenderState> it = states.iterator();
        while (it.hasNext()) {
            BlockEntityRenderState state = it.next();
            BlockPos bp = state.blockPos;
            if (bp == null) continue;
            pos.set(bp.getX(), bp.getY(), bp.getZ());
            if (level.getBrightness(LightLayer.SKY, pos) == 0) {
                pos.set(bp.getX(), bp.getY() + 1, bp.getZ());
                if (level.getBrightness(LightLayer.SKY, pos) == 0) {
                    it.remove();
                }
            }
        }
    }
}
