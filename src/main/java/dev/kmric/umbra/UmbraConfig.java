package dev.kmric.umbra;

import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;
import java.util.stream.Stream;

public final class UmbraConfig {
    private static final Path CONFIG_PATH = FabricLoader.getInstance().getConfigDir().resolve("umbra.properties");

    public static volatile boolean shaderDiskCache = true;
    public static volatile boolean undergroundShadowCulling = true;
    public static volatile boolean shadowPassSkips = true;
    public static volatile boolean emfFastCompile = true;

    static {
        load();
    }

    private UmbraConfig() {}

    public static void load() {
        if (!Files.exists(CONFIG_PATH)) {
            save();
            return;
        }
        Properties props = new Properties();
        try (InputStream in = Files.newInputStream(CONFIG_PATH)) {
            props.load(in);
            shaderDiskCache = Boolean.parseBoolean(props.getProperty("shaderDiskCache", "true"));
            undergroundShadowCulling = Boolean.parseBoolean(props.getProperty("undergroundShadowCulling", "true"));
            shadowPassSkips = Boolean.parseBoolean(props.getProperty("shadowPassSkips", "true"));
            emfFastCompile = Boolean.parseBoolean(props.getProperty("emfFastCompile", "true"));
        } catch (Exception ignored) {}
    }

    public static void save() {
        Properties props = new Properties();
        props.setProperty("shaderDiskCache", Boolean.toString(shaderDiskCache));
        props.setProperty("undergroundShadowCulling", Boolean.toString(undergroundShadowCulling));
        props.setProperty("shadowPassSkips", Boolean.toString(shadowPassSkips));
        props.setProperty("emfFastCompile", Boolean.toString(emfFastCompile));
        try {
            Files.createDirectories(CONFIG_PATH.getParent());
            try (OutputStream out = Files.newOutputStream(CONFIG_PATH)) {
                props.store(out, "Umbra configuration");
            }
        } catch (IOException ignored) {}
    }

    public static void resetToDefaults() {
        shaderDiskCache = true;
        undergroundShadowCulling = true;
        shadowPassSkips = true;
        emfFastCompile = true;
        save();
    }

    public static long[] getShaderCacheStats() {
        Path cacheDir = FabricLoader.getInstance().getGameDir().resolve("cache").resolve("iris-glsl-cache");
        if (!Files.isDirectory(cacheDir)) {
            return new long[]{0L, 0L};
        }
        long count = 0L;
        long bytes = 0L;
        try (Stream<Path> files = Files.list(cacheDir)) {
            for (Path p : files.toList()) {
                if (Files.isRegularFile(p)) {
                    count++;
                    bytes += Files.size(p);
                }
            }
        } catch (IOException ignored) {}
        return new long[]{count, bytes};
    }

    public static int clearShaderCache() {
        GlslDiskCache.clearMemoryCache();
        VulkanDiscoveryCache.clearMemoryCache();
        Path cacheDir = FabricLoader.getInstance().getGameDir().resolve("cache").resolve("iris-glsl-cache");
        if (!Files.isDirectory(cacheDir)) {
            return 0;
        }
        int deleted = 0;
        try (Stream<Path> files = Files.list(cacheDir)) {
            for (Path p : files.toList()) {
                if (Files.isRegularFile(p)) {
                    Files.deleteIfExists(p);
                    deleted++;
                }
            }
        } catch (IOException ignored) {}
        return deleted;
    }
}
