package dev.kmric.umbra.gui;

import dev.kmric.umbra.GlslDiskCache;
import dev.kmric.umbra.UmbraConfig;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class UmbraConfigScreen extends Screen {
    private final Screen parent;
    private long[] cacheStats = new long[]{0L, 0L};
    private String noticeText = null;
    private long noticeUntil = 0L;

    public UmbraConfigScreen(Screen parent) {
        super(Component.literal("Umbra Settings"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        this.cacheStats = UmbraConfig.getShaderCacheStats();

        int colW = Math.min(220, Math.max(175, this.width / 2 - 36));
        int leftX = Math.max(20, this.width / 4 - colW / 2);
        int y = 38;
        int h = 18;
        int step = 21;

        var diskCacheBtn = CycleButton.onOffBuilder(UmbraConfig.shaderDiskCache)
                .create(leftX, y, colW, h, Component.literal("Shader Disk Cache"),
                        (b, v) -> UmbraConfig.shaderDiskCache = v);
        diskCacheBtn.setTooltip(Tooltip.create(Component.literal(
                "Persist patched Iris GLSL and Vulkan shader discovery results to disk (256 MB LRU).")));
        this.addRenderableWidget(diskCacheBtn);
        y += step;

        var cullBtn = CycleButton.onOffBuilder(UmbraConfig.undergroundShadowCulling)
                .create(leftX, y, colW, h, Component.literal("Underground Shadow Cull"),
                        (b, v) -> UmbraConfig.undergroundShadowCulling = v);
        cullBtn.setTooltip(Tooltip.create(Component.literal(
                "Cull skyLight == 0 entities/block entities and non-shadow-casters in the shadow pass.")));
        this.addRenderableWidget(cullBtn);
        y += step;

        var skipsBtn = CycleButton.onOffBuilder(UmbraConfig.shadowPassSkips)
                .create(leftX, y, colW, h, Component.literal("Shadow Pass Skips"),
                        (b, v) -> UmbraConfig.shadowPassSkips = v);
        skipsBtn.setTooltip(Tooltip.create(Component.literal(
                "Skip sign text, banner patterns, armor glints/trims, nametags, and emissive layers during shadow passes.")));
        this.addRenderableWidget(skipsBtn);
        y += step;

        var emfBtn = CycleButton.onOffBuilder(UmbraConfig.emfFastCompile)
                .create(leftX, y, colW, h, Component.literal("EMF Fast Cube Compile"),
                        (b, v) -> UmbraConfig.emfFastCompile = v);
        emfBtn.setTooltip(Tooltip.create(Component.literal(
                "Use fast affine matrix compilation and shadow-pass pose reuse for Entity Model Features.")));
        this.addRenderableWidget(emfBtn);
        y += step + 6;

        Button clearBtn = Button.builder(Component.literal("Clear Shader Cache"), b -> {
            int count = UmbraConfig.clearShaderCache();
            this.cacheStats = UmbraConfig.getShaderCacheStats();
            this.noticeText = "Cleared " + count + " cached shader file" + (count == 1 ? "" : "s");
            this.noticeUntil = System.currentTimeMillis() + 4000L;
        }).bounds(leftX, y, colW, h).build();
        clearBtn.setTooltip(Tooltip.create(Component.literal(
                "Delete all cached Iris GLSL files in cache/iris-glsl-cache/.")));
        this.addRenderableWidget(clearBtn);

        int footY = this.height - 26;
        int footW = 96;
        int midX = this.width / 2;
        Button resetBtn = Button.builder(Component.literal("Reset"), b -> {
            UmbraConfig.resetToDefaults();
            this.noticeText = "Reset settings to defaults";
            this.noticeUntil = System.currentTimeMillis() + 3000L;
            this.rebuildWidgets();
        }).bounds(midX - footW - 6, footY, footW, 20).build();
        resetBtn.setTooltip(Tooltip.create(Component.literal("Restore all Umbra settings to defaults.")));
        this.addRenderableWidget(resetBtn);

        this.addRenderableWidget(Button.builder(CommonComponents.GUI_DONE, b -> this.onClose())
                .bounds(midX + 6, footY, footW, 20)
                .build());
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor gfx, int mouseX, int mouseY, float delta) {
        super.extractRenderState(gfx, mouseX, mouseY, delta);
        gfx.centeredText(this.font, this.title, this.width / 2, 10, 0xFFFFFFFF);

        int colW = Math.min(220, Math.max(175, this.width / 2 - 36));
        int leftX = Math.max(20, this.width / 4 - colW / 2);
        gfx.text(this.font, "Optimization Modules", leftX, 26, 0xFFCCCCCC);

        int rightX = this.width / 2 + 12;
        int rightW = Math.min(230, this.width - rightX - 20);
        if (rightW >= 130) {
            int panelY = 38;
            int panelH = Math.max(132, Math.min(186, this.height - 82));
            gfx.fill(rightX - 1, panelY - 1, rightX + rightW + 1, panelY + panelH + 1, 0xFF3A3E48);
            gfx.fill(rightX, panelY, rightX + rightW, panelY + panelH, 0xA010141C);

            int tx = rightX + 8;
            int ty = panelY + 8;
            gfx.text(this.font, "Live Status & Cache", tx, ty, 0xFFFFFFFF);
            ty += 14;

            FabricLoader loader = FabricLoader.getInstance();
            boolean irisLoaded = loader.isModLoaded("iris");
            gfx.text(this.font, "Iris: " + (irisLoaded ? "Detected" : "Not Loaded"),
                    tx, ty, irisLoaded ? 0xFF9EE09E : 0xFFFFB84D);
            ty += 12;

            String sizeMb = String.format(Locale.ROOT, "%.2f MB", this.cacheStats[1] / (1024.0 * 1024.0));
            gfx.text(this.font, "Disk Cache: " + this.cacheStats[0] + " files (" + sizeMb + ")",
                    tx, ty, 0xFF8CE0FF);
            ty += 11;

            gfx.text(this.font, "Memory: " + GlslDiskCache.getMemoryEntries()
                    + "  Hits: " + GlslDiskCache.getHits()
                    + "  Miss: " + GlslDiskCache.getMisses(),
                    tx, ty, 0xFFCCCCCC);
            ty += 15;

            gfx.text(this.font, "Optional Hooks", tx, ty, 0xFFFFFFFF);
            ty += 12;
            List<String> activeHooks = new ArrayList<>();
            if (loader.isModLoaded("entity_model_features")) activeHooks.add("EMF");
            if (loader.isModLoaded("entity_texture_features")) activeHooks.add("ETF");
            if (loader.isModLoaded("skinlayers3d")) activeHooks.add("3D Skin");
            if (loader.isModLoaded("waveyelytra")) activeHooks.add("WaveyElytra");
            if (loader.isModLoaded("punchy")) activeHooks.add("Punchy");
            if (loader.isModLoaded("visual_health")) activeHooks.add("VisualHealth");
            if (loader.isModLoaded("nuit")) activeHooks.add("Nuit");

            String hooksLine = activeHooks.isEmpty() ? "Vanilla + Iris only" : String.join(", ", activeHooks);
            if (this.font.width(hooksLine) > rightW - 16) {
                int split = hooksLine.lastIndexOf(", ", hooksLine.length() / 2 + 6);
                if (split > 0) {
                    gfx.text(this.font, hooksLine.substring(0, split), tx, ty, 0xFF8892A4);
                    ty += 10;
                    gfx.text(this.font, hooksLine.substring(split + 2), tx, ty, 0xFF8892A4);
                } else {
                    gfx.text(this.font, hooksLine, tx, ty, 0xFF8892A4);
                }
            } else {
                gfx.text(this.font, hooksLine, tx, ty, 0xFF8892A4);
            }
            ty += 14;

            gfx.text(this.font, "Config: config/umbra.properties", tx, ty, 0xFF8892A4);
        }

        if (this.noticeText != null && System.currentTimeMillis() < this.noticeUntil) {
            gfx.centeredText(this.font, Component.literal(this.noticeText), this.width / 2, this.height - 39, 0xFF80FF90);
        }
    }

    @Override
    public void onClose() {
        UmbraConfig.save();
        Minecraft.getInstance().setScreenAndShow(this.parent);
    }
}
