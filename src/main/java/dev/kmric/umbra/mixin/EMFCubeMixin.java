package dev.kmric.umbra.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.kmric.umbra.UmbraConfig;
import net.minecraft.client.model.geom.ModelPart;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Vector3fc;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Fast-path for EMFModelPartCustom$EMFCube.compile():
 * Hoists the affine 4x3 position matrix and 3x3 normal matrix into local registers
 * and eliminates per-cube Vector3f allocation + per-vertex/per-polygon JOML method calls.
 */
@Pseudo
@Mixin(targets = "traben.entity_model_features.models.parts.EMFModelPartCustom$EMFCube", remap = false)
public abstract class EMFCubeMixin {

    @Inject(
        method = "compile(Lcom/mojang/blaze3d/vertex/PoseStack$Pose;Lcom/mojang/blaze3d/vertex/VertexConsumer;III)V",
        at = @At("HEAD"),
        cancellable = true,
        require = 0
    )
    private void umbra$fastCompile(PoseStack.Pose pose, VertexConsumer vertexConsumer, int light, int overlay, int color, CallbackInfo ci) {
        if (!UmbraConfig.emfFastCompile) {
            return;
        }
        ModelPart.Cube self = (ModelPart.Cube) (Object) this;
        ModelPart.Polygon[] polygons = self.polygons;
        if (polygons == null || polygons.length == 0) {
            ci.cancel();
            return;
        }

        Matrix4f mat = pose.pose();
        Matrix3f normMat = pose.normal();

        float m00 = mat.m00(), m10 = mat.m10(), m20 = mat.m20(), m30 = mat.m30();
        float m01 = mat.m01(), m11 = mat.m11(), m21 = mat.m21(), m31 = mat.m31();
        float m02 = mat.m02(), m12 = mat.m12(), m22 = mat.m22(), m32 = mat.m32();

        float n00 = normMat.m00(), n10 = normMat.m10(), n20 = normMat.m20();
        float n01 = normMat.m01(), n11 = normMat.m11(), n21 = normMat.m21();
        float n02 = normMat.m02(), n12 = normMat.m12(), n22 = normMat.m22();

        for (ModelPart.Polygon polygon : polygons) {
            Vector3fc pn = polygon.normal();
            float pnx = pn.x(), pny = pn.y(), pnz = pn.z();
            float nx = n00 * pnx + n10 * pny + n20 * pnz;
            float ny = n01 * pnx + n11 * pny + n21 * pnz;
            float nz = n02 * pnx + n12 * pny + n22 * pnz;

            for (ModelPart.Vertex v : polygon.vertices()) {
                float x = v.x() / 16.0F;
                float y = v.y() / 16.0F;
                float z = v.z() / 16.0F;
                float px = m00 * x + m10 * y + m20 * z + m30;
                float py = m01 * x + m11 * y + m21 * z + m31;
                float pz = m02 * x + m12 * y + m22 * z + m32;
                vertexConsumer.addVertex(px, py, pz, color, v.u(), v.v(), overlay, light, nx, ny, nz);
            }
        }
        ci.cancel();
    }
}
