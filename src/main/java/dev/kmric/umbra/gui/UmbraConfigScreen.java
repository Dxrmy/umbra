package dev.kmric.umbra.gui;

import dev.kmric.umbra.UmbraConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;

public class UmbraConfigScreen extends Screen {
    private final Screen parent;
    private Button clearCacheBtn;

    public UmbraConfigScreen(Screen parent) {
        super(Component.literal("Umbra Settings"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        int colW = 220;
        int x = (this.width - colW) / 2;
        int y = Math.max(40, (this.height - 150) / 2);
        int step = 24;

        this.addRenderableWidget(CycleButton.onOffBuilder(UmbraConfig.shaderDiskCache)
            .create(x, y, colW, 20, Component.literal("Shader Disk Cache"), (b, v) -> UmbraConfig.shaderDiskCache = v));
        y += step;

        this.addRenderableWidget(CycleButton.onOffBuilder(UmbraConfig.undergroundShadowCulling)
            .create(x, y, colW, 20, Component.literal("Underground Shadow Cull"), (b, v) -> UmbraConfig.undergroundShadowCulling = v));
        y += step;

        this.addRenderableWidget(CycleButton.onOffBuilder(UmbraConfig.shadowPassSkips)
            .create(x, y, colW, 20, Component.literal("Shadow Pass Skips"), (b, v) -> UmbraConfig.shadowPassSkips = v));
        y += step;

        this.addRenderableWidget(CycleButton.onOffBuilder(UmbraConfig.emfFastCompile)
            .create(x, y, colW, 20, Component.literal("EMF Fast Cube Compile"), (b, v) -> UmbraConfig.emfFastCompile = v));
        y += step + 4;

        this.clearCacheBtn = this.addRenderableWidget(Button.builder(Component.literal("Clear Shader Cache"), b -> {
            int count = UmbraConfig.clearShaderCache();
            b.setMessage(Component.literal("Cleared " + count + " files"));
        }).bounds(x, y, colW, 20).build());
        y += step;

        this.addRenderableWidget(Button.builder(CommonComponents.GUI_DONE, b -> onClose())
            .bounds(x, y, colW, 20)
            .build());
    }

    @Override
    public void onClose() {
        UmbraConfig.save();
        Minecraft.getInstance().setScreenAndShow(this.parent);
    }
}
