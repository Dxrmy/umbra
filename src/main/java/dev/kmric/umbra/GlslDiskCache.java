package dev.kmric.umbra;

import net.fabricmc.loader.api.FabricLoader;
import net.irisshaders.iris.pipeline.transform.PatchShaderType;
import net.irisshaders.iris.pipeline.transform.parameter.Parameters;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.security.MessageDigest;
import java.util.EnumMap;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;

public final class GlslDiskCache {
    private static final Logger LOGGER = LoggerFactory.getLogger("iris-glsl-cache");
    private static final int CACHE_MAGIC = 0x49474331; // "IGC1"
    private static final String IRIS_VERSION = FabricLoader.getInstance()
            .getModContainer("iris")
            .map(c -> c.getMetadata().getVersion().getFriendlyString())
            .orElse("unknown");

    private static final Path CACHE_DIR = FabricLoader.getInstance()
            .getGameDir()
            .resolve("cache")
            .resolve("iris-glsl-cache");

    private static final Map<String, EnumMap<PatchShaderType, String>> MEMORY_CACHE = new ConcurrentHashMap<>();
    private static final ExecutorService WRITER = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "Iris-GLSL-Cache-Writer");
        t.setDaemon(true);
        t.setPriority(Thread.MIN_PRIORITY);
        return t;
    });

    private static final AtomicInteger HITS = new AtomicInteger();
    private static final AtomicInteger MISSES = new AtomicInteger();

    static {
        try {
            Files.createDirectories(CACHE_DIR);
            WRITER.execute(GlslDiskCache::pruneCacheIfNeeded);
        } catch (Exception e) {
            LOGGER.warn("Failed to create Iris GLSL cache dir: {}", e.toString());
        }
    }

    private static void pruneCacheIfNeeded() {
        long maxBytes = 256L * 1024L * 1024L;
        long targetBytes = 200L * 1024L * 1024L;
        try (var stream = Files.list(CACHE_DIR)) {
            var files = stream
                    .filter(p -> p.getFileName().toString().endsWith(".bin"))
                    .toList();
            long total = 0L;
            for (Path p : files) {
                try { total += Files.size(p); } catch (Exception ignored) {}
            }
            if (total <= maxBytes) return;
            var sorted = new java.util.ArrayList<>(files);
            sorted.sort(java.util.Comparator.comparingLong(p -> {
                try { return Files.getLastModifiedTime(p).toMillis(); } catch (Exception e) { return 0L; }
            }));
            for (Path p : sorted) {
                if (total <= targetBytes) break;
                try {
                    long sz = Files.size(p);
                    if (Files.deleteIfExists(p)) total -= sz;
                } catch (Exception ignored) {}
            }
        } catch (Exception ignored) {}
    }

    private GlslDiskCache() {}

    public static String computeKey(String name, Map<PatchShaderType, String> inputs, Parameters parameters) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            updateStr(md, "v2");
            updateStr(md, IRIS_VERSION);
            updateStr(md, name != null ? name : "");
            if (parameters != null) {
                updateStr(md, parameters.getClass().getName());
                updateStr(md, parameters.patch != null ? parameters.patch.name() : "");
                updateStr(md, parameters.type != null ? parameters.type.name() : "");
                updateStr(md, parameters.getTextureStage() != null ? parameters.getTextureStage().name() : "");
                updateStr(md, String.valueOf(parameters.getAlphaTest()));
                hashDeterministicFields(md, parameters);
                if (parameters.getTextureMap() != null) {
                    TreeSet<String> sortedTex = new TreeSet<>();
                    parameters.getTextureMap().forEach((k, v) -> sortedTex.add(String.valueOf(k) + "=" + v));
                    for (String s : sortedTex) updateStr(md, s);
                }
                Set<String> overrides = parameters.getTextureOverrides();
                if (overrides != null) {
                    for (String s : new TreeSet<>(overrides)) updateStr(md, s);
                }
            }
            for (PatchShaderType type : PatchShaderType.values()) {
                String src = inputs != null ? inputs.get(type) : null;
                updateStr(md, type.name());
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

    private static void hashDeterministicFields(MessageDigest md, Object obj) {
        Class<?> c = obj.getClass();
        while (c != null && c != Object.class && c != Parameters.class) {
            for (java.lang.reflect.Field f : c.getDeclaredFields()) {
                int mods = f.getModifiers();
                if (java.lang.reflect.Modifier.isStatic(mods)) continue;
                try {
                    f.setAccessible(true);
                    Object val = f.get(obj);
                    updateStr(md, f.getName());
                    if (val == null) {
                        updateStr(md, "<null>");
                    } else if (val instanceof Enum<?> e) {
                        updateStr(md, e.name());
                    } else if (val instanceof Boolean || val instanceof Number || val instanceof String || val instanceof Character) {
                        updateStr(md, String.valueOf(val));
                    } else {
                        String s = String.valueOf(val);
                        // Avoid default Object.toString() containing identity hash codes
                        if (s.contains("@")) {
                            updateStr(md, val.getClass().getName());
                            hashDeterministicFields(md, val);
                        } else {
                            updateStr(md, s);
                        }
                    }
                } catch (Throwable ignored) {}
            }
            c = c.getSuperclass();
        }
    }

    private static void updateStr(MessageDigest md, String s) {
        byte[] bytes = s.getBytes(StandardCharsets.UTF_8);
        md.update((byte) (bytes.length >>> 24));
        md.update((byte) (bytes.length >>> 16));
        md.update((byte) (bytes.length >>> 8));
        md.update((byte) bytes.length);
        md.update(bytes);
    }

    public static EnumMap<PatchShaderType, String> get(String key) {
        if (key == null) return null;
        EnumMap<PatchShaderType, String> mem = MEMORY_CACHE.get(key);
        if (mem != null) {
            HITS.incrementAndGet();
            return new EnumMap<>(mem);
        }
        Path file = CACHE_DIR.resolve(key + ".bin");
        if (!Files.isRegularFile(file)) {
            MISSES.incrementAndGet();
            return null;
        }
        try (DataInputStream in = new DataInputStream(new BufferedInputStream(Files.newInputStream(file)))) {
            if (in.readInt() != CACHE_MAGIC) {
                Files.deleteIfExists(file);
                return null;
            }
            int count = in.readInt();
            EnumMap<PatchShaderType, String> result = new EnumMap<>(PatchShaderType.class);
            PatchShaderType[] values = PatchShaderType.values();
            for (int i = 0; i < count; i++) {
                int ord = in.readInt();
                boolean hasVal = in.readBoolean();
                String val = null;
                if (hasVal) {
                    int len = in.readInt();
                    byte[] data = in.readNBytes(len);
                    val = new String(data, StandardCharsets.UTF_8);
                }
                if (ord >= 0 && ord < values.length && val != null) {
                    result.put(values[ord], val);
                }
            }
            MEMORY_CACHE.put(key, result);
            HITS.incrementAndGet();
            return new EnumMap<>(result);
        } catch (Exception e) {
            try { Files.deleteIfExists(file); } catch (Exception ignored) {}
            MISSES.incrementAndGet();
            return null;
        }
    }

    public static int getHits() { return HITS.get(); }
    public static int getMisses() { return MISSES.get(); }
    public static int getMemoryEntries() { return MEMORY_CACHE.size(); }
    public static void clearMemoryCache() { MEMORY_CACHE.clear(); }

    public static void putAsync(String key, Map<PatchShaderType, String> transformed) {
        if (key == null || transformed == null || transformed.isEmpty()) return;
        EnumMap<PatchShaderType, String> copy = new EnumMap<>(PatchShaderType.class);
        copy.putAll(transformed);
        MEMORY_CACHE.put(key, copy);
        WRITER.execute(() -> writeToDisk(key, copy));
    }

    private static void writeToDisk(String key, EnumMap<PatchShaderType, String> map) {
        Path file = CACHE_DIR.resolve(key + ".bin");
        Path tmp = CACHE_DIR.resolve(key + ".tmp");
        try {
            Files.createDirectories(CACHE_DIR);
            try (DataOutputStream out = new DataOutputStream(new BufferedOutputStream(Files.newOutputStream(tmp)))) {
                out.writeInt(CACHE_MAGIC);
                out.writeInt(map.size());
                for (Map.Entry<PatchShaderType, String> entry : map.entrySet()) {
                    out.writeInt(entry.getKey().ordinal());
                    String val = entry.getValue();
                    if (val == null) {
                        out.writeBoolean(false);
                    } else {
                        out.writeBoolean(true);
                        byte[] bytes = val.getBytes(StandardCharsets.UTF_8);
                        out.writeInt(bytes.length);
                        out.write(bytes);
                    }
                }
            }
            Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        } catch (Exception e) {
            try { Files.deleteIfExists(tmp); } catch (Exception ignored) {}
        }
    }
}
