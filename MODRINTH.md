<div align="center">
  <img width="100%" src="https://raw.githubusercontent.com/Dxrmy/umbra/main/docs/banner.png" alt="Umbra Banner">
</div>

<div align="center">
  <p>
    <b>Umbra</b> is a client-side Fabric optimizer for Iris shaders and shadow passes with zero visual changes.
    It eliminates shader compile stalls on startup and dimension switches, culls non-contributing shadow geometry, skips non-shadow-casting render layers, and speeds up Entity Model Features (EMF) during shadow passes.
  </p>
  <p>
    <img src="https://img.shields.io/badge/Minecraft-26.3-4CAF50?style=for-the-badge&logo=minecraft&logoColor=white" alt="Minecraft 26.3" />
    <img src="https://img.shields.io/badge/Fabric-0.16+-2196F3?style=for-the-badge" alt="Fabric" />
    <img src="https://img.shields.io/badge/Iris-Required-FF9800?style=for-the-badge" alt="Iris Required" />
    <img src="https://img.shields.io/badge/Client--Side-Only-00BCD4?style=for-the-badge" alt="Client-Side Only" />
  </p>
</div>

---

<div align="center">
  <h2>What It Does</h2>
  <p>
    <b>Iris GLSL &amp; Vulkan Disk Cache</b>: caches <code>TransformPatcher</code> and <code>VulkanShaderPatcher.discover</code> outputs to <code>cache/iris-glsl-cache/</code> with deterministic keys and 256 MB LRU pruning, removing startup and dimension-switch shader compile stalls.<br>
    <b>Lossless Shadow-Pass Culling</b>: culls underground (<code>skyLight == 0</code>) entities and block entities plus non-shadow-casters (XP orbs, area effect clouds, markers, interaction entities, text displays, lightning bolts, fishing hooks, leash knots) when the shaderpack does not use voxelization.<br>
    <b>Shadow-Pass Layer Skips</b>: skips sign text, banner patterns, armor glints and trims, map rendering, end portal cubes, emissive eyes/swirls, nametags, beacon beams, and optional mod shadow layers (<code>ETF</code>, <code>3D Skin Layers</code>, <code>WaveyElytra</code>, <code>Punchy</code>, <code>VisualHealth</code>, <code>Nuit</code>).<br>
    <b>EMF Fast Compile &amp; Pose Reuse</b>: fast affine matrix <code>EMFCube.compile()</code>, per-bone <code>animate()</code> deduplication, and shadow-pass pose reuse.<br>
    <b>In-Game Menu (Mod Menu)</b>: toggle every module individually, inspect live GLSL cache hit/miss and disk usage stats, view detected optional mod hooks, or clear the shader cache in-game (saved to <code>config/umbra.properties</code>).
  </p>
</div>

---

<div align="center">
  <h2>Quick Install</h2>
  <p>
    Requires <b>Minecraft 26.3</b>, <b>Fabric Loader (&gt;= 0.16.0)</b>, and <b>Iris</b>.<br>
    <i>(Optional: <b>Mod Menu</b> for the in-game settings &amp; cache status screen.)</i><br><br>
    Download <code>umbra-2.2.0+mc26.3.jar</code> from <a href="https://github.com/Dxrmy/umbra/releases">Releases</a> and drop it into <code>.minecraft/mods/</code>.
  </p>
</div>

---

<details>
<summary><strong>Technical Details &amp; Building from Source</strong></summary>

- `GlslDiskCache` and `VulkanDiscoveryCache` key patched shaders by Iris version + patch parameters and write asynchronously via a background daemon writer with 256 MB LRU pruning.
- `ShadowCullHelper` + `ShadowRendererCullingMixin` cull `skyLight == 0` entities/block entities only when `!packHasVoxelization` and the dimension has sky light.
- `ShadowPassHelper` gates all shadow-layer skips behind `UmbraConfig.shadowPassSkips && ShadowRenderingState.areShadowsCurrentlyBeingRendered()`.
- Compiles with **JDK 25** (`javac --release 25` + `jar`) via `build.ps1`:

```powershell
.\build.ps1
```

</details>
