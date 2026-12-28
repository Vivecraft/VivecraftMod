package org.vivecraft.client_vr.menuworlds;

import com.google.common.collect.Streams;
import com.mojang.blaze3d.buffers.Std140Builder;
import com.mojang.blaze3d.buffers.Std140SizeCalculator;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.*;
import com.mojang.math.Axis;
import com.mojang.renderpearl.api.GpuFormat;
import com.mojang.renderpearl.api.buffers.GpuBuffer;
import com.mojang.renderpearl.api.buffers.GpuBufferSlice;
import com.mojang.renderpearl.api.commands.RenderPass;
import com.mojang.renderpearl.api.device.GpuDevice;
import com.mojang.renderpearl.api.pipeline.IndexType;
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;
import com.mojang.renderpearl.api.textures.*;
import it.unimi.dsi.fastutil.objects.Reference2ObjectOpenHashMap;
import net.minecraft.client.renderer.BindGroupLayouts;
import net.minecraft.client.CloudStatus;
import net.minecraft.client.Minecraft;
import net.minecraft.client.TextureFilteringMethod;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.block.*;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.renderer.chunk.ChunkSectionLayer;
import net.minecraft.client.renderer.chunk.ChunkSectionLayerGroup;
import net.minecraft.client.renderer.fog.FogData;
import net.minecraft.client.renderer.fog.FogRenderer;
import net.minecraft.client.renderer.pipeline.RenderPipelines;
import net.minecraft.client.renderer.pipeline.variant.ParticleRenderPipelineVariant;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.renderer.texture.TextureHandle;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.client.resources.model.ModelManager;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.Vec3i;
import net.minecraft.data.AtlasIds;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.FluidTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.util.Util;
import net.minecraft.world.attribute.*;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.MoonPhase;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.dimension.DimensionType;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.material.FogType;
import net.minecraft.world.phys.Vec3;
import org.apache.commons.lang3.tuple.Pair;
import org.joml.*;
import org.lwjgl.system.MemoryStack;
import org.vivecraft.client.extensions.SectionBufferBuilderExtension;
import org.vivecraft.client.utils.ClientUtils;
import org.vivecraft.client_vr.ClientDataHolderVR;
import org.vivecraft.client_vr.extensions.OptionInstanceExtension;
import org.vivecraft.client_vr.settings.VRSettings;
import org.vivecraft.common.utils.MathUtils;
import org.vivecraft.mod_compat_vr.iris.IrisHelper;
import org.vivecraft.mod_compat_vr.optifine.OptifineHelper;
import org.vivecraft.mod_compat_vr.sodium.SodiumHelper;

import javax.annotation.Nullable;
import java.io.InputStream;
import java.lang.Math;
import java.nio.ByteBuffer;
import java.util.*;
import java.util.Random;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedQueue;

public class MenuWorldRenderer {
    private static final Identifier SUN_LOCATION = Identifier.withDefaultNamespace(
        "sun");
    private static final Identifier END_SKY_LOCATION = Identifier.withDefaultNamespace(
        "textures/environment/end_sky.png");
    private static final Identifier END_LIGHT_LOCATION = Identifier.withDefaultNamespace(
        "end_flash");
    private static final Vector3f END_FLASH_SKY_LIGHT_COLOR = new Vector3f(0.9f, 0.5f, 1.0f);

    private static final Identifier FORCEFIELD_LOCATION = Identifier.withDefaultNamespace(
        "textures/misc/forcefield.png");

    private static final Identifier RAIN_LOCATION = Identifier.withDefaultNamespace(
        "textures/environment/rain.png");

    private static final Identifier SNOW_LOCATION = Identifier.withDefaultNamespace(
        "textures/environment/snow.png");

    private final Minecraft mc;
    private FakeBlockAccess blockAccess;
    private EnvironmentAttributeSystem environmentAttributes;
    private final GpuTexture lightMap;
    public final GpuTextureView lightMapView;
    private final MappableRingBuffer lightMapUbo;
    private final GpuBuffer globalSettingsUbo;
    private boolean lightmapUpdateNeeded;
    private float blockLightRedFlicker;
    private int waterVisionTime;

    public int ticks = 0;
    public long time = 1000;
    public boolean fastTime;
    private HashMap<ChunkSectionLayer, List<Pair<Integer, GpuBuffer>>> vertexBuffers;
    private int lastMaxAnisotropy = -1;
    private GpuSampler chunkLayerSampler;
    private GpuBuffer starVBO;
    private int starIndexCount;
    private GpuBuffer skyVBO;
    private GpuBuffer endSkyVBO;
    private GpuBuffer sunVBO;
    private GpuBuffer moonVBO;
    private GpuBuffer sunriseVBO;
    private final MappableRingBuffer skyOccluderUbo = new MappableRingBuffer(() -> "Sky occluder UBO",
        GpuBuffer.USAGE_MAP_WRITE | GpuBuffer.USAGE_UNIFORM, new Std140SizeCalculator().putFloat().putFloat().get());
    private boolean hasSkyOccluder;
    private float lastOccluderEndAngle;
    private float lastOccluderStartAngle;
    private GpuBuffer endFlashVBO;
    private EndFlashState endFlashState;
    private GpuBuffer weatherBuffer;
    private final RenderSystem.AutoStorageIndexBuffer quadIndices = RenderSystem.getSequentialBuffer(
        PrimitiveTopology.QUADS);
    private int renderDistance;
    private int renderDistanceChunks;
    public final MenuFogRenderer fogRenderer;
    public Set<TextureAtlasSprite> animatedSprites;
    private final Random rand;
    private boolean ready;
    private int skyFlashTime;
    private float rainLevel;
    private float thunderLevel;

    private float worldRotation;

    private final Map<EnvironmentAttribute<?>, ValueProbe<?>> valueProbes = new Reference2ObjectOpenHashMap<>();
    private final SpatialAttributeInterpolator biomeInterpolator = new SpatialAttributeInterpolator();

    private final float[] rainSizeX = new float[1024];
    private final float[] rainSizeZ = new float[1024];

    private CompletableFuture<FakeBlockAccess> getWorldTask;

    public int renderMaxTime = 40;
    public Vec3i segmentSize = new Vec3i(64, 64, 64);

    private boolean building = false;
    private boolean reenableShaders = false;
    private long buildStartTime;
    private Map<BlockPos, Map<Pair<ChunkSectionLayer, BlockPos>, SectionBufferBuilder>> bufferBuilders;
    private Map<BlockPos, BlockPos.MutableBlockPos> currentPositions;
    private Map<BlockPos, Integer> blockCounts;
    private Map<BlockPos, Long> renderTimes;
    private final List<CompletableFuture<Void>> builderFutures = new ArrayList<>();
    private final Queue<Thread> builderThreads = new ConcurrentLinkedQueue<>();
    private Throwable builderError;

    private static boolean FIRST_RENDER_DONE;

    // chunk section each uploaded buffer belongs to
    private final Map<GpuBuffer, BlockPos> sectionOrigins = new HashMap<>();

    private boolean rendering = false;

    public MenuWorldRenderer() {
        this.mc = Minecraft.getInstance();

        this.lightMap = RenderSystem.getDevice().createTexture("MenuWOrld Light Texture",
            GpuTexture.USAGE_COPY_DST | GpuTexture.USAGE_TEXTURE_BINDING | GpuTexture.USAGE_RENDER_ATTACHMENT,
            GpuFormat.RGBA8_UNORM,
            16, 16, 1, 1);
        this.lightMapView = RenderSystem.getDevice().createTextureView(this.lightMap);
        RenderSystem.getDevice().createCommandEncoder().clearColorTexture(this.lightMap, MathUtils.WHITE_SOLID);
        this.lightMapUbo = new MappableRingBuffer(() -> "Menuworld Lightmap UBO",
            GpuBuffer.USAGE_UNIFORM | GpuBuffer.USAGE_MAP_WRITE,
            new Std140SizeCalculator().putFloat().putFloat().putFloat().putFloat().putFloat().putFloat().putVec3()
                .putVec3().putVec3().putVec3().get());
        this.globalSettingsUbo = RenderSystem.getDevice()
            .createBuffer(() -> "Menuworld Global Settings UBO", GpuBuffer.USAGE_COPY_DST | GpuBuffer.USAGE_UNIFORM,
                GlobalSettingsUniform.UBO_SIZE);

        this.fogRenderer = new MenuFogRenderer(this);
        this.rand = new Random();
        this.rand.nextInt(); // toss some bits in the bin
    }

    public void init() {
        if (ClientDataHolderVR.getInstance().vrSettings.menuWorldSelection == VRSettings.MenuWorld.NONE) {
            VRSettings.LOGGER.info("Vivecraft: Main menu worlds disabled.");
            return;
        }

        try {
            VRSettings.LOGGER.info("Vivecraft: MenuWorlds: Initializing main menu world renderer...");
            loadRenderers();
            this.getWorldTask = CompletableFuture.supplyAsync(() -> {
                try (InputStream inputStream = MenuWorldDownloader.getRandomWorld()) {
                    VRSettings.LOGGER.info("Vivecraft: MenuWorlds: Loading world data...");
                    return inputStream != null ? MenuWorldExporter.loadWorld(inputStream) : null;
                } catch (Exception e) {
                    VRSettings.LOGGER.error(
                        "Vivecraft: Exception thrown when loading main menu world, falling back to old menu room.", e);
                    return null;
                }
            }, Util.backgroundExecutor());
        } catch (Exception e) {
            VRSettings.LOGGER.error(
                "Vivecraft: Exception thrown when initializing main menu world renderer, falling back to old menu room.",
                e);
        }
    }

    public void checkTask() {
        if (this.getWorldTask == null || !this.getWorldTask.isDone()) {
            return;
        }

        try {
            FakeBlockAccess world = this.getWorldTask.get();
            if (world != null) {
                setWorld(world);
                prepare();
            } else {
                VRSettings.LOGGER.warn("Vivecraft: Failed to load any main menu world, falling back to old menu room");
            }
        } catch (Exception e) {
            VRSettings.LOGGER.error("Vivecraft: error starting menuworld building:", e);
        } finally {
            this.getWorldTask = null;
        }
    }

    public void render(Matrix4fStack poseStack) {
        this.rendering = true;

        // temporarily disable fabulous to render the menu world
        boolean usingImprovedTransparency = this.mc.options.improvedTransparency().get();
        if (usingImprovedTransparency) {
            ((OptionInstanceExtension<Boolean>) (Object) this.mc.options.improvedTransparency()).vivecraft$setWithoutUpdate(
                false);
        }

        this.updateGlobalSettings();
        this.updateSkyOccluder();

        poseStack.pushMatrix();

        // rotate World
        poseStack.rotate(Axis.YP.rotationDegrees(this.worldRotation));

        // small offset to center on source block, and add the partial block offset, this shouldn't be too noticeable on the fog
        poseStack.translate(-0.5F, -Mth.frac(this.blockAccess.getGround()), -0.5F);

        // not sure why this needs to be rotated twice, but it works
        Vec3 offset = new Vec3(0.5, -Mth.frac(this.blockAccess.getGround()), 0.5)
            .yRot(this.worldRotation * Mth.DEG_TO_RAD);
        Vec3 eyePosition = getEyePos().add(offset).yRot(-this.worldRotation * Mth.DEG_TO_RAD);

        this.fogRenderer.setFog(FogRenderer.FogMode.WORLD);

        renderSky(poseStack, eyePosition);

        int maxAnisotropy = this.mc.options.textureFiltering().get() == TextureFilteringMethod.ANISOTROPIC ?
            this.mc.options.maxAnisotropyValue() : 1;
        if (maxAnisotropy != this.lastMaxAnisotropy) {
            this.lastMaxAnisotropy = maxAnisotropy;
            if (this.chunkLayerSampler != null) {
                this.chunkLayerSampler.close();
                this.chunkLayerSampler = null;
            }
        }

        if (this.chunkLayerSampler == null) {
            this.chunkLayerSampler = RenderSystem.getDevice()
                .createSampler(AddressMode.CLAMP_TO_EDGE, AddressMode.CLAMP_TO_EDGE, FilterMode.LINEAR,
                    FilterMode.LINEAR, maxAnisotropy, OptionalDouble.empty());
        }

        renderChunkLayer(ChunkSectionLayerGroup.OPAQUE);

        float cloudHeight = this.getValue(EnvironmentAttributes.CLOUD_HEIGHT, ClientUtils.getCurrentPartialTick());
        if (OptifineHelper.isOptifineLoaded()) {
            cloudHeight += (float) (OptifineHelper.getCloudHeight() * 128.0);
        }

        if (eyePosition.y + this.blockAccess.getGround() + this.blockAccess.getMinY() < cloudHeight) {
            renderClouds(eyePosition.x,
                eyePosition.y + this.blockAccess.getGround() + this.blockAccess.getMinY(),
                eyePosition.z);
        }

        renderChunkLayer(ChunkSectionLayerGroup.TRANSLUCENT);

        if (eyePosition.y + this.blockAccess.getGround() + this.blockAccess.getMinY() >= cloudHeight) {
            renderClouds(eyePosition.x,
                eyePosition.y + this.blockAccess.getGround() + this.blockAccess.getMinY(),
                eyePosition.z);
        }

        renderSnowAndRain(eyePosition.x, 0, eyePosition.z);

        poseStack.popMatrix();
        ((OptionInstanceExtension<Boolean>) (Object) this.mc.options.improvedTransparency()).vivecraft$setWithoutUpdate(
            usingImprovedTransparency);
        this.fogRenderer.setFog(FogRenderer.FogMode.NONE);
        this.rendering = false;
    }

    private void renderChunkLayer(ChunkSectionLayerGroup group) {
        List<Pair<ChunkSectionLayer, Pair<Integer, GpuBuffer>>> draws = new ArrayList<>();
        List<DynamicGpuData.ChunkSectionInfo> infos = new ArrayList<>();
        int texelSize = BindGroupLayouts.TERRAIN_VERTEX_TEXEL_FORMAT.blockSize();
        int maxIndices = 0;
        for (ChunkSectionLayer layer : group.layers()) {
            for (Pair<Integer, GpuBuffer> buffer : this.vertexBuffers.get(layer)) {
                draws.add(Pair.of(layer, buffer));
                maxIndices = Math.max(maxIndices, buffer.getLeft());
                // the faces are at the start of the buffer, the baked quads follow after them
                int bakedStart = buffer.getLeft() / 6 * layer.vertexBufferFaceSize();
                BlockPos section = this.sectionOrigins.get(buffer.getRight());
                infos.add(new DynamicGpuData.ChunkSectionInfo(section.getX(), section.getY(), section.getZ(), 1.0F, 0,
                    bakedStart / texelSize));
            }
        }
        if (draws.isEmpty()) {
            return;
        }

        // buffers can't be written while a render pass is open, so prepare everything first
        GpuTextureView blockAtlas = this.mc.getTextureManager().getTexture(TextureAtlas.LOCATION_BLOCKS)
            .textureView();
        GpuBufferSlice terrainTransformUbo = RenderSystem.getDynamicUniforms()
            .writeTerrainTransform(RenderSystem.getModelViewMatrixCopy(), blockAtlas.getWidth(0),
                blockAtlas.getHeight(0));

        boolean multiDraw = this.mc.levelRenderer.isChunkRenderingUsingMultiDrawIndirect();

        GpuBufferSlice instancedSections = null;
        GpuBufferSlice[] separateSections = null;
        if (multiDraw) {
            instancedSections = RenderSystem.getDynamicUniforms().writeChunkSectionsInstanced(infos);
        } else {
            separateSections = RenderSystem.getDynamicUniforms()
                .writeChunkSections(infos.toArray(new DynamicGpuData.ChunkSectionInfo[0]));
        }

        RenderSystem.AutoStorageIndexBuffer autoStorageIndexBuffer = RenderSystem.getSequentialBuffer(
            PrimitiveTopology.QUADS);
        GpuBuffer indexBuffer = autoStorageIndexBuffer.getBuffer(maxIndices);

        try (RenderPass renderPass = RenderSystem.getDevice().createCommandEncoder().createRenderPass(
            () -> "Menuworld: Terrain",
            RenderPassLayouts.COLOR_DEPTH,
            this.mc.gameRenderer.mainRenderTarget.getColorTextureView(), Optional.empty(),
            this.mc.gameRenderer.mainRenderTarget.getDepthTextureView(), OptionalDouble.empty()))
        {
            for (int i = 0; i < draws.size(); i++) {
                ChunkSectionLayer layer = draws.get(i).getLeft();
                Pair<Integer, GpuBuffer> buffer = draws.get(i).getRight();

                RenderSystem.bindDefaultUniforms(renderPass);
                renderPass.setPipeline(
                    RenderSystem.getCompiledPipeline(layer.pipeline(multiDraw, false, false, false, null, false),
                        renderPass.activeSubpass()));
                renderPass.setUniform("TerrainUniform", terrainTransformUbo);
                if (multiDraw) {
                    renderPass.setVertexBuffer(0, instancedSections);
                } else {
                    renderPass.setUniform("ChunkSection", separateSections[i]);
                }
                renderPass.setUniform("TerrainVertexBuffer", buffer.getRight().slice());
                renderPass.setUniform("Sampler2", this.lightMapView,
                    RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR));
                renderPass.setUniform("Sampler0", blockAtlas, this.chunkLayerSampler);
                renderPass.setIndexBuffer(indexBuffer, autoStorageIndexBuffer.type());
                // with multi draw the section data is picked by the instance index
                renderPass.drawIndexed(buffer.getLeft(), 1, 0, 0, multiDraw ? i : 0);
            }
        }
    }

    public boolean isRendering() {
        return this.rendering;
    }

    public void prepare() {
        if (this.vertexBuffers == null && !this.building) {
            VRSettings.LOGGER.info("Vivecraft: MenuWorlds: Building geometry...");

            // random offset to make the player fly
            if (this.rand.nextInt(1000) == 0) {
                this.blockAccess.setGroundOffset(100);
            }
            this.fastTime = new Random().nextInt(10) == 0;

            this.animatedSprites = ConcurrentHashMap.newKeySet();
            this.blockCounts = new ConcurrentHashMap<>();
            this.renderTimes = new ConcurrentHashMap<>();
            if (IrisHelper.isLoaded() && IrisHelper.isShaderActive() && IrisHelper.hasIssuesWithMenuWorld()) {
                VRSettings.LOGGER.info("Vivecraft: Temporarily disabling shaders to build Menuworld.");
                this.reenableShaders = true;
                ClientUtils.addChatMessage(Component.translatable("vivecraft.messages.menuworldshaderdisable"));
                IrisHelper.setShadersActive(false);
            }

            try {
                this.vertexBuffers = new HashMap<>();
                this.bufferBuilders = new HashMap<>();
                this.currentPositions = new HashMap<>();
                for (ChunkSectionLayer layer : ChunkSectionLayer.values()) {
                    this.vertexBuffers.put(layer, new LinkedList<>());
                }

                for (int x = -this.blockAccess.getXSize() / 2;
                     x < this.blockAccess.getXSize() / 2; x += this.segmentSize.getX()) {
                    for (int y = (int) -this.blockAccess.getGround(); y < this.blockAccess.getYSize() -
                        (int) this.blockAccess.getGround(); y += this.segmentSize.getY()) {
                        for (int z = -this.blockAccess.getZSize() / 2;
                             z < this.blockAccess.getZSize() / 2; z += this.segmentSize.getZ()) {
                            BlockPos pos = new BlockPos(x, y, z);
                            Map<Pair<ChunkSectionLayer, BlockPos>, SectionBufferBuilder> bufferMap = new HashMap<>();

                            this.bufferBuilders.put(pos, bufferMap);
                            this.currentPositions.put(pos, pos.mutable());
                        }
                    }
                }
            } catch (OutOfMemoryError e) {
                VRSettings.LOGGER.error(
                    "Vivecraft: OutOfMemoryError while building main menu world. Low system memory or 32-bit Java?", e);
                destroy();
                return;
            } catch (NullPointerException e) {
                VRSettings.LOGGER.error("Vivecraft: Something canceled menu world building while preparing", e);
                destroy();
                return;
            }

            this.buildStartTime = ClientUtils.milliTime();
            this.building = true;
        }
    }

    private static BlockPos sectionOrigin(float x, float y, float z) {
        return new BlockPos(Mth.floor(x) & ~15, Mth.floor(y) & ~15, Mth.floor(z) & ~15);
    }

    private SectionBufferBuilder getOrBeginLayer(
        Map<Pair<ChunkSectionLayer, BlockPos>, SectionBufferBuilder> startedLayers, ChunkSectionLayer layer,
        BlockPos section)
    {
        Pair<ChunkSectionLayer, BlockPos> key = Pair.of(layer, section);
        SectionBufferBuilder builder = startedLayers.get(key);
        if (builder == null) {

            boolean wasSkipping = false;
            if (IrisHelper.isLoaded()) {
                wasSkipping = IrisHelper.getSkipBufferExtension();
                IrisHelper.setSkipBufferExtension(true);
            }

            // 32768 yields most efficient memory use for some reason
            builder = new SectionBufferBuilder(new ByteBufferBuilder(32768),
                PrimitiveTopology.QUADS, layer);

            if (!wasSkipping && IrisHelper.isLoaded()) {
                IrisHelper.setSkipBufferExtension(false);
            }
            startedLayers.put(key, builder);
        }
        return builder;
    }

    public boolean isBuilding() {
        return this.building;
    }

    public void buildNext() {
        if (!this.builderFutures.stream().allMatch(CompletableFuture::isDone) || this.builderError != null) {
            return;
        }
        this.builderFutures.clear();

        if (this.currentPositions.entrySet().stream().allMatch(entry -> entry.getValue().getY() >=
            Math.min(this.segmentSize.getY() + entry.getKey().getY(),
                this.blockAccess.getYSize() - (int) this.blockAccess.getGround())))
        {
            finishBuilding();
            return;
        }

        long startTime = ClientUtils.milliTime();
        for (var entry : this.bufferBuilders.entrySet()) {
            if (this.currentPositions.get(entry.getKey()).getY() <
                Math.min(this.segmentSize.getY() + entry.getKey().getY(),
                    this.blockAccess.getYSize() - (int) this.blockAccess.getGround()))
            {
                if (FIRST_RENDER_DONE || !SodiumHelper.isLoaded() ||
                    !SodiumHelper.hasIssuesWithParallelBlockBuilding())
                {
                    // generate the data in parallel
                    this.builderFutures.add(
                        CompletableFuture.runAsync(() -> buildGeometry(entry.getKey(), startTime, this.renderMaxTime),
                            Util.backgroundExecutor()));
                } else {
                    // generate first data in series to avoid weird class loading error
                    buildGeometry(entry.getKey(), startTime, this.renderMaxTime);
                    if (this.blockCounts.getOrDefault(entry.getKey(), 0) > 0) {
                        FIRST_RENDER_DONE = true;
                    }
                }
            }
        }

        CompletableFuture.allOf(this.builderFutures.toArray(new CompletableFuture[0]))
            .thenRunAsync(this::handleError, Util.backgroundExecutor());
    }

    private void buildGeometry(BlockPos offset, long startTime, int maxTime) {
        if (ClientUtils.milliTime() - startTime >= maxTime) {
            return;
        }

        this.builderThreads.add(Thread.currentThread());
        long realStartTime = ClientUtils.milliTime();

        try {
            PoseStack thisPose = new PoseStack();
            int renderDistSquare = (this.renderDistance + 1) * (this.renderDistance + 1);
            ModelManager modelManager = this.mc.getModelManager();
            FluidRenderer fluidRenderer = new FluidRenderer(modelManager.getFluidStateModelSet());
            ModelBlockRenderer blockRenderer = new ModelBlockRenderer(this.mc.options.ambientOcclusion().get(), true,
                this.mc.getBlockColors());
            BlockPos.MutableBlockPos pos = this.currentPositions.get(offset);
            RandomSource randomSource = RandomSource.create();

            BlockQuadOutput quadOutput = (x, y, z, quad, instance) -> {
                BlockPos section = sectionOrigin(x, y, z);
                SectionBufferBuilder builder = this.getOrBeginLayer(this.bufferBuilders.get(offset),
                    quad.materialInfo().layer(), section);
                builder.addQuad(x - section.getX(), y - section.getY(), z - section.getZ(), quad, instance);
            };
            FluidRenderer.Output fluidOutput = (layer, x, y, z, quad, color, brightness, lightCoords) -> {
                BlockPos section = sectionOrigin(x, y, z);
                SectionBufferBuilder builder = this.getOrBeginLayer(this.bufferBuilders.get(offset), layer, section);
                builder.addFluidQuad(x - section.getX(), y - section.getY(), z - section.getZ(), quad, color,
                    brightness, lightCoords);
            };

            int count = 0;
            while (
                ClientUtils.milliTime() - startTime < maxTime && pos.getY() <
                    Math.min(this.segmentSize.getY() + offset.getY(),
                        this.blockAccess.getYSize() - (int) this.blockAccess.getGround()) && this.building) {
                // only build blocks not obscured by fog
                if (Mth.abs(pos.getY()) <= this.renderDistance + 1 &&
                    Mth.lengthSquared(pos.getX(), pos.getZ()) <= renderDistSquare)
                {
                    BlockState state = this.blockAccess.getBlockState(pos);
                    if (!state.isAir()) {
                        FluidState fluidState = state.getFluidState();
                        if (!fluidState.isEmpty()) {
                            FluidModel fluidModel = Minecraft.getInstance().getModelManager().getFluidStateModelSet()
                                .get(fluidState);
                            this.addAnimatedSprite(fluidModel.flowingMaterial().sprite());
                            this.addAnimatedSprite(fluidModel.stillMaterial().sprite());
                            if (fluidModel.overlayMaterial() != null) {
                                this.addAnimatedSprite(fluidModel.overlayMaterial().sprite());
                            }
                            fluidRenderer.tesselate(this.blockAccess, pos, fluidOutput, state,
                                new FluidStateWrapper(fluidState));
                            count++;
                        }

                        if (state.getRenderShape() == RenderShape.MODEL) {
                            List<BlockStateModelPart> parts = new ArrayList<>();
                            this.mc.getModelManager().getBlockStateModelSet()
                                .get(state)
                                .collectParts(randomSource, parts);
                            for (var modelPart : parts) {
                                for (var quad : modelPart.getQuads(null)) {
                                    this.addAnimatedSprite(quad.materialInfo().sprite());
                                }
                            }
                            thisPose.pushPose();
                            thisPose.translate(pos.getX(), pos.getY(), pos.getZ());
                            blockRenderer.tesselateBlock(
                                quadOutput,
                                pos.getX(), pos.getY(), pos.getZ(),
                                this.blockAccess, pos, state,
                                modelManager.getBlockStateModelSet().get(state),
                                state.getSeed(pos)
                            );
                            count++;
                            thisPose.popPose();
                        }
                    }
                }

                // iterate the position
                pos.setX(pos.getX() + 1);
                if (pos.getX() >= Math.min(this.segmentSize.getX() + offset.getX(), this.blockAccess.getXSize() / 2)) {
                    pos.setX(offset.getX());
                    pos.setZ(pos.getZ() + 1);
                    if (pos.getZ() >=
                        Math.min(this.segmentSize.getZ() + offset.getZ(), this.blockAccess.getZSize() / 2))
                    {
                        pos.setZ(offset.getZ());
                        pos.setY(pos.getY() + 1);
                    }
                }
            }

            // VRSettings.LOGGER.info("Vivecraft: MenuWorlds: Built segment of {} blocks in {} layer.", count, layer.label());
            this.blockCounts.put(pos, this.blockCounts.getOrDefault(pos, 0) + count);
            this.renderTimes.put(pos,
                this.renderTimes.getOrDefault(pos, 0L) + (ClientUtils.milliTime() - realStartTime));

            if (pos.getY() >= Math.min(this.segmentSize.getY() + offset.getY(),
                this.blockAccess.getYSize() - (int) this.blockAccess.getGround()))
            {
                VRSettings.LOGGER.debug("Vivecraft: MenuWorlds: Built {} blocks at {},{},{} in {} ms",
                    this.blockCounts.get(pos),
                    offset.getX(), offset.getY(), offset.getZ(),
                    this.renderTimes.get(pos));
            }
        } catch (Throwable e) { // Only effective way of preventing crash on poop computers with low heap size
            this.builderError = e;
        } finally {
            this.builderThreads.remove(Thread.currentThread());
        }
    }

    private void addAnimatedSprite(TextureAtlasSprite sprite) {
        if (sprite.contents().getUniqueFrames().size() > 1) {
            this.animatedSprites.add(sprite);
        }
    }

    private void finishBuilding() {
        this.building = false;

        // Sort buffers from nearest to furthest
        var entryList = new ArrayList<>(this.bufferBuilders.entrySet());
        entryList.sort(Comparator.comparing(Map.Entry::getKey, (posA, posB) -> {
            Vec3i center = new Vec3i(this.segmentSize.getX() / 2, this.segmentSize.getY() / 2,
                this.segmentSize.getZ() / 2);
            double distA = posA.offset(center).distSqr(BlockPos.ZERO);
            double distB = posB.offset(center).distSqr(BlockPos.ZERO);
            return Double.compare(distA, distB);
        }));

        long totalMemory = 0;
        int count = 0;
        int total = this.bufferBuilders.values().stream().mapToInt(Map::size).sum();
        try (ByteBufferBuilder builder = new ByteBufferBuilder(32768)) {
            for (var entry : entryList) {
                for (var layerBuffer : entry.getValue().entrySet()) {
                    ChunkSectionLayer layer = layerBuffer.getKey().getLeft();
                    BlockPos section = layerBuffer.getKey().getRight();
                    SectionBufferBuilder bufferBuilder = layerBuffer.getValue();
                    MeshData meshData = bufferBuilder.build();
                    if (meshData != null) {
                        if (layer == ChunkSectionLayer.TRANSLUCENT) {
                            meshData.sortQuads(builder,
                                VertexSorting.byDistance(0, Mth.frac(this.blockAccess.getGround()), 0), layer);
                        }
                        uploadGeometry(layer, section, meshData);
                        count++;
                    }
                    totalMemory += ((SectionBufferBuilderExtension) bufferBuilder).vivecraft$getBufferSize();
                    ((SectionBufferBuilderExtension) bufferBuilder).vivecraft$freeBuffer();
                }
            }
        }

        this.bufferBuilders = null;
        this.currentPositions = null;
        this.ready = true;
        VRSettings.LOGGER.info("Vivecraft: MenuWorlds: Built {} blocks in {} ms ({} ms CPU time)",
            this.blockCounts.values().stream().reduce(Integer::sum).orElse(0),
            ClientUtils.milliTime() - this.buildStartTime,
            this.renderTimes.values().stream().reduce(Long::sum).orElse(0L));
        VRSettings.LOGGER.info(
            "Vivecraft: MenuWorlds: Used {} temporary buffers ({} MiB), uploaded {} non-empty buffers",
            total,
            totalMemory / 1048576L,
            count);
        if (this.reenableShaders) {
            this.reenableShaders = false;
            IrisHelper.setShadersActive(true);
        }
    }

    public boolean isOnBuilderThread() {
        return this.builderThreads.contains(Thread.currentThread());
    }

    private void handleError() {
        if (this.builderError == null) {
            return;
        }
        if (this.builderError instanceof OutOfMemoryError || this.builderError.getCause() instanceof OutOfMemoryError) {
            VRSettings.LOGGER.error(
                "Vivecraft: OutOfMemoryError while building main menu world. Low system memory or 32-bit Java?",
                this.builderError);
        } else {
            VRSettings.LOGGER.error(
                "Vivecraft: Exception thrown when building main menu world, falling back to old menu room.:",
                this.builderError);
        }
        destroy();
        setWorld(null);
        this.builderError = null;
    }

    private void uploadGeometry(ChunkSectionLayer layer, BlockPos section, MeshData meshData) {
        try (meshData) {
            this.vertexBuffers.get(layer).add(Pair.of(meshData.drawState().indexCount(), RenderSystem.getDevice()
                .createBuffer(null, GpuBuffer.USAGE_UNIFORM_TEXEL_BUFFER | GpuBuffer.USAGE_COPY_DST,
                    meshData.vertexBuffer())));
            this.sectionOrigins.put(this.vertexBuffers.get(layer).getLast().getRight(), section);
        }
    }

    public void cancelBuilding() {
        this.building = false;
        this.builderFutures.forEach(CompletableFuture::join);
        this.builderFutures.clear();
        if (this.bufferBuilders != null) {
            this.bufferBuilders.values().stream().map(Map::values).forEach(buffers -> {
                for (SectionBufferBuilder vertBuffer : buffers) {
                    ((SectionBufferBuilderExtension) vertBuffer).vivecraft$freeBuffer();
                }
            });
            this.bufferBuilders = null;
        }
        this.currentPositions = null;
    }

    public void destroy() {
        cancelBuilding();
        if (this.vertexBuffers != null) {
            for (List<Pair<Integer, GpuBuffer>> buffers : this.vertexBuffers.values()) {
                for (Pair<Integer, GpuBuffer> buffer : buffers) {
                    if (buffer.getRight() != null) {
                        buffer.getRight().close();
                    }
                }
            }
            this.vertexBuffers = null;
            this.sectionOrigins.clear();
        }
        this.animatedSprites = null;
        this.endFlashState = null;
        this.ready = false;
        this.biomeInterpolator.clear();
        this.valueProbes.clear();
    }

    public void completeDestroy() {
        destroy();
        if (this.starVBO != null) {
            this.starVBO.close();
        }
        if (this.skyVBO != null) {
            this.skyVBO.close();
        }
        if (this.endSkyVBO != null) {
            this.endSkyVBO.close();
        }
        if (this.sunVBO != null) {
            this.sunVBO.close();
        }
        if (this.moonVBO != null) {
            this.moonVBO.close();
        }
        if (this.sunriseVBO != null) {
            this.sunriseVBO.close();
        }
        if (this.endFlashVBO != null) {
            this.endFlashVBO.close();
        }
        if (this.chunkLayerSampler != null) {
            this.chunkLayerSampler.close();
            this.chunkLayerSampler = null;
        }
        if (this.weatherBuffer != null) {
            this.weatherBuffer.close();
            this.weatherBuffer = null;
        }

        this.fogRenderer.close();
        this.lightMap.close();
        this.lightMapView.close();
        this.lightMapUbo.close();
        this.skyOccluderUbo.close();
        this.globalSettingsUbo.close();
        this.ready = false;
    }

    public void tick() {
        this.ticks++;
        this.updateTorchFlicker();
        if (this.endFlashState != null) {
            this.endFlashState.tick(this.ticks);
        }

        if (this.areEyesInFluid(FluidTags.WATER)) {
            int i = 1; // this.isSpectator() ? 10 : 1;
            this.waterVisionTime = Math.clamp(this.waterVisionTime + i, 0, 600);
        } else if (this.waterVisionTime > 0) {
            this.areEyesInFluid(FluidTags.WATER);
            this.waterVisionTime = Math.clamp(this.waterVisionTime - 10, 0, 600);
        }
        if (SodiumHelper.isLoaded() && this.animatedSprites != null) {
            for (TextureAtlasSprite sprite : this.animatedSprites) {
                SodiumHelper.markTextureAsActive(sprite);
            }
        }
        if (OptifineHelper.isOptifineLoaded()) {
            for (TextureAtlasSprite sprite : this.animatedSprites) {
                OptifineHelper.markTextureAsActive(sprite);
            }
        }

        // for environment value probes
        this.valueProbes.values().removeIf(ValueProbe::tick);
        this.biomeInterpolator.clear();
        this.environmentAttributes.invalidateTickCache();
        GaussianSampler.sample(this.getEyePos().scale(0.25),
            (x, y, z, weight) -> {
                Holder<Biome> biome = this.blockAccess.getBiomeManager().getNoiseBiome(x, y, z);
                this.biomeInterpolator.accumulate(weight, biome.value().getAttributes());
            });
    }

    public FakeBlockAccess getLevel() {
        return this.blockAccess;
    }

    public void setWorld(FakeBlockAccess blockAccess) {
        this.blockAccess = blockAccess;
        if (blockAccess != null) {
            this.environmentAttributes = blockAccess.buildEnvironmentAttribute(this);
            this.lightmapUpdateNeeded = true;
            this.renderDistance = blockAccess.getXSize() / 2;
            this.renderDistanceChunks = this.renderDistance / 16;
            this.rainLevel = blockAccess.getRain() ? 1.0F : 0.0F;
            this.thunderLevel = blockAccess.getThunder() ? 1.0F : 0.0F;

            this.worldRotation = blockAccess.getRotation();
            if (this.blockAccess.dimensionType().hasSkyLight() && this.blockAccess.dimensionType().hasEndFlashes()) {
                this.endFlashState = new EndFlashState();
            }
        }
    }

    public void loadRenderers() {
        for (int i = 0; i < 32; ++i) {
            for (int j = 0; j < 32; ++j) {
                float f = j - 16;
                float g = i - 16;
                float h = Mth.sqrt(f * f + g * g);
                this.rainSizeX[i << 5 | j] = -g / h;
                this.rainSizeZ[i << 5 | j] = f / h;
            }
        }

        this.generateSky();
        this.generateEndSky();
        this.buildStars();
        this.buildEndFlashQuad();
        this.buildSunQuad();
        this.buildMoonPhases();
        this.buildSunriseFan();
    }

    public boolean isReady() {
        return this.ready;
    }

    // VanillaFix support
    @SuppressWarnings("unchecked")
    private void copyVisibleTextures() {
		/*if (Reflector.VFTemporaryStorage.exists()) {
			if (Reflector.VFTemporaryStorage_texturesUsed.exists()) {
				visibleTextures.addAll((Collection<TextureAtlasSprite>)Reflector.getFieldValue(Reflector.VFTemporaryStorage_texturesUsed));
			} else if (Reflector.VFTextureAtlasSprite_needsAnimationUpdate.exists()) {
				for (TextureAtlasSprite texture : (Collection<TextureAtlasSprite>)MCReflection.TextureMap_listAnimatedSprites.get(mc.getTextureMapBlocks())) {
					if (Reflector.callBoolean(texture, Reflector.VFTextureAtlasSprite_needsAnimationUpdate))
						visibleTextures.add(texture);
				}
			}
		}*/
    }

    @SuppressWarnings("unchecked")
    public void pushVisibleTextures() {
		/*if (Reflector.VFTemporaryStorage.exists()) {
			if (Reflector.VFTemporaryStorage_texturesUsed.exists()) {
				Collection<TextureAtlasSprite> coll = (Collection<TextureAtlasSprite>)Reflector.getFieldValue(Reflector.VFTemporaryStorage_texturesUsed);
				coll.addAll(visibleTextures);
			} else if (Reflector.VFTextureAtlasSprite_markNeedsAnimationUpdate.exists()) {
				for (TextureAtlasSprite texture : visibleTextures)
					Reflector.call(texture, Reflector.VFTextureAtlasSprite_markNeedsAnimationUpdate);
			}
		}*/
    }
    // End VanillaFix support

    public void renderSky(Matrix4fStack poseStack, Vec3 position) {
        try (RenderPass renderPass = RenderSystem.getDevice().createCommandEncoder()
            .createRenderPass(() -> "Menuworld sky",
                RenderPassLayouts.COLOR_ONLY,
                this.mc.gameRenderer.mainRenderTarget().getColorTextureView(), Optional.empty()))
        {
            if (this.blockAccess.dimensionType().skybox() == DimensionType.Skybox.END) {
                this.renderEndSky(renderPass);
                this.renderEndFlash(renderPass, poseStack);
            } else if (this.blockAccess.dimensionType().skybox() == DimensionType.Skybox.OVERWORLD) {

                Vector3fc skyColor = this.getSkyColor();

                if (OptifineHelper.isOptifineLoaded()) {
                    skyColor = OptifineHelper.getCustomSkyColor(skyColor, this.blockAccess, position.x, position.y,
                        position.z);
                }

                if (!OptifineHelper.isOptifineLoaded() || OptifineHelper.isSkyEnabled()) {
                    GpuBufferSlice gpuBufferSlice = RenderSystem.getDynamicUniforms()
                        .writeTransform(RenderSystem.getModelViewMatrixCopy(),
                            new Vector4f(skyColor, 1F), new Vector3f(),
                            new Matrix4f());
                    renderPass.pushDebugGroup(() -> "sky");

                    renderPass.setPipeline(RenderSystem.getCompiledPipeline(
                        RenderPipelines.sky(new RenderPipelines.SkyParameters(SkyRenderer.SkyElement.SKY_DISC)),
                        renderPass.activeSubpass()));
                    RenderSystem.bindDefaultUniforms(renderPass);
                    renderPass.setUniform("DynamicTransforms", gpuBufferSlice);
                    renderPass.setVertexBuffer(0, this.skyVBO.slice());
                    renderPass.draw(10, 1, 0, 0);

                    renderPass.popDebugGroup();
                }


                Vector4fc sunriseColor = null;
                try {
                    sunriseColor = this.getValue(EnvironmentAttributes.SUNRISE_SUNSET_COLOR,
                        ClientUtils.getCurrentPartialTick()); // calcSunriseSunsetColors
                } catch (Exception ignore) {}

                if (sunriseColor != null && (!OptifineHelper.isOptifineLoaded() || OptifineHelper.isSunMoonEnabled()) &&
                    sunriseColor.w() > 0.001F)
                {
                    poseStack.pushMatrix();
                    poseStack.rotate(Axis.XP.rotationDegrees(90.0f));
                    poseStack.rotate(Axis.ZP.rotationDegrees(Mth.sin(this.getSunAngle()) < 0.0f ? 180.0f : 0.0f));
                    poseStack.rotate(Axis.ZP.rotationDegrees(90.0f));

                    poseStack.scale(1.0f, 1.0f, sunriseColor.w());
                    GpuBufferSlice gpuBufferSlice = RenderSystem.getDynamicUniforms()
                        .writeTransform(new Matrix4f(poseStack),
                            new Vector4f(sunriseColor), new Vector3f(), new Matrix4f());
                    renderPass.pushDebugGroup(() -> "Sunrise Sunset");

                    renderPass.setPipeline(RenderSystem.getCompiledPipeline(
                        RenderPipelines.sky(new RenderPipelines.SkyParameters(SkyRenderer.SkyElement.SUNRISE_SUNSET)),
                        renderPass.activeSubpass()));
                    RenderSystem.bindDefaultUniforms(renderPass);
                    renderPass.setUniform("DynamicTransforms", gpuBufferSlice);
                    renderPass.setVertexBuffer(0, this.sunriseVBO.slice());
                    renderPass.draw(18, 1, 0, 0);

                    renderPass.popDebugGroup();
                    poseStack.popMatrix();
                }
                poseStack.pushMatrix();

                float skyVisibility = 1.0F - getRainLevel();
                poseStack.rotate(Axis.YP.rotationDegrees(-90.0f));

                // if (OptifineHelper.isOptifineLoaded()) {
                // needs a full Level
                // CustomSky.renderSky(this.world, poseStack, ClientUtils.getCurrentPartialTick());
                // }

                TextureAtlas celestialsAtlas = this.mc.getAtlasManager().getAtlasOrThrow(AtlasIds.CELESTIALS);

                if (!OptifineHelper.isOptifineLoaded() || OptifineHelper.isSunMoonEnabled()) {
                    poseStack.pushMatrix();
                    poseStack.rotate(Axis.XP.rotation(this.getSunAngle()));
                    poseStack.translate(0.0f, 100.0f, 0.0f);
                    poseStack.scale(30.0f, 1.0f, 30.0f);
                    GpuBufferSlice gpuBufferSlice = RenderSystem.getDynamicUniforms()
                        .writeTransform(new Matrix4f(poseStack), new Vector4f(1.0f, 1.0f, 1.0f, skyVisibility),
                            new Vector3f(), new Matrix4f());
                    GpuBuffer gpuBuffer = this.quadIndices.getBuffer(6);
                    renderPass.pushDebugGroup(() -> "Sun");

                    renderPass.setPipeline(RenderSystem.getCompiledPipeline(
                        RenderPipelines.sky(new RenderPipelines.SkyParameters(SkyRenderer.SkyElement.CELESTIAL)),
                        renderPass.activeSubpass()));
                    RenderSystem.bindDefaultUniforms(renderPass);
                    renderPass.setUniform("DynamicTransforms", gpuBufferSlice);
                    renderPass.setUniform("Sampler0", celestialsAtlas.getTexture().textureView(),
                        celestialsAtlas.getTexture().sampler());
                    renderPass.setVertexBuffer(0, this.sunVBO.slice());
                    renderPass.setIndexBuffer(gpuBuffer, this.quadIndices.type());
                    renderPass.drawIndexed(6, 1, 0, 0, 0);

                    renderPass.popDebugGroup();
                    poseStack.popMatrix();
                }

                if (!OptifineHelper.isOptifineLoaded() || OptifineHelper.isSunMoonEnabled()) {
                    int moonPhase = this.getMoonPhase() & 7;
                    int startIndex = moonPhase * 4;
                    poseStack.pushMatrix();
                    poseStack.rotate(Axis.XP.rotation(
                        getValue(EnvironmentAttributes.MOON_ANGLE, ClientUtils.getCurrentPartialTick()) *
                            Mth.DEG_TO_RAD));
                    poseStack.translate(0.0f, 100.0f, 0.0f);
                    poseStack.scale(20.0f, 1.0f, 20.0f);
                    GpuBufferSlice gpuBufferSlice = RenderSystem.getDynamicUniforms()
                        .writeTransform(new Matrix4f(poseStack), new Vector4f(1.0f, 1.0f, 1.0f, skyVisibility),
                            new Vector3f(), new Matrix4f());
                    GpuBuffer gpuBuffer = this.quadIndices.getBuffer(6);
                    renderPass.pushDebugGroup(() -> "Moon");

                    renderPass.setPipeline(RenderSystem.getCompiledPipeline(
                        RenderPipelines.sky(new RenderPipelines.SkyParameters(SkyRenderer.SkyElement.CELESTIAL)),
                        renderPass.activeSubpass()));
                    RenderSystem.bindDefaultUniforms(renderPass);
                    renderPass.setUniform("DynamicTransforms", gpuBufferSlice);
                    renderPass.setUniform("Sampler0", celestialsAtlas.getTexture().textureView(),
                        celestialsAtlas.getTexture().sampler());
                    renderPass.setVertexBuffer(0, this.moonVBO.slice());
                    renderPass.setIndexBuffer(gpuBuffer, this.quadIndices.type());
                    renderPass.drawIndexed(6, 1, startIndex, 0, 0);

                    renderPass.popDebugGroup();
                    poseStack.popMatrix();
                }

                float starBrightness = this.getStarBrightness() * skyVisibility;

                if (starBrightness > 0.0F && (!OptifineHelper.isOptifineLoaded() || OptifineHelper.isStarsEnabled()
                ) /*&& !CustomSky.hasSkyLayers(this.world)*/)
                {
                    poseStack.pushMatrix();
                    poseStack.rotate(Axis.XP.rotation(
                        getValue(EnvironmentAttributes.STAR_ANGLE, ClientUtils.getCurrentPartialTick()) *
                            Mth.DEG_TO_RAD));
                    GpuBufferSlice gpuBufferSlice = RenderSystem.getDynamicUniforms()
                        .writeTransform(new Matrix4f(poseStack), new Vector4f(starBrightness), new Vector3f(),
                            new Matrix4f());
                    GpuBuffer indexBuffer = this.quadIndices.getBuffer(this.starIndexCount);
                    renderPass.pushDebugGroup(() -> "Stars");

                    renderPass.setPipeline(RenderSystem.getCompiledPipeline(
                        RenderPipelines.sky(new RenderPipelines.SkyParameters(SkyRenderer.SkyElement.STARS)),
                        renderPass.activeSubpass()));
                    RenderSystem.bindDefaultUniforms(renderPass);
                    renderPass.setUniform("DynamicTransforms", gpuBufferSlice);
                    renderPass.setVertexBuffer(0, this.starVBO.slice());
                    renderPass.setIndexBuffer(indexBuffer, this.quadIndices.type());
                    renderPass.drawIndexed(this.starIndexCount, 1, 0, 0, 0);

                    renderPass.popDebugGroup();
                    poseStack.popMatrix();
                }

                poseStack.popMatrix();
                // RenderSystem.disableTexture();

                if (this.hasSkyOccluder) {
                    // TODO 26.4 check if this works at all, since ther is no vertex buffer
                    poseStack.pushMatrix();
                    GpuBufferSlice gpuBufferSlice = RenderSystem.getDynamicUniforms()
                        .writeTransform(new Matrix4f(poseStack), new Vector4f(this.fogRenderer.fogColor));
                    renderPass.pushDebugGroup(() -> "Sky Occluder");

                    renderPass.setPipeline(RenderSystem.getCompiledPipeline(
                        RenderPipelines.sky(new RenderPipelines.SkyParameters(SkyRenderer.SkyElement.SKY_OCCLUDER)),
                        renderPass.activeSubpass()));
                    RenderSystem.bindDefaultUniforms(renderPass);
                    renderPass.setUniform("DynamicTransforms", gpuBufferSlice);
                    renderPass.setUniform("SkyOccluderInfo", this.skyOccluderUbo.currentBuffer());
                    renderPass.draw(3, 1, 0, 0);

                    renderPass.popDebugGroup();
                    poseStack.popMatrix();
                }
            }
        }
    }

    private void renderEndSky(RenderPass renderPass) {
        if (!OptifineHelper.isOptifineLoaded() || OptifineHelper.isSkyEnabled()) {
            TextureHandle endSkyTexture = this.mc.getTextureManager().getTexture(END_SKY_LOCATION);

            RenderSystem.AutoStorageIndexBuffer autoStorageIndexBuffer = RenderSystem.getSequentialBuffer(
                PrimitiveTopology.QUADS);
            GpuBuffer indexBuffer = autoStorageIndexBuffer.getBuffer(36);

            GpuBufferSlice gpuBufferSlice = RenderSystem.getDynamicUniforms()
                .writeTransform(RenderSystem.getModelViewMatrixCopy(), new Vector4f(1F), new Vector3f(),
                    new Matrix4f());

            renderPass.pushDebugGroup(() -> "End Sky");

            renderPass.setPipeline(RenderSystem.getCompiledPipeline(
                RenderPipelines.sky(new RenderPipelines.SkyParameters(SkyRenderer.SkyElement.END_SKY)),
                renderPass.activeSubpass()));
            RenderSystem.bindDefaultUniforms(renderPass);
            renderPass.setUniform("DynamicTransforms", gpuBufferSlice);
            renderPass.setUniform("Sampler0", endSkyTexture.textureView(), endSkyTexture.sampler());
            renderPass.setVertexBuffer(0, this.endSkyVBO.slice());
            renderPass.setIndexBuffer(indexBuffer, autoStorageIndexBuffer.type());
            renderPass.drawIndexed(36, 1, 0, 0, 0);

            renderPass.popDebugGroup();
        }
    }

    private void renderEndFlash(RenderPass renderPass, Matrix4fStack poseStack) {
        if (this.endFlashState == null || this.endFlashState.getIntensity(1F) < 0.0001) return;

        TextureAtlas celestialsAtlas = this.mc.getAtlasManager().getAtlasOrThrow(AtlasIds.CELESTIALS);
        poseStack.pushMatrix();
        poseStack.rotate(Axis.YP.rotationDegrees(180.0f - this.endFlashState.getYAngle()));
        poseStack.rotate(Axis.XP.rotationDegrees(-90.0f - this.endFlashState.getXAngle()));
        poseStack.translate(0.0f, 100.0f, 0.0f);
        poseStack.scale(60.0f, 1.0f, 60.0f);
        GpuBufferSlice gpuBufferSlice = RenderSystem.getDynamicUniforms()
            .writeTransform(new Matrix4f(poseStack), new Vector4f(this.endFlashState.getIntensity(1F)), new Vector3f(),
                new Matrix4f());
        GpuBuffer gpuBuffer = this.quadIndices.getBuffer(6);
        renderPass.pushDebugGroup(() -> "End Flash");

        renderPass.setPipeline(RenderSystem.getCompiledPipeline(
            RenderPipelines.sky(new RenderPipelines.SkyParameters(SkyRenderer.SkyElement.CELESTIAL)),
            renderPass.activeSubpass()));
        RenderSystem.bindDefaultUniforms(renderPass);
        renderPass.setUniform("DynamicTransforms", gpuBufferSlice);
        renderPass.setUniform("Sampler0", celestialsAtlas.getTexture().textureView(),
            celestialsAtlas.getTexture().sampler());
        renderPass.setVertexBuffer(0, this.endFlashVBO.slice());
        renderPass.setIndexBuffer(gpuBuffer, this.quadIndices.type());
        renderPass.drawIndexed(6, 1, 0, 0, 0);

        renderPass.popDebugGroup();
        poseStack.popMatrix();
    }

    public void renderClouds(double x, double y, double z) {
        float cloudHeight = this.getValue(EnvironmentAttributes.CLOUD_HEIGHT, ClientUtils.getCurrentPartialTick());
        Vector4fc cloudColor = this.getValue(EnvironmentAttributes.CLOUD_COLOR, ClientUtils.getCurrentPartialTick());

        if (cloudColor.w() > 0 && this.mc.options.getCloudStatus() != CloudStatus.OFF) {
            this.mc.levelRenderer.cloudRenderer().prepare(
                ARGB.colorFromVector4f(cloudColor), this.mc.options.getCloudStatus(), cloudHeight,
                this.mc.options.cloudRange().get(),
                new Vec3(x, y, z), this.ticks, this.mc.getDeltaTracker().getGameTimeDeltaPartialTick(false));
            try (RenderPass renderPass = RenderSystem.getDevice().createCommandEncoder().createRenderPass(
                () -> "Menuworld: Clouds",
                RenderPassLayouts.COLOR_DEPTH,
                this.mc.gameRenderer.mainRenderTarget.getColorTextureView(), Optional.empty(),
                this.mc.gameRenderer.mainRenderTarget.getDepthTextureView(), OptionalDouble.empty()))
            {
                // use the LevelRenderer CloudRenderer for the clouds
                this.mc.levelRenderer.cloudRenderer().render(this.mc.options.getCloudStatus(), renderPass);
            }
        }
    }

    private void renderSnowAndRain(double inX, double inY, double inZ) {
        if (getRainLevel() <= 0.0f) {
            return;
        }

        int xFloor = Mth.floor(inX);
        int yFloor = Mth.floor(inY);
        int zFloor = Mth.floor(inZ);

        int rainDistance = Minecraft.getInstance().options.weatherRadius().get();
        float rainAnimationTime = this.ticks + ClientUtils.getCurrentPartialTick();
        BlockPos.MutableBlockPos mutableBlockPos = new BlockPos.MutableBlockPos();

        List<WeatherSegment> rainSegments = new ArrayList<>();
        List<WeatherSegment> snowSegments = new ArrayList<>();

        for (int rainZ = zFloor - rainDistance; rainZ <= zFloor + rainDistance; ++rainZ) {
            for (int rainX = xFloor - rainDistance; rainX <= xFloor + rainDistance; ++rainX) {
                int q = (rainZ - zFloor + 16) * 32 + rainX - xFloor + 16;
                double r = (double) this.rainSizeX[q] * 0.5;
                double s = (double) this.rainSizeZ[q] * 0.5;
                mutableBlockPos.set(rainX, inY, rainZ);
                Biome biome = this.blockAccess.getBiome(mutableBlockPos).value();
                if (!biome.hasPrecipitation()) {
                    continue;
                }

                int blockingHeight = this.blockAccess.getHeightBlocking(rainX, rainZ);
                int lower = Math.max(yFloor - rainDistance, blockingHeight);
                int upper = Math.max(yFloor + rainDistance, blockingHeight);

                if (lower == upper) {
                    // no rain
                    continue;
                }
                int rainY = Math.max(blockingHeight, yFloor);

                RandomSource randomSource = RandomSource.create(
                    rainX * rainX * 3121L + rainX * 45238971L ^ rainZ * rainZ * 418711L + rainZ * 13761L);
                mutableBlockPos.setY(lower);
                Biome.Precipitation precipitation = biome.getPrecipitationAt(mutableBlockPos,
                    this.blockAccess.getSeaLevel());
                if (precipitation == Biome.Precipitation.NONE) {
                    continue;
                }

                mutableBlockPos.setY(rainY);

                double localX = rainX + 0.5;
                double localZ = rainZ + 0.5;
                float distance = (float) Math.sqrt(localX * localX + localZ * localZ) / (float) rainDistance;
                float blend;
                float xOffset = 0;
                float yOffset = 0;

                int skyLight = this.blockAccess.getBrightness(LightLayer.SKY, mutableBlockPos) << 4;
                int blockLight = this.blockAccess.getBrightness(LightLayer.BLOCK, mutableBlockPos) << 4;

                if (precipitation == Biome.Precipitation.RAIN) {
                    blend = ((1.0f - distance * distance) * 0.5f + 0.5f);
                    int x =
                        this.ticks + rainX * rainX * 3121 + rainX * 45238971 + rainZ * rainZ * 418711 +
                            rainZ * 13761 &
                            0x1F;
                    yOffset =
                        -((float) x + ClientUtils.getCurrentPartialTick()) / 32.0f *
                            (3.0f + randomSource.nextFloat());
                } else if (precipitation == Biome.Precipitation.SNOW) {
                    blend = ((1.0f - distance * distance) * 0.3f + 0.5f);
                    xOffset = (float) (randomSource.nextDouble() +
                        (double) rainAnimationTime * 0.01 * (double) ((float) randomSource.nextGaussian())
                    );
                    float ae = -((float) (this.ticks & 0x1FF) + ClientUtils.getCurrentPartialTick()) / 512.0f;
                    float af = (float) (randomSource.nextDouble() +
                        (double) (rainAnimationTime * (float) randomSource.nextGaussian()) * 0.001
                    );
                    yOffset = ae + af;

                    // snow is brighter
                    skyLight = (skyLight * 3 + 240) / 4;
                    blockLight = (blockLight * 3 + 240) / 4;
                } else {
                    continue;
                }
                WeatherSegment segment = new WeatherSegment(localX, localZ, r, s, upper, lower, xOffset,
                    yOffset, blend, blockLight, skyLight);
                if (precipitation == Biome.Precipitation.RAIN) {
                    rainSegments.add(segment);
                } else {
                    snowSegments.add(segment);
                }
            }
        }

        int count = rainSegments.size() + snowSegments.size();
        if (count == 0) return;

        GpuBuffer indexBuffer;
        IndexType indexType;

        try (ByteBufferBuilder byteBuffer = ByteBufferBuilder.exactlySized(
            count * DefaultVertexFormat.PARTICLE.getVertexSize() * 4))
        {
            BufferBuilder builder = new BufferBuilder(byteBuffer, PrimitiveTopology.QUADS,
                DefaultVertexFormat.PARTICLE);
            for (WeatherSegment segment : Streams.concat(rainSegments.stream(), snowSegments.stream()).toList()) {
                builder.addVertex((float) (segment.localX - segment.r),
                        segment.upper - (float) inY,
                        (float) (segment.localZ - segment.s))
                    .setUv(0.0f + segment.xOffset, segment.lower * 0.25f + segment.yOffset)
                    .setColor(1.0f, 1.0f, 1.0f, segment.blend).setUv2(segment.blockLight, segment.skyLight);
                builder.addVertex((float) (segment.localX + segment.r),
                        segment.upper - (float) inY,
                        (float) (segment.localZ + segment.s))
                    .setUv(1.0f + segment.xOffset, segment.lower * 0.25f + segment.yOffset)
                    .setColor(1.0f, 1.0f, 1.0f, segment.blend).setUv2(segment.blockLight, segment.skyLight);
                builder.addVertex((float) (segment.localX + segment.r),
                        segment.lower - (float) inY,
                        (float) (segment.localZ + segment.s))
                    .setUv(1.0f + segment.xOffset, segment.upper * 0.25f + segment.yOffset)
                    .setColor(1.0f, 1.0f, 1.0f, segment.blend).setUv2(segment.blockLight, segment.skyLight);
                builder.addVertex((float) (segment.localX - segment.r),
                        segment.lower - (float) inY,
                        (float) (segment.localZ - segment.s))
                    .setUv(0.0f + segment.xOffset, segment.upper * 0.25f + segment.yOffset)
                    .setColor(1.0f, 1.0f, 1.0f, segment.blend).setUv2(segment.blockLight, segment.skyLight);
            }

            try (MeshData mesh = builder.buildOrThrow()) {
                this.uploadWeatherBuffer(mesh.vertexBuffer());
                RenderSystem.AutoStorageIndexBuffer autoIndices = RenderSystem.getSequentialBuffer(
                    mesh.drawState().primitiveTopology());
                indexBuffer = autoIndices.getBuffer(mesh.drawState().indexCount());
                indexType = autoIndices.type();
            }
        }

        GpuBufferSlice dynamicTransforms = RenderSystem.getDynamicUniforms()
            .writeTransform(RenderSystem.getModelViewMatrixCopy());

        TextureManager textureManager = Minecraft.getInstance().getTextureManager();
        TextureHandle rainTexture = textureManager.getTexture(RAIN_LOCATION);
        TextureHandle snowTexture = textureManager.getTexture(SNOW_LOCATION);

        try (RenderPass renderPass = RenderSystem.getDevice().createCommandEncoder()
            .createRenderPass(() -> "Menuworld Weather Effect",
                RenderPassLayouts.COLOR_DEPTH,
                this.mc.gameRenderer.mainRenderTarget.getColorTextureView(), Optional.empty(),
                this.mc.gameRenderer.mainRenderTarget.getDepthTextureView(), OptionalDouble.empty()))
        {
            renderPass.setPipeline(
                RenderSystem.getCompiledPipeline(RenderPipelines.particle(new RenderPipelines.ParticleParameters(
                    ParticleRenderPipelineVariant.WEATHER, null)), renderPass.activeSubpass()));
            RenderSystem.bindDefaultUniforms(renderPass);
            renderPass.setUniform("DynamicTransforms", dynamicTransforms);
            renderPass.setUniform("Sampler2", this.lightMapView,
                RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR));
            renderPass.setIndexBuffer(indexBuffer, indexType);
            renderPass.setVertexBuffer(0, this.weatherBuffer.slice());

            // render rain
            renderPass.setUniform("Sampler0", rainTexture.textureView(), rainTexture.sampler());
            renderPass.drawIndexed(rainSegments.size() * 6, 1, 0, 0, 0);

            // render snow
            renderPass.setUniform("Sampler0", snowTexture.textureView(), snowTexture.sampler());
            renderPass.drawIndexed(snowSegments.size() * 6, 1, rainSegments.size() * 6, 0, 0);
        }
    }

    private record WeatherSegment(double localX, double localZ, double r, double s, float upper, float lower,
                                  float xOffset, float yOffset, float blend, int blockLight, int skyLight) {}


    private void uploadWeatherBuffer(ByteBuffer buffer) {
        GpuDevice device = RenderSystem.getDevice();
        if (this.weatherBuffer == null || this.weatherBuffer.size() < buffer.remaining()) {
            if (this.weatherBuffer != null) {
                this.weatherBuffer.close();
            }

            this.weatherBuffer = device.createBuffer(() -> "Weather Vertex Buffer",
                GpuBuffer.USAGE_VERTEX | GpuBuffer.USAGE_COPY_DST, buffer.remaining());
        }
        device.createCommandEncoder().writeToBuffer(this.weatherBuffer.slice(), buffer);
    }

    public static int getLightCoords(BlockAndTintGetter blockAndTintGetter, BlockPos blockPos) {
        int i = blockAndTintGetter.getBrightness(LightLayer.SKY, blockPos);
        int j = blockAndTintGetter.getBrightness(LightLayer.BLOCK, blockPos);
        return i << 20 | j << 4;
    }

    public float getSunAngle() {
        return getValue(EnvironmentAttributes.SUN_ANGLE, ClientUtils.getCurrentPartialTick()) * Mth.DEG_TO_RAD;
    }

    public int getMoonPhase() {
        return getValue(EnvironmentAttributes.MOON_PHASE, ClientUtils.getCurrentPartialTick()).index();
    }

    public float getSkyDarken() {
        return
            (15.0F - this.environmentAttributes.getDimensionValue(EnvironmentAttributes.SKY_LIGHT_LEVEL)
            ) / 15.0F;
    }

    public float getRainLevel() {
        return this.rainLevel;
    }

    public float getThunderLevel() {
        return this.thunderLevel * this.getRainLevel();
    }

    public int getSkyFlashTime() {
        return this.mc.options.hideLightningFlash().get() ? 0 : this.skyFlashTime;
    }

    public float getStarBrightness() {
        return this.getValue(EnvironmentAttributes.STAR_BRIGHTNESS, ClientUtils.getCurrentPartialTick());
    }

    public Vector3fc getSkyColor() {
        return this.getValue(EnvironmentAttributes.SKY_COLOR, ClientUtils.getCurrentPartialTick());
    }

    public Vector3fc getFogColor() {
        return this.getValue(EnvironmentAttributes.FOG_COLOR, ClientUtils.getCurrentPartialTick());
    }

    private void generateSky() {
        if (this.skyVBO != null) {
            this.skyVBO.close();
        }
        try (ByteBufferBuilder byteBufferBuilder = new ByteBufferBuilder(
            10 * DefaultVertexFormat.POSITION.getVertexSize()))
        {
            BufferBuilder bufferBuilder = new BufferBuilder(byteBufferBuilder, PrimitiveTopology.TRIANGLE_FAN,
                DefaultVertexFormat.POSITION);
            buildSkyDisc(bufferBuilder, 16.0f);
            try (MeshData meshData = bufferBuilder.buildOrThrow()) {
                this.skyVBO = RenderSystem.getDevice()
                    .createBuffer(() -> "Top sky vertex buffer", GpuBuffer.USAGE_VERTEX | GpuBuffer.USAGE_COPY_DST,
                        meshData.vertexBuffer());
            }
        }
    }

    private void generateEndSky() {
        if (this.endSkyVBO != null) {
            this.endSkyVBO.close();
        }
        try (ByteBufferBuilder byteBufferBuilder = new ByteBufferBuilder(
            24 * DefaultVertexFormat.POSITION_TEX_COLOR.getVertexSize()))
        {
            BufferBuilder bufferBuilder = new BufferBuilder(byteBufferBuilder, PrimitiveTopology.QUADS,
                DefaultVertexFormat.POSITION_TEX_COLOR);

            for (int i = 0; i < 6; ++i) {
                Matrix4f matrix = new Matrix4f();
                switch (i) {
                    case 1 -> matrix.rotationX(Mth.HALF_PI);
                    case 2 -> matrix.rotationX(-Mth.HALF_PI);
                    case 3 -> matrix.rotationX(Mth.PI);
                    case 4 -> matrix.rotationZ(Mth.HALF_PI);
                    case 5 -> matrix.rotationZ(-Mth.HALF_PI);
                }

                int r = 40;
                int g = 40;
                int b = 40;

                if (OptifineHelper.isOptifineLoaded() && OptifineHelper.isCustomColors()) {
                    Vector3fc newSkyColor = new Vector3f((float) r / 255F, (float) g / 255F, (float) b / 255F);
                    newSkyColor = OptifineHelper.getCustomSkyColorEnd(newSkyColor);
                    r = (int) (newSkyColor.x() * 255.0D);
                    g = (int) (newSkyColor.y() * 255.0D);
                    b = (int) (newSkyColor.z() * 255.0D);
                }
                bufferBuilder.addVertex(matrix, -100.0f, -100.0f, -100.0f)
                    .setUv(0.0f, 0.0f).setColor(r, g, b, 255);
                bufferBuilder.addVertex(matrix, -100.0f, -100.0f, 100.0f)
                    .setUv(0.0f, 16.0f).setColor(r, g, b, 255);
                bufferBuilder.addVertex(matrix, 100.0f, -100.0f, 100.0f)
                    .setUv(16.0f, 16.0f).setColor(r, g, b, 255);
                bufferBuilder.addVertex(matrix, 100.0f, -100.0f, -100.0f)
                    .setUv(16.0f, 0.0f).setColor(r, g, b, 255);
            }

            try (MeshData meshData = bufferBuilder.buildOrThrow()) {
                this.endSkyVBO = RenderSystem.getDevice()
                    .createBuffer(() -> "End sky vertex buffer", GpuBuffer.USAGE_VERTEX | GpuBuffer.USAGE_COPY_DST,
                        meshData.vertexBuffer());
            }
        }
    }

    private static void buildSkyDisc(VertexConsumer vertexConsumer, float posY) {
        float g = Math.signum(posY) * 512.0f;
        vertexConsumer.addVertex(0.0F, posY, 0.0F);
        for (int i = -180; i <= 180; i += 45) {
            vertexConsumer.addVertex(g * Mth.cos((float) i * Mth.DEG_TO_RAD), posY,
                512.0f * Mth.sin((float) i * Mth.DEG_TO_RAD));
        }
    }

    private void buildStars() {
        if (this.starVBO != null) {
            this.starVBO.close();
        }
        RandomSource randomSource = RandomSource.create(10842L);
        int starCount = 1500;
        float starDistance = 100.0F;

        try (ByteBufferBuilder byteBufferBuilder = new ByteBufferBuilder(
            DefaultVertexFormat.POSITION.getVertexSize() * starCount * 4))
        {
            BufferBuilder bufferBuilder = new BufferBuilder(byteBufferBuilder, PrimitiveTopology.QUADS,
                DefaultVertexFormat.POSITION);
            for (int i = 0; i < starCount; i++) {
                Vector3f starPoint = new Vector3f(randomSource.nextFloat(), randomSource.nextFloat(),
                    randomSource.nextFloat()).mul(2.0F).sub(1.0F, 1.0F, 1.0F);
                float starSize = 0.15F + randomSource.nextFloat() * 0.1F;
                float distance = starPoint.lengthSquared();
                if (distance <= 0.010000001F || distance >= 1.0F) continue;

                starPoint.normalize(starDistance);
                float starRotation = (float) (randomSource.nextDouble() * Math.PI * 2.0);

                Matrix3f rotation = new Matrix3f()
                    .rotateTowards(starPoint.negate(new Vector3f()), new Vector3f(0.0f, 1.0f, 0.0f))
                    .rotateZ(-starRotation);

                bufferBuilder.addVertex(new Vector3f(starSize, -starSize, 0.0f).mul(rotation).add(starPoint));
                bufferBuilder.addVertex(new Vector3f(starSize, starSize, 0.0f).mul(rotation).add(starPoint));
                bufferBuilder.addVertex(new Vector3f(-starSize, starSize, 0.0f).mul(rotation).add(starPoint));
                bufferBuilder.addVertex(new Vector3f(-starSize, -starSize, 0.0f).mul(rotation).add(starPoint));
            }
            try (MeshData meshData = bufferBuilder.buildOrThrow()) {
                this.starIndexCount = meshData.drawState().indexCount();
                this.starVBO = RenderSystem.getDevice()
                    .createBuffer(() -> "Stars vertex buffer", GpuBuffer.USAGE_VERTEX | GpuBuffer.USAGE_COPY_DST,
                        meshData.vertexBuffer());
            }
        }
    }

    private void buildSunriseFan() {
        if (this.sunriseVBO != null) {
            this.sunriseVBO.close();
        }
        try (ByteBufferBuilder byteBufferBuilder = ByteBufferBuilder.exactlySized(
            18 * DefaultVertexFormat.POSITION_COLOR.getVertexSize()))
        {
            BufferBuilder bufferBuilder = new BufferBuilder(byteBufferBuilder, PrimitiveTopology.TRIANGLE_FAN,
                DefaultVertexFormat.POSITION_COLOR);
            int solid = ARGB.white(1.0f);
            int transparent = ARGB.white(0.0f);
            bufferBuilder.addVertex(0.0f, 100.0f, 0.0f).setColor(solid);
            for (int i = 0; i <= 16; i++) {
                float angle = i * Mth.TWO_PI / 16.0f;
                bufferBuilder.addVertex(
                        Mth.sin(angle) * 120.0f,
                        Mth.cos(angle) * 120.0f,
                        -Mth.cos(angle) * 40.0f)
                    .setColor(transparent);
            }
            try (MeshData meshData = bufferBuilder.buildOrThrow()) {
                this.sunriseVBO = RenderSystem.getDevice()
                    .createBuffer(() -> "Sunrise/Sunset fan", GpuBuffer.USAGE_VERTEX, meshData.vertexBuffer());
            }
        }
    }

    private void buildSunQuad() {
        if (this.sunVBO != null) {
            this.sunVBO.close();
        }
        this.sunVBO = buildCelestialQuad("Sun quad",
            this.mc.getAtlasManager().getAtlasOrThrow(AtlasIds.CELESTIALS).getSprite(SUN_LOCATION));
    }

    private void buildMoonPhases() {
        if (this.moonVBO != null) {
            this.moonVBO.close();
        }
        try (ByteBufferBuilder byteBufferBuilder = ByteBufferBuilder.exactlySized(
            4 * MoonPhase.values().length * DefaultVertexFormat.POSITION_TEX.getVertexSize()))
        {
            BufferBuilder bufferBuilder = new BufferBuilder(byteBufferBuilder, PrimitiveTopology.QUADS,
                DefaultVertexFormat.POSITION_TEX);
            // 8 moonphases
            for (MoonPhase moonPhase : MoonPhase.values()) {
                TextureAtlasSprite sprite = this.mc.getAtlasManager().getAtlasOrThrow(AtlasIds.CELESTIALS)
                    .getSprite(Identifier.withDefaultNamespace("moon/" + moonPhase.getSerializedName()));
                bufferBuilder.addVertex(-1.0F, 0.0F, -1.0F).setUv(sprite.getU1(), sprite.getV1());
                bufferBuilder.addVertex(1.0F, 0.0F, -1.0F).setUv(sprite.getU0(), sprite.getV1());
                bufferBuilder.addVertex(1.0F, 0.0F, 1.0F).setUv(sprite.getU0(), sprite.getV0());
                bufferBuilder.addVertex(-1.0F, 0.0F, 1.0F).setUv(sprite.getU1(), sprite.getV0());
            }
            try (MeshData meshData = bufferBuilder.buildOrThrow()) {
                this.moonVBO = RenderSystem.getDevice()
                    .createBuffer(() -> "Moon phases", GpuBuffer.USAGE_VERTEX, meshData.vertexBuffer());
            }
        }
    }

    private GpuBuffer buildCelestialQuad(String name, TextureAtlasSprite sprite) {
        try (ByteBufferBuilder byteBufferBuilder = ByteBufferBuilder.exactlySized(
            4 * DefaultVertexFormat.POSITION_TEX.getVertexSize()))
        {
            BufferBuilder bufferBuilder = new BufferBuilder(byteBufferBuilder, PrimitiveTopology.QUADS,
                DefaultVertexFormat.POSITION_TEX);
            bufferBuilder.addVertex(-1.0F, 0.0F, -1.0F).setUv(sprite.getU0(), sprite.getV0());
            bufferBuilder.addVertex(1.0F, 0.0F, -1.0F).setUv(sprite.getU1(), sprite.getV0());
            bufferBuilder.addVertex(1.0F, 0.0F, 1.0F).setUv(sprite.getU1(), sprite.getV1());
            bufferBuilder.addVertex(-1.0F, 0.0F, 1.0F).setUv(sprite.getU0(), sprite.getV1());

            try (MeshData meshData = bufferBuilder.buildOrThrow()) {
                return RenderSystem.getDevice()
                    .createBuffer(() -> name, GpuBuffer.USAGE_VERTEX, meshData.vertexBuffer());
            }
        }
    }

    private void buildEndFlashQuad() {
        if (this.endFlashVBO != null) {
            this.endFlashVBO.close();
        }

        this.endFlashVBO = buildCelestialQuad("End flash quad",
            this.mc.getAtlasManager().getAtlasOrThrow(AtlasIds.CELESTIALS).getSprite(END_LIGHT_LOCATION));
    }

    public void updateTorchFlicker() {
        this.blockLightRedFlicker += (float) ((Math.random() - Math.random()) * Math.random() * Math.random() * 0.1);
        this.blockLightRedFlicker *= 0.9f;
        this.lightmapUpdateNeeded = true;
    }

    public void updateLightmap() {
        if (this.lightmapUpdateNeeded) {
            // not possible, needs a full world
			/*if (Config.isCustomColors())
			{
				boolean flag = this.client.player.isPotionActive(MobEffects.NIGHT_VISION) || this.client.player.isPotionActive(MobEffects.CONDUIT_POWER);

				if (CustomColors.updateLightmap(world, this.torchFlickerX, this.nativeImage, flag, partialTick))
				{
					this.dynamicTexture.updateDynamicTexture();
					this.needsUpdate = false;
					this.client.profiler.endSection();
					return;
				}
			}*/

            float effectiveSkyLight = getValue(EnvironmentAttributes.SKY_LIGHT_FACTOR,
                ClientUtils.getCurrentPartialTick());
            if (this.blockAccess.dimensionType().hasEndFlashes()) {
                if (this.endFlashState != null && !this.mc.options.hideLightningFlash().get()) {
                    float intensity = this.endFlashState.getIntensity(1);
                    effectiveSkyLight += intensity;
                }
            }

			/* no darkness effect, we don't have an actual player
			float darknessScale = this.mc.options.darknessEffectScale().get().floatValue();
			float darknessGamma = this.getDarknessGamma(0) * darknessScale;
			float effectiveDarknessScale = this.calculateDarknessScale(this.mc.player, darknessGamma, 0) * darknessScale;
			*/

            float waterVision = getWaterVision();
			/* no night vision, we don't have a player
			float nightVision = this.mc.player.hasEffect(MobEffects.NIGHT_VISION)
			 ? GameRenderer.getNightVisionScale(this.mc.player, 0)
			 : (waterVision > 0.0f && this.mc.player.hasEffect(MobEffects.CONDUIT_POWER) ? waterVision : 0.0f);
			*/
            float nightVision = 0.0f;

            Vector3fc blockLightTint = getValue(EnvironmentAttributes.BLOCK_LIGHT_TINT,
                ClientUtils.getCurrentPartialTick());
            Vector3fc skylightColor = getValue(EnvironmentAttributes.SKY_LIGHT_COLOR,
                ClientUtils.getCurrentPartialTick());
            Vector3fc ambientColor = getValue(EnvironmentAttributes.AMBIENT_LIGHT_COLOR,
                ClientUtils.getCurrentPartialTick());
            Vector3fc nightVisionColor = getValue(EnvironmentAttributes.NIGHT_VISION_COLOR,
                ClientUtils.getCurrentPartialTick());
            try (GpuBufferSlice.MappedView buffer = this.lightMapUbo.currentBuffer().map(false, true)) {
                Std140Builder.intoBuffer(buffer.data())
                    .putFloat(effectiveSkyLight)
                    .putFloat(this.blockLightRedFlicker + 1.4F)
                    .putFloat(nightVision)
                    .putFloat(0F) // darkness factor
                    .putFloat(0F) // boss darkenworld factor
                    .putFloat(Math.max(0.0F, this.mc.options.gamma().get().floatValue()))
                    .putVec3(blockLightTint)
                    .putVec3(skylightColor)
                    .putVec3(ambientColor)
                    .putVec3(nightVisionColor);
            }

            try (RenderPass renderPass = RenderSystem.getDevice().createCommandEncoder()
                .createRenderPass(() -> "Menuworld Lightmap", RenderPassLayouts.COLOR_ONLY,
                    this.lightMapView, Optional.empty()))
            {
                renderPass.setPipeline(
                    RenderSystem.getCompiledPipeline(RenderPipelines.LIGHTMAP, renderPass.activeSubpass()));
                RenderSystem.bindDefaultUniforms(renderPass);
                renderPass.setUniform("LightmapInfo", this.lightMapUbo.currentBuffer());
                renderPass.draw(3, 1, 0, 0);
            }
            this.lightMapUbo.rotate();
            this.lightmapUpdateNeeded = false;
        }
    }

    private void updateGlobalSettings() {
        try (MemoryStack stack = MemoryStack.stackPush()) {
            ByteBuffer data = Std140Builder.onStack(stack, GlobalSettingsUniform.UBO_SIZE)
                .putIVec3(0, 0, 0)
                .putFloat(this.mc.options.glintStrength().get().floatValue())
                .putVec3(0F, 0F, 0F)
                .putFloat(
                    ((this.ticks % 24000L) + this.mc.getDeltaTracker().getGameTimeDeltaPartialTick(false)) / 24000.0F)
                .putVec2(this.mc.getWindow().getWidth(), this.mc.getWindow().getHeight())
                .putInt(0)
                .putInt(this.mc.options.textureFiltering().get() == TextureFilteringMethod.RGSS ? 1 : 0)
                .get();
            RenderSystem.getDevice().createCommandEncoder().writeToBuffer(this.globalSettingsUbo.slice(), data);
        }
        RenderSystem.setGlobalSettingsUniform(this.globalSettingsUbo);
    }

    public void updateSkyOccluder() {
        this.hasSkyOccluder = getValue(EnvironmentAttributes.HAS_SKY_OCCLUDER, ClientUtils.getCurrentPartialTick());
        float occluderStartAngle = 0F;
        float occluderEndAngle = 0F;
        if (this.hasSkyOccluder) {
            if (this.getEyePos().y < this.blockAccess.getMinY()) {
                occluderStartAngle = 15.0F;
                occluderEndAngle = 10.0F;
            } else if (this.fogRenderer.getEyeFogType() == FogType.WATER) {
                occluderStartAngle = 40.0F;
                occluderEndAngle = 20.0F;
            } else {
                occluderStartAngle = -1.0F;
                occluderEndAngle = -8.0F;
            }
        }
        if (this.blockAccess.dimensionType().skybox() == DimensionType.Skybox.OVERWORLD && this.hasSkyOccluder) {
            if (this.lastOccluderStartAngle != occluderStartAngle ||
                this.lastOccluderEndAngle != occluderEndAngle)
            {
                try (GpuBufferSlice.MappedView view = this.skyOccluderUbo.currentBuffer().map(false, true)) {
                    Std140Builder.intoBuffer(view.data()).putFloat(occluderStartAngle)
                        .putFloat(occluderEndAngle);
                }

                this.lastOccluderEndAngle = occluderEndAngle;
                this.lastOccluderStartAngle = occluderStartAngle;
                this.skyOccluderUbo.rotate();
            }
        }
    }

    private float notGamma(float f) {
        float g = 1.0f - f;
        return 1.0f - g * g * g * g;
    }

    public float getWaterVision() {
        if (!this.areEyesInFluid(FluidTags.WATER)) {
            return 0.0F;
        } else {
            if ((float) this.waterVisionTime >= 600.0F) {
                return 1.0F;
            } else {
                float f2 = Math.clamp((float) this.waterVisionTime / 100.0F, 0.0F, 1.0F);
                float f3 = (float) this.waterVisionTime < 100.0F ? 0.0F :
                    Math.clamp(((float) this.waterVisionTime - 100.0F) / 500.0F, 0.0F, 1.0F);
                return f2 * 0.6F + f3 * 0.39999998F;
            }
        }
    }

    public boolean areEyesInFluid(TagKey<Fluid> tagIn) {
        if (this.blockAccess == null) {
            return false;
        }

        Vec3 pos = getEyePos();
        BlockPos blockpos = BlockPos.containing(pos);
        FluidState fluidstate = this.blockAccess.getFluidState(blockpos);
        return isFluidTagged(fluidstate, tagIn) &&
            pos.y < (double) ((float) blockpos.getY() + fluidstate.getAmount() + 0.11111111F);
    }

    public Vec3 getEyePos() {
        return ClientDataHolderVR.getInstance().vrPlayer.vrdata_room_post.hmd.getPosition();
    }

    private boolean isFluidTagged(Fluid fluid, TagKey<Fluid> tag) {
        // Apparently fluid tags are server side, so we have to hard-code this shit.
        // Thanks Mojang.
        if (tag == FluidTags.WATER) {
            return fluid == Fluids.WATER;
        } else if (tag == FluidTags.LAVA) {
            return fluid == Fluids.LAVA;
        }
        return false;
    }

    private boolean isFluidTagged(FluidState fluidState, TagKey<Fluid> tag) {
        return isFluidTagged(fluidState.getType(), tag);
    }

    public <Value> Value getValue(EnvironmentAttribute<Value> attribute, float partialTicks) {
        ValueProbe<Value> valueProbe = (ValueProbe) this.valueProbes.computeIfAbsent(attribute, ValueProbe::new);
        return valueProbe.get(attribute, partialTicks);
    }

    /**
     * copy of {@link net.minecraft.world.attribute.EnvironmentAttributeProbe.ValueProbe}
     */
    private class ValueProbe<Value> {
        private Value lastValue;
        private @Nullable Value newValue;

        public ValueProbe(final EnvironmentAttribute<Value> attribute) {
            Value value = this.getValueFromLevel(attribute);
            this.lastValue = value;
            this.newValue = value;
        }

        private Value getValueFromLevel(EnvironmentAttribute<Value> attribute) {
            return MenuWorldRenderer.this.environmentAttributes
                .getValue(attribute, MenuWorldRenderer.this.getEyePos(), MenuWorldRenderer.this.biomeInterpolator);
        }

        public boolean tick() {
            if (this.newValue == null) {
                return true;
            } else {
                this.lastValue = this.newValue;
                this.newValue = null;
                return false;
            }
        }

        public Value get(EnvironmentAttribute<Value> attribute, float partialTicks) {
            if (this.newValue == null) {
                this.newValue = this.getValueFromLevel(attribute);
            }
            return attribute.type().partialTickLerp().apply(partialTicks, this.lastValue, this.newValue);
        }
    }

    public static class MenuFogRenderer {
        public Vector4f fogColor = new Vector4f(0F, 0F, 0F, 1.0F);

        private int targetBiomeFog;
        private int previousBiomeFog;
        private long biomeChangedTime;
        private final MenuWorldRenderer menuWorldRenderer;
        private final GpuBuffer emptyBuffer;
        private final MappableRingBuffer fogBuffer;

        public MenuFogRenderer(MenuWorldRenderer menuWorldRenderer) {
            this.menuWorldRenderer = menuWorldRenderer;
            this.fogBuffer = new MappableRingBuffer(() -> "Menuworld Fog UBO",
                GpuBuffer.USAGE_UNIFORM | GpuBuffer.USAGE_MAP_WRITE, FogRenderer.FOG_UBO_SIZE);
            try (MemoryStack memoryStack = MemoryStack.stackPush()) {
                ByteBuffer byteBuffer = memoryStack.malloc(FogRenderer.FOG_UBO_SIZE);
                Std140Builder.intoBuffer(byteBuffer).putVec4(new Vector4f(0.0f)).putFloat(Float.MAX_VALUE)
                    .putFloat(Float.MAX_VALUE).putFloat(Float.MAX_VALUE).putFloat(Float.MAX_VALUE)
                    .putFloat(Float.MAX_VALUE).putFloat(Float.MAX_VALUE);
                this.emptyBuffer = RenderSystem.getDevice()
                    .createBuffer(() -> "Menuworld Empty fog", GpuBuffer.USAGE_UNIFORM, byteBuffer.flip());
            }
        }

        public void close() {
            this.emptyBuffer.close();
            this.fogBuffer.close();
        }

        public void setupFogColor() {
            Vec3 eyePos = this.menuWorldRenderer.getEyePos();

            FogType fogType = getEyeFogType();

            if (fogType == FogType.WATER) {
                this.updateWaterFog();
            } else if (fogType == FogType.LAVA) {
                this.fogColor.x = 0.6F;
                this.fogColor.y = 0.1F;
                this.fogColor.z = 0.0F;
                this.biomeChangedTime = -1L;
            } else if (fogType == FogType.POWDER_SNOW) {
                this.fogColor.x = 0.623f;
                this.fogColor.y = 0.734f;
                this.fogColor.z = 0.785f;
                this.biomeChangedTime = -1L;
            } else {
                this.updateSurfaceFog();
                this.biomeChangedTime = -1L;
            }

            float d0 = (float) ((eyePos.y + this.menuWorldRenderer.getLevel().getGround()) *
                this.menuWorldRenderer.getLevel().getVoidFogYFactor()
            );

			/* no entity available
			MobEffectFogFunction mobEffectFogFunction = FogRenderer.getPriorityFogFunction(entity, f);
			if (mobEffectFogFunction != null) {
				LivingEntity livingEntity = (LivingEntity)entity;
				d0 = mobEffectFogFunction.getModifiedVoidDarkness(livingEntity, livingEntity.getEffect(mobEffectFogFunction.getMobEffect()), d0, f);
			}*/

            if (d0 < 1.0D && fogType != FogType.LAVA && fogType != FogType.POWDER_SNOW) {
                if (d0 < 0.0F) {
                    d0 = 0.0F;
                }

                d0 = d0 * d0;
                this.fogColor.x = this.fogColor.x * d0;
                this.fogColor.y = this.fogColor.y * d0;
                this.fogColor.z = this.fogColor.z * d0;
            }

            // no boss available
			/*if (this.gameRenderer.getDarkenWorldAmount(partialTick) > 0.0F)
			{
				float f = this.gameRenderer.getDarkenWorldAmount(partialTick);
				fogRed = fogRed * (1.0F - f) + fogRed * 0.7F * f;
				fogGreen = fogGreen * (1.0F - f) + fogGreen * 0.6F * f;
				fogBlue = fogBlue * (1.0F - f) + fogBlue * 0.6F * f;
			}*/

            if (fogType == FogType.WATER && this.fogColor.x != 0.0f && this.fogColor.y != 0.0f &&
                this.fogColor.z != 0.0f)
            {
                float f1 = this.menuWorldRenderer.getWaterVision();
                float f3 = Math.min(1.0f / this.fogColor.x, Math.min(1.0f / this.fogColor.y, 1.0f / this.fogColor.z));

                this.fogColor.x = this.fogColor.x * (1.0F - f1) + this.fogColor.x * f3 * f1;
                this.fogColor.y = this.fogColor.y * (1.0F - f1) + this.fogColor.y * f3 * f1;
                this.fogColor.z = this.fogColor.z * (1.0F - f1) + this.fogColor.z * f3 * f1;
            }

            if (OptifineHelper.isOptifineLoaded()) {
                // custom fog colors
                if (fogType == FogType.WATER) {
                    Vec3 colUnderwater = OptifineHelper.getCustomUnderwaterColor(this.menuWorldRenderer.blockAccess,
                        eyePos.x, eyePos.y, eyePos.z);
                    if (colUnderwater != null) {
                        this.fogColor.x = (float) colUnderwater.x;
                        this.fogColor.y = (float) colUnderwater.y;
                        this.fogColor.z = (float) colUnderwater.z;
                    }
                } else if (fogType == FogType.LAVA) {
                    Vec3 colUnderlava = OptifineHelper.getCustomUnderlavaColor(this.menuWorldRenderer.blockAccess,
                        eyePos.x, eyePos.y, eyePos.z);
                    if (colUnderlava != null) {
                        this.fogColor.x = (float) colUnderlava.x;
                        this.fogColor.y = (float) colUnderlava.y;
                        this.fogColor.z = (float) colUnderlava.z;
                    }
                }
            }
        }

        private void updateSurfaceFog() {
            float f = 0.25F + 0.75F * (float) this.menuWorldRenderer.renderDistanceChunks / 32.0F;
            f = 1.0F - (float) Math.pow(f, 0.25);
            Vector3fc skyColor = this.menuWorldRenderer.getSkyColor();

            if (OptifineHelper.isOptifineLoaded()) {
                if (this.menuWorldRenderer.blockAccess.dimensionType().skybox() == DimensionType.Skybox.OVERWORLD) {
                    Vec3 eyePos = this.menuWorldRenderer.getEyePos();
                    skyColor = OptifineHelper.getCustomSkyColor(skyColor, this.menuWorldRenderer.blockAccess, eyePos.x,
                        eyePos.y, eyePos.z);
                } else if (this.menuWorldRenderer.blockAccess.dimensionType().skybox() == DimensionType.Skybox.END) {
                    skyColor = OptifineHelper.getCustomSkyColorEnd(skyColor);
                }
            }

            Vector3fc fogColor = this.menuWorldRenderer.getFogColor();

            if (OptifineHelper.isOptifineLoaded()) {
                if (this.menuWorldRenderer.blockAccess.dimensionType().skybox() == DimensionType.Skybox.OVERWORLD) {
                    Vec3 eyePos = this.menuWorldRenderer.getEyePos();
                    fogColor = OptifineHelper.getCustomFogColor(fogColor, this.menuWorldRenderer.blockAccess, eyePos.x,
                        eyePos.y, eyePos.z);
                } else if (this.menuWorldRenderer.blockAccess.dimensionType().skybox() == DimensionType.Skybox.END) {
                    fogColor = OptifineHelper.getCustomFogColorEnd(fogColor);
                } else if (this.menuWorldRenderer.blockAccess.dimensionType().skybox() == DimensionType.Skybox.NONE) {
                    fogColor = OptifineHelper.getCustomFogColorNether(fogColor);
                }
            }

            this.fogColor.x = fogColor.x();
            this.fogColor.y = fogColor.y();
            this.fogColor.z = fogColor.z();

            if (this.menuWorldRenderer.renderDistanceChunks >= 4) {
                float d0 = Mth.sin(this.menuWorldRenderer.getSunAngle()) > 0.0F ? -1.0F : 1.0F;
                float f5 = ClientDataHolderVR.getInstance().vrPlayer.vrdata_room_post.hmd.getDirection()
                    .rotateY(-this.menuWorldRenderer.worldRotation * Mth.DEG_TO_RAD).dot(d0, 0, 0);

                if (f5 < 0.0F) {
                    f5 = 0.0F;
                }

                if (f5 > 0.0F) {
                    Vector4fc sunriseColor = null;
                    try {
                        sunriseColor = this.menuWorldRenderer.getValue(EnvironmentAttributes.SUNRISE_SUNSET_COLOR,
                            ClientUtils.getCurrentPartialTick());
                    } catch (Exception ignore) {}

                    if (sunriseColor != null && sunriseColor.w() > 0) {
                        f5 = f5 * sunriseColor.w();
                        this.fogColor.x = this.fogColor.x * (1.0F - f5) + sunriseColor.x() * f5;
                        this.fogColor.y = this.fogColor.y * (1.0F - f5) + sunriseColor.y() * f5;
                        this.fogColor.z = this.fogColor.z * (1.0F - f5) + sunriseColor.z() * f5;
                    }
                }
            }

            this.fogColor.x += (skyColor.x() - this.fogColor.x) * f;
            this.fogColor.y += (skyColor.y() - this.fogColor.y) * f;
            this.fogColor.z += (skyColor.z() - this.fogColor.z) * f;

            float f6 = this.menuWorldRenderer.getRainLevel();
            if (f6 > 0.0F) {
                float f4 = 1.0F - f6 * 0.5F;
                float f8 = 1.0F - f6 * 0.4F;
                this.fogColor.x *= f4;
                this.fogColor.y *= f4;
                this.fogColor.z *= f8;
            }

            float f7 = this.menuWorldRenderer.getThunderLevel();
            if (f7 > 0.0F) {
                float f9 = 1.0F - f7 * 0.5F;
                this.fogColor.x *= f9;
                this.fogColor.y *= f9;
                this.fogColor.z *= f9;
            }
            this.biomeChangedTime = -1L;
        }

        private void updateWaterFog() {
            long currentTime = Util.getMillis();
            int waterFogColor = ARGB.colorFromVector3f(this.menuWorldRenderer.getValue(
                EnvironmentAttributes.WATER_FOG_COLOR, ClientUtils.getCurrentPartialTick()));

            if (this.biomeChangedTime < 0L) {
                this.targetBiomeFog = waterFogColor;
                this.previousBiomeFog = waterFogColor;
                this.biomeChangedTime = currentTime;
            }

            int k = this.targetBiomeFog >> 16 & 255;
            int l = this.targetBiomeFog >> 8 & 255;
            int i1 = this.targetBiomeFog & 255;
            int j1 = this.previousBiomeFog >> 16 & 255;
            int k1 = this.previousBiomeFog >> 8 & 255;
            int l1 = this.previousBiomeFog & 255;
            float f = Math.clamp((float) (currentTime - this.biomeChangedTime) / 5000.0F, 0.0F, 1.0F);

            float f1 = Mth.lerp(f, j1, k);
            float f2 = Mth.lerp(f, k1, l);
            float f3 = Mth.lerp(f, l1, i1);
            this.fogColor.x = f1 / 255.0F;
            this.fogColor.y = f2 / 255.0F;
            this.fogColor.z = f3 / 255.0F;

            if (this.targetBiomeFog != waterFogColor) {
                this.targetBiomeFog = waterFogColor;
                this.previousBiomeFog = Mth.floor(f1) << 16 | Mth.floor(f2) << 8 | Mth.floor(f3);
                this.biomeChangedTime = currentTime;
            }
        }

        public void updateFog() {
            FogType fogType = getEyeFogType();

            FogData fogData = new FogData();
            float partialTicks = ClientUtils.getCurrentPartialTick();

            if (fogType == FogType.LAVA) {
                fogData.environmentalStart = 0.25f;
                fogData.environmentalEnd = 1.0f;
            } else if (fogType == FogType.POWDER_SNOW) {
                fogData.environmentalStart = 0.0f;
                fogData.environmentalEnd = 2.0f;
            } else if (fogType == FogType.WATER) {
                fogData.environmentalStart = this.menuWorldRenderer.getValue(
                    EnvironmentAttributes.WATER_FOG_START_DISTANCE, partialTicks);
                fogData.environmentalEnd = this.menuWorldRenderer.getValue(EnvironmentAttributes.WATER_FOG_END_DISTANCE,
                    partialTicks);
            } else if (fogType == FogType.ATMOSPHERIC) {
                fogData.environmentalStart = this.menuWorldRenderer.getValue(EnvironmentAttributes.FOG_START_DISTANCE,
                    partialTicks);
                fogData.environmentalEnd = this.menuWorldRenderer.getValue(EnvironmentAttributes.FOG_END_DISTANCE,
                    partialTicks);
                // rain
                BlockPos center = BlockPos.containing(0, 0, 0);
                Biome biome = this.menuWorldRenderer.blockAccess.getBiome(center).value();
                float lightAmount = Math.clamp(
                    (this.menuWorldRenderer.blockAccess.getBrightness(LightLayer.SKY, center) - 8.0f
                    ) / 7.0f, 0.0f, 1.0f);
                float fog = this.menuWorldRenderer.rainLevel * lightAmount * (biome.hasPrecipitation() ? 1.0f : 0.5f);
                fogData.environmentalStart = Math.min(10, fogData.environmentalStart - 160.0f * fog);
                float minRainFogEnd = Math.min(96.0f, fogData.environmentalEnd);
                fogData.environmentalEnd = Math.max(minRainFogEnd, fogData.environmentalEnd - 256.0f * fog);
                fogData.skyEnd = Math.min(this.menuWorldRenderer.renderDistance,
                    this.menuWorldRenderer.getValue(EnvironmentAttributes.SKY_FOG_END_DISTANCE, partialTicks));
                fogData.cloudEnd = Math.min(Minecraft.getInstance().options.cloudRange().get() * 16,
                    this.menuWorldRenderer.getValue(EnvironmentAttributes.CLOUD_FOG_END_DISTANCE, partialTicks));
            }

            if (fogType != FogType.ATMOSPHERIC) {
                fogData.skyEnd = fogData.environmentalEnd;
                fogData.cloudEnd = fogData.environmentalEnd;
            }

            float h = Math.clamp(this.menuWorldRenderer.renderDistance / 10.0f, 4.0f, 64.0f);
            fogData.renderDistanceStart = this.menuWorldRenderer.renderDistance - h;
            fogData.renderDistanceEnd = this.menuWorldRenderer.renderDistance;

            try (GpuBufferSlice.MappedView mappedView = this.fogBuffer.currentBuffer().map(false, true)) {
                mappedView.data().position(0);
                Std140Builder.intoBuffer(mappedView.data()).putVec4(this.fogColor).putFloat(fogData.environmentalStart)
                    .putFloat(fogData.environmentalEnd).putFloat(fogData.renderDistanceStart)
                    .putFloat(fogData.renderDistanceEnd).putFloat(fogData.skyEnd).putFloat(fogData.cloudEnd);
            }
        }

        private FogType getEyeFogType() {
            FogType fogType = FogType.ATMOSPHERIC;
            if (this.menuWorldRenderer.areEyesInFluid(FluidTags.WATER)) {
                fogType = FogType.WATER;
            } else if (this.menuWorldRenderer.areEyesInFluid(FluidTags.LAVA)) {
                fogType = FogType.LAVA;
            } else if (this.menuWorldRenderer.blockAccess.getBlockState(
                BlockPos.containing(this.menuWorldRenderer.getEyePos())).is(Blocks.POWDER_SNOW))
            {
                fogType = FogType.POWDER_SNOW;
            }
            return fogType;
        }

        public GpuBufferSlice getBuffer(FogRenderer.FogMode fogMode) {
            return switch (fogMode) {
                case NONE -> this.emptyBuffer.slice(0, FogRenderer.FOG_UBO_SIZE);
                case WORLD -> this.fogBuffer.currentBuffer().slice(0, FogRenderer.FOG_UBO_SIZE);
            };
        }

        public void setFog(FogRenderer.FogMode fogMode) {
            RenderSystem.setShaderFog(getBuffer(fogMode));
        }
    }

    private static class FluidStateWrapper extends FluidState {
        private final FluidState fluidState;

        public FluidStateWrapper(FluidState fluidState) {
            super(fluidState.getType(),
                fluidState.getProperties().toArray(s -> new Property<?>[s]),
                fluidState.getValues().map(Property.Value::value).toArray(s -> new Comparable<?>[s]));

            this.fluidState = fluidState;
        }

        @Override
        public boolean is(TagKey<Fluid> tagIn) {
            // Yeah I know this is super dirty, blame Mojang for making FluidTags server-side
            if (tagIn == FluidTags.WATER) {
                return this.getType() == Fluids.WATER;
            } else if (tagIn == FluidTags.LAVA) {
                return this.getType() == Fluids.LAVA;
            }
            return this.fluidState.is(tagIn);
        }
    }
}
