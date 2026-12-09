package dev.kmric.umbra;

import net.fabricmc.loader.api.FabricLoader;
import net.irisshaders.iris.pipeline.transform.PatchShaderType;
import net.irisshaders.iris.pipeline.transform.PatchedShader;
import net.irisshaders.iris.pipeline.transform.ShaderResourceLayout;
import net.irisshaders.iris.pipeline.transform.Std140Type;

import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.BitSet;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Persistent disk cache for Iris VulkanShaderPatcher.discover(...) across game restarts.
 */
public final class VulkanDiscoveryCache {
    private static final int MAGIC = 0x564B4431; // "VKD1"
    private static final String IRIS_VERSION = FabricLoader.getInstance()
            .getModContainer("iris")
            .map(c -> c.getMetadata().getVersion().getFriendlyString())
            .orElse("unknown");

    private static final Path CACHE_DIR = FabricLoader.getInstance()
            .getGameDir()
            .resolve("cache")
            .resolve("iris-glsl-cache");

    private static final Map<String, PatchedShader> MEM = new ConcurrentHashMap<>();
    private static final ExecutorService WRITER = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "Umbra-Vulkan-Cache-Writer");
        t.setDaemon(true);
        t.setPriority(Thread.MIN_PRIORITY);
        return t;
    });

    private VulkanDiscoveryCache() {}

    public static String computeKey(Map<PatchShaderType, String> sources) {
        if (sources == null || sources.isEmpty()) return null;
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            updateStr(md, "vkd1");
            updateStr(md, IRIS_VERSION);
            for (PatchShaderType t : PatchShaderType.values()) {
                String src = sources.get(t);
                updateStr(md, t.name());
                updateStr(md, src != null ? src : "<null>");
            }
            byte[] digest = md.digest();
            StringBuilder sb = new StringBuilder(digest.length * 2);
            for (byte b : digest) {
                sb.append(Character.forDigit((b >>> 4) & 0xF, 16));
                sb.append(Character.forDigit(b & 0xF, 16));
            }
            return sb.toString();
        } catch (Exception e) {
            return null;
        }
    }

    private static void updateStr(MessageDigest md, String s) {
        byte[] b = s.getBytes(StandardCharsets.UTF_8);
        md.update((byte) (b.length >>> 24));
        md.update((byte) (b.length >>> 16));
        md.update((byte) (b.length >>> 8));
        md.update((byte) b.length);
        md.update(b);
    }

    public static PatchedShader get(String key) {
        if (key == null) return null;
        PatchedShader mem = MEM.get(key);
        if (mem != null) return mem;

        Path file = CACHE_DIR.resolve("vkd-" + key + ".bin");
        if (!Files.isRegularFile(file)) return null;

        try (DataInputStream in = new DataInputStream(new BufferedInputStream(Files.newInputStream(file)))) {
            if (in.readInt() != MAGIC) {
                Files.deleteIfExists(file);
                return null;
            }
            PatchedShader ps = readPatchedShader(in);
            if (ps != null) MEM.put(key, ps);
            return ps;
        } catch (Exception e) {
            try { Files.deleteIfExists(file); } catch (Exception ignored) {}
            return null;
        }
    }

    public static void clearMemoryCache() { MEM.clear(); }

    public static void putAsync(String key, PatchedShader ps) {
        if (key == null || ps == null || ps.samplers() != null) return;
        MEM.put(key, ps);
        WRITER.execute(() -> writeToDisk(key, ps));
    }

    private static void writeToDisk(String key, PatchedShader ps) {
        Path file = CACHE_DIR.resolve("vkd-" + key + ".bin");
        Path tmp = CACHE_DIR.resolve("vkd-" + key + ".tmp");
        try {
            Files.createDirectories(CACHE_DIR);
            try (DataOutputStream out = new DataOutputStream(new BufferedOutputStream(Files.newOutputStream(tmp)))) {
                out.writeInt(MAGIC);
                writePatchedShader(out, ps);
            }
            Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        } catch (Exception e) {
            try { Files.deleteIfExists(tmp); } catch (Exception ignored) {}
        }
    }

    private static void writeStr(DataOutputStream out, String s) throws IOException {
        if (s == null) {
            out.writeInt(-1);
        } else {
            byte[] b = s.getBytes(StandardCharsets.UTF_8);
            out.writeInt(b.length);
            out.write(b);
        }
    }

    private static String readStr(DataInputStream in) throws IOException {
        int len = in.readInt();
        if (len < 0) return null;
        return new String(in.readNBytes(len), StandardCharsets.UTF_8);
    }

    private static void writeUniformMap(DataOutputStream out, Map<String, ShaderResourceLayout.Uniform> map) throws IOException {
        out.writeInt(map.size());
        for (Map.Entry<String, ShaderResourceLayout.Uniform> e : map.entrySet()) {
            writeStr(out, e.getKey());
            ShaderResourceLayout.Uniform u = e.getValue();
            out.writeInt(u.offset());
            Std140Type t = u.type();
            writeStr(out, t.glsl());
            out.writeInt(t.scalarBytes());
            out.writeInt(t.columns());
            out.writeInt(t.rows());
            List<Integer> dims = t.dimensions();
            out.writeInt(dims.size());
            for (int d : dims) out.writeInt(d);
        }
    }

    private static Map<String, ShaderResourceLayout.Uniform> readUniformMap(DataInputStream in) throws IOException {
        int sz = in.readInt();
        Map<String, ShaderResourceLayout.Uniform> map = new LinkedHashMap<>(sz);
        for (int i = 0; i < sz; i++) {
            String k = readStr(in);
            int offset = in.readInt();
            String glsl = readStr(in);
            int sb = in.readInt();
            int cols = in.readInt();
            int rows = in.readInt();
            int dCount = in.readInt();
            List<Integer> dims = new ArrayList<>(dCount);
            for (int j = 0; j < dCount; j++) dims.add(in.readInt());
            map.put(k, new ShaderResourceLayout.Uniform(offset, new Std140Type(glsl, sb, cols, rows, List.copyOf(dims))));
        }
        return Map.copyOf(map);
    }

    private static void writePatchedShader(DataOutputStream out, PatchedShader ps) throws IOException {
        Map<PatchShaderType, String> sources = ps.sources();
        out.writeInt(sources.size());
        for (Map.Entry<PatchShaderType, String> e : sources.entrySet()) {
            out.writeInt(e.getKey().ordinal());
            writeStr(out, e.getValue());
        }

        ShaderResourceLayout layout = ps.layout();
        out.writeBoolean(layout != null);
        if (layout != null) {
            out.writeInt(layout.uniformBufferSize());
            writeUniformMap(out, layout.uniforms());
            writeUniformMap(out, layout.pushUniforms());

            List<ShaderResourceLayout.Descriptor> descs = layout.descriptors();
            out.writeInt(descs.size());
            for (ShaderResourceLayout.Descriptor d : descs) {
                writeStr(out, d.name());
                out.writeInt(d.kind().ordinal());
                writeStr(out, d.type());
                out.writeInt(d.count());
                out.writeInt(d.set());
                out.writeInt(d.binding());
                out.writeBoolean(d.originalBinding() != null);
                if (d.originalBinding() != null) out.writeInt(d.originalBinding());
                Set<PatchShaderType> stages = d.stages();
                out.writeInt(stages.size());
                for (PatchShaderType st : stages) out.writeInt(st.ordinal());
                out.writeInt(d.access().ordinal());
            }
        }

        BitSet wa = ps.writtenAttachments();
        out.writeBoolean(wa != null);
        if (wa != null) {
            byte[] bytes = wa.toByteArray();
            out.writeInt(bytes.length);
            out.write(bytes);
        }
    }

    private static PatchedShader readPatchedShader(DataInputStream in) throws IOException {
        PatchShaderType[] shaderTypes = PatchShaderType.values();
        int srcCount = in.readInt();
        EnumMap<PatchShaderType, String> sources = new EnumMap<>(PatchShaderType.class);
        for (int i = 0; i < srcCount; i++) {
            PatchShaderType t = shaderTypes[in.readInt()];
            String v = readStr(in);
            if (v != null) sources.put(t, v);
        }

        ShaderResourceLayout layout = null;
        if (in.readBoolean()) {
            int uboSize = in.readInt();
            Map<String, ShaderResourceLayout.Uniform> uniforms = readUniformMap(in);
            Map<String, ShaderResourceLayout.Uniform> pushUniforms = readUniformMap(in);

            ShaderResourceLayout.Kind[] kinds = ShaderResourceLayout.Kind.values();
            ShaderResourceLayout.Access[] accesses = ShaderResourceLayout.Access.values();
            int dCount = in.readInt();
            List<ShaderResourceLayout.Descriptor> descs = new ArrayList<>(dCount);
            for (int i = 0; i < dCount; i++) {
                String name = readStr(in);
                ShaderResourceLayout.Kind kind = kinds[in.readInt()];
                String type = readStr(in);
                int count = in.readInt();
                int set = in.readInt();
                int binding = in.readInt();
                Integer origBinding = in.readBoolean() ? in.readInt() : null;
                int sCount = in.readInt();
                EnumSet<PatchShaderType> stages = EnumSet.noneOf(PatchShaderType.class);
                for (int j = 0; j < sCount; j++) stages.add(shaderTypes[in.readInt()]);
                ShaderResourceLayout.Access access = accesses[in.readInt()];
                descs.add(new ShaderResourceLayout.Descriptor(name, kind, type, count, set, binding, origBinding, stages, access));
            }
            layout = new ShaderResourceLayout(uboSize, uniforms, List.copyOf(descs), pushUniforms);
        }

        BitSet wa = null;
        if (in.readBoolean()) {
            int bLen = in.readInt();
            wa = BitSet.valueOf(in.readNBytes(bLen));
        }

        return new PatchedShader(sources, layout, null, wa);
    }
}
