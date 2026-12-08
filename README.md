# Umbra

Client-side Fabric 26.3 optimizer for Iris shaders and shadow passes, with zero visual changes.

## Features
- **Iris GLSL & Vulkan Disk Cache**: Caches `TransformPatcher` and `VulkanShaderPatcher.discover` results to `cache/iris-glsl-cache/` with deterministic keys and 256 MB LRU pruning, eliminating dimension-switch and startup shader compile stalls.
- **Shadow-Pass Culling**: Culls underground (`skyLight == 0`) entities/block entities and non-shadow-caster entities (`ExperienceOrb`, `AreaEffectCloud`, `Marker`, `Interaction`, `TextDisplay`, `LightningBolt`, `FishingHook`, `LeashFenceKnotEntity`) from the shadow pass when the shaderpack doesn't use voxelization.
- **Shadow-Pass Layer Skips**: Skips sign text, banner patterns, armor glints/trims, map rendering, end portal cubes, emissive eyes/swirls, nametags, beacon beams, and optional mod shadow layers (`ETF`, `SkinLayers3D`, `WaveyElytra`, `Punchy`, `VisualHealth`, `Nuit`).
- **EMF Optimization**: Fast affine matrix `EMFCube.compile()`, per-bone `animate()` deduplication, and shadow-pass pose reuse.
- **ModMenu Config**: Toggle cache, underground culling, shadow skips, and EMF fast-compile, or clear the shader disk cache in-game.
