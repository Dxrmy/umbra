package dev.kmric.umbra;

import net.minecraft.client.model.geom.ModelPart;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

public final class PoseCache {
    private static final int MAX_CACHED_ENTITIES = 512;
    private static final int SHADOW_ONLY_REFRESH_INTERVAL = 4;
    private static final int FLOATS_PER_PART = 9;

    private final Map<UUID, Snapshot> map = new LinkedHashMap<>(64, 0.75f, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<UUID, Snapshot> eldest) {
            return size() > MAX_CACHED_ENTITIES;
        }
    };

    private static final class Snapshot {
        float[] transforms;
        byte[] flags;
        int variant;
        boolean fromMainPass;
        int shadowReuseCount;

        void ensureCapacity(int partCount) {
            int needed = partCount * FLOATS_PER_PART;
            if (transforms == null || transforms.length != needed) {
                transforms = new float[needed];
                flags = new byte[partCount];
            }
        }
    }

    public boolean tryApplyForShadowPass(UUID uuid, int currentVariant, ModelPart[] parts) {
        Snapshot snap = map.get(uuid);
        if (snap == null || snap.variant != currentVariant) return false;
        if (!snap.fromMainPass && snap.shadowReuseCount >= SHADOW_ONLY_REFRESH_INTERVAL) return false;
        if (snap.transforms == null || snap.transforms.length != parts.length * FLOATS_PER_PART) return false;

        float[] t = snap.transforms;
        byte[] f = snap.flags;
        for (int i = 0, j = 0; i < parts.length; i++, j += FLOATS_PER_PART) {
            ModelPart p = parts[i];
            p.x = t[j]; p.y = t[j + 1]; p.z = t[j + 2];
            p.xRot = t[j + 3]; p.yRot = t[j + 4]; p.zRot = t[j + 5];
            p.xScale = t[j + 6]; p.yScale = t[j + 7]; p.zScale = t[j + 8];
            byte fl = f[i];
            p.visible = (fl & 1) != 0;
            p.skipDraw = (fl & 2) != 0;
        }
        snap.shadowReuseCount++;
        return true;
    }

    public void capture(UUID uuid, int currentVariant, boolean fromMainPass, ModelPart[] parts) {
        Snapshot snap = map.get(uuid);
        if (snap == null) {
            snap = new Snapshot();
            map.put(uuid, snap);
        }
        snap.ensureCapacity(parts.length);
        snap.variant = currentVariant;
        snap.fromMainPass = fromMainPass;
        snap.shadowReuseCount = 0;

        float[] t = snap.transforms;
        byte[] f = snap.flags;
        for (int i = 0, j = 0; i < parts.length; i++, j += FLOATS_PER_PART) {
            ModelPart p = parts[i];
            t[j] = p.x; t[j + 1] = p.y; t[j + 2] = p.z;
            t[j + 3] = p.xRot; t[j + 4] = p.yRot; t[j + 5] = p.zRot;
            t[j + 6] = p.xScale; t[j + 7] = p.yScale; t[j + 8] = p.zScale;
            f[i] = (byte) ((p.visible ? 1 : 0) | (p.skipDraw ? 2 : 0));
        }
    }
}
