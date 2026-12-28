package org.vivecraft.client_vr.menuworlds;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.core.*;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import net.minecraft.world.attribute.*;
import net.minecraft.world.clock.ClockInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.flag.FeatureFlagSet;
import net.minecraft.world.level.CardinalLighting;
import net.minecraft.world.level.ColorResolver;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeManager;
import net.minecraft.world.level.biome.NoiseBiomeResolver;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.border.WorldBorder;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.dimension.DimensionType;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.lighting.LevelLightEngine;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.joml.Vector3f;
import org.vivecraft.client.utils.ClientUtils;

import javax.annotation.Nullable;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

public class FakeBlockAccess implements LevelReader, BlockAndTintGetter, NoiseBiomeResolver {
    private final int version;
    private final long seed;
    private final DimensionType dimensionType;
    private final boolean isFlat;
    private final BlockState[] blocks;
    private final byte[] skylightmap;
    private final byte[] blocklightmap;
    private final Biome[] biomemap;

    private final short[][] heightmap;
    private final int xSize;
    private final int ySize;
    private final int zSize;
    private float ground;

    // same as ground, but includes an optional vertical view offset
    public float effectiveGround;

    private final float rotation;
    private final boolean rain;
    private final boolean thunder;

    private final BiomeManager biomeManager;
    private EnvironmentAttributeSystem environmentAttributes;

    public FakeBlockAccess(
        int version, long seed, BlockState[] blocks, byte[] skylightmap, byte[] blocklightmap, Biome[] biomemap,
        short[][] heightmap, int xSize, int ySize, int zSize, int ground, DimensionType dimensionType, boolean isFlat,
        float rotation, boolean rain, boolean thunder)
    {
        this.version = version;
        this.seed = seed;
        this.blocks = blocks;
        this.skylightmap = skylightmap;
        this.blocklightmap = blocklightmap;
        this.biomemap = biomemap;
        this.heightmap = heightmap;
        this.xSize = xSize;
        this.ySize = ySize;
        this.zSize = zSize;
        this.ground = ground - dimensionType.minY();
        this.dimensionType = dimensionType;
        this.isFlat = isFlat;

        this.rotation = rotation;
        this.rain = rain;
        this.thunder = thunder;

        this.biomeManager = new BiomeManager(this, BiomeManager.obfuscateSeed(seed));

        // set the ground to the height of the center block
        BlockPos pos = new BlockPos(0, (int) this.ground, 0);
        BlockState standing = blocks[encodeCoords(pos)];
        this.ground += (float) Math.max(standing.getCollisionShape(this, pos).max(Direction.Axis.Y), 0.0);
        this.effectiveGround = this.ground;
    }

    @SuppressWarnings("unchecked")
    protected EnvironmentAttributeSystem buildEnvironmentAttribute(MenuWorldRenderer renderer) {
        EnvironmentAttributeSystem.Builder builder = EnvironmentAttributeSystem.builder();
        // this is taken from EnvironmentAttributeSystem.addDefaultLayers
        builder.addConstantLayer(this.dimensionType.attributes());

        Arrays.stream(this.biomemap).flatMap(biome -> biome.getAttributes().keySet().stream()).distinct().forEach(
            (environmentAttribute) -> builder.addPositionalLayer((EnvironmentAttribute) environmentAttribute,
                (object, vec3, spatialAttributeInterpolator) -> {
                    if (spatialAttributeInterpolator != null && environmentAttribute.isSpatiallyInterpolated()) {
                        return spatialAttributeInterpolator.applyAttributeLayer(
                            (EnvironmentAttribute) environmentAttribute, object);
                    } else {
                        Holder<Biome> holder = this.biomeManager.getBiome(Mth.floor(vec3.x), Mth.floor(vec3.y),
                            Mth.floor(vec3.z));
                        return holder.value().getAttributes()
                            .applyModifier((EnvironmentAttribute) environmentAttribute, object);
                    }
                }));

        if (this.dimensionType().hasSkyLight() && !this.dimensionType().hasCeiling() &&
            this.dimensionType().skybox() != DimensionType.Skybox.END)
        {
            WeatherAttributes.addBuiltinLayers(builder, new WeatherAttributes.WeatherAccess() {
                @Override
                public float rainLevel() {
                    return renderer.getRainLevel();
                }

                @Override
                public float thunderLevel() {
                    return renderer.getThunderLevel();
                }
            });
        }

        ClockInstance instance = new ClockInstance() {
            @Override
            public long totalTicks() {
                return renderer.time;
            }

            @Override
            public float partialTick() {
                return ClientUtils.getCurrentPartialTick();
            }

            @Override
            public float rate() {
                return 0;
            }

            @Override
            public boolean isPaused() {
                return false;
            }
        };

        this.dimensionType.timelines()
            .forEach((timeline) -> builder.addTimelineLayer(timeline, (definition) -> instance));

        Vector3f flashColor = new Vector3f(0.8F, 0.8F, 1.0F);
        builder.addTimeBasedLayer(EnvironmentAttributes.SKY_COLOR, (skyColor, cacheTickId) -> {
            if (renderer.getSkyFlashTime() <= 0) return skyColor;
            return ARGB.srgbLerp(0.22f, skyColor, flashColor);
        });
        builder.addTimeBasedLayer(EnvironmentAttributes.SKY_LIGHT_FACTOR,
            (skyFactor, cacheTickId) -> renderer.getSkyFlashTime() > 0 ? 1.0f : skyFactor);
        this.environmentAttributes = builder.build();
        return this.environmentAttributes;
    }

    private int encodeCoords(int x, int z) {
        return z * this.xSize + x;
    }

    private int encodeCoords(int x, int y, int z) {
        return ((y + (int) this.effectiveGround) * this.zSize + (z + this.zSize / 2)) * this.xSize +
            (x + this.xSize / 2);
    }

    private int encodeCoords(BlockPos pos) {
        return encodeCoords(pos.getX(), pos.getY(), pos.getZ());
    }

    private boolean checkCoords(int x, int y, int z) {
        return x >= -this.xSize / 2 && y >= -(int) this.effectiveGround && z >= -this.zSize / 2 && x < this.xSize / 2 &&
            y < this.ySize - (int) this.effectiveGround && z < this.zSize / 2;
    }

    private boolean checkCoords(BlockPos pos) {
        return checkCoords(pos.getX(), pos.getY(), pos.getZ());
    }

    public float getGround() {
        return this.effectiveGround;
    }

    public void setGroundOffset(float offset) {
        this.effectiveGround = this.ground + offset;
    }

    public int getXSize() {
        return this.xSize;
    }

    public int getYSize() {
        return this.ySize;
    }

    public int getZSize() {
        return this.zSize;
    }

    public long getSeed() {
        return this.seed;
    }

    public float getRotation() {
        return this.rotation;
    }

    public boolean getRain() {
        return this.rain;
    }

    public boolean getThunder() {
        return this.thunder;
    }

    @Override
    public DimensionType dimensionType() {
        return this.dimensionType;
    }

    @Override
    public EnvironmentAttributeReader environmentAttributes() {
        return this.environmentAttributes;
    }

    public double getVoidFogYFactor() {
        return this.isFlat ? 1.0D : 0.03125D;
    }

    public double getHorizon() {
        return this.isFlat ? -this.effectiveGround : 63.0D - this.effectiveGround + getMinY();
    }

    @Override
    public BlockState getBlockState(BlockPos pos) {
        if (!checkCoords(pos)) {
            return Blocks.BEDROCK.defaultBlockState();
        }

        BlockState state = this.blocks[encodeCoords(pos)];
        return state != null ? state : Blocks.AIR.defaultBlockState();
    }

    @Override
    public FluidState getFluidState(BlockPos pos) {
        return getBlockState(pos).getFluidState();
    }

    @Override
    public BlockEntity getBlockEntity(BlockPos pos) {
        return null; // You're a funny guy, I kill you last
    }

    @Override
    public Holder<Biome> getBiome(BlockPos pos) {
        // the default LevelReader lookup returns null on 26.4, use the menuworld biome data
        return this.biomeManager.getBiome(pos);
    }

    @Override
    public int getBlockTint(BlockPos blockPosIn, ColorResolver colorResolverIn) {
        int i = Minecraft.getInstance().options.biomeBlendRadius().get();

        if (i == 0) {
            return colorResolverIn.getColor(this.getBiome(blockPosIn).value(), blockPosIn.getX(), blockPosIn.getZ());
        } else {
            int count = (i * 2 + 1) * (i * 2 + 1);
            int r = 0, g = 0, b = 0;
            Cursor3D cursor3D = new Cursor3D(blockPosIn.getX() - i, blockPosIn.getY(), blockPosIn.getZ() - i,
                blockPosIn.getX() + i, blockPosIn.getY(), blockPosIn.getZ() + i);

            BlockPos.MutableBlockPos blockPos = new BlockPos.MutableBlockPos();
            while (cursor3D.advance()) {
                blockPos.set(cursor3D.nextX(), cursor3D.nextY(), cursor3D.nextZ());
                int color = colorResolverIn.getColor(this.getBiome(blockPos).value(), blockPos.getX(), blockPos.getZ());
                r += (color & 0x00FF0000) >> 16;
                g += (color & 0x0000FF00) >> 8;
                b += color & 0x000000FF;
            }

            return 255 << 24 | (r / count & 255) << 16 | (g / count & 255) << 8 | b / count & 255;
        }
    }

    @Override
    public int getBrightness(LightLayer type, BlockPos pos) {
        if (!checkCoords(pos)) {
            return 0;
        }

        if (type == LightLayer.SKY) {
            return this.dimensionType.hasSkyLight() ? this.skylightmap[encodeCoords(pos)] : 0;
        } else {
            return type == LightLayer.BLOCK ? this.blocklightmap[encodeCoords(pos)] : 0;
        }
    }

    @Override
    public int getRawBrightness(BlockPos pos, int amount) {
        if (!checkCoords(pos.getX(), 0, pos.getZ())) {
            return 0;
        }

        if (pos.getY() < 0) {
            return 0;
        } else if (pos.getY() >= 256) {
            int light = 15 - amount;
            if (light < 0) {
                light = 0;
            }
            return light;
        } else {
            int light = (this.dimensionType.hasSkyLight() ? this.skylightmap[encodeCoords(pos)] : 0) - amount;
            int blockLight = this.blocklightmap[encodeCoords(pos)];

            if (blockLight > light) {
                light = blockLight;
            }
            return light;
        }
    }


    @Override
    public CardinalLighting cardinalLighting() {
        return this.dimensionType().cardinalLightType().get();
    }

    @Override
    public boolean hasChunk(int x, int z) {
        return checkCoords(x * 16, 0, z * 16); // :thonk:
    }

    @Override
    public ChunkAccess getChunk(int x, int z, ChunkStatus requiredStatus, boolean nonnull) {
        return null; // �\_(?)_/�
    }

    @Override
    public int getHeight(Heightmap.Types heightmapType, int x, int z) {
        if (heightmapType == Heightmap.Types.MOTION_BLOCKING) {
            return getHeightBlocking(x, z);
        }
        return 0; // �\_(?)_/�
    }

    public int getHeightBlocking(int x, int z) {
        return this.heightmap[x + this.xSize / 2][z + this.zSize / 2] - (int) this.effectiveGround;
    }

    @Override
    public BlockPos getHeightmapPos(Heightmap.Types heightmapType, BlockPos pos) {
        return BlockPos.ZERO; // �\_(?)_/�
    }

    @Override
    public int getSkyDarken() {
        return 0; // idk this is just what RenderChunkCache does
    }

    @Override
    public WorldBorder getWorldBorder() {
        return new WorldBorder();
    }

    @Override
    public boolean isUnobstructed(Entity entityIn, VoxelShape shape) {
        return false; // ???
    }

    @Override
    public List<VoxelShape> getEntityCollisions(@Nullable Entity entityIn, AABB aabb) {
        return Collections.emptyList(); // nani
    }

    @Override
    public boolean isEmptyBlock(BlockPos pos) {
        return this.getBlockState(pos).isAir();
    }

    @Override
    public Holder<Biome> getNoiseBiome(int x, int y, int z) {
        int xMoved = x + this.xSize / 8;
        int yMoved = y + (int) this.effectiveGround / 4;
        int zMoved = z + this.zSize / 8;
        if (!checkCoords(x * 4, y * 4, z * 4)) {
            xMoved = Math.clamp(xMoved, 0, this.xSize / 4 - 1);
            yMoved = Math.clamp(yMoved, 0, (this.ySize - (int) this.effectiveGround) / 4 - 1);
            zMoved = Math.clamp(zMoved, 0, this.zSize / 4 - 1);
        }
        return Holder.direct(this.biomemap[(yMoved * (this.zSize / 4) + zMoved) * (this.xSize / 4) + xMoved]);
    }

    @Override
    public int getDirectSignal(BlockPos pos, Direction direction) {
        return 0;
    }

    @Override
    public boolean isClientSide() {
        return false;
    }

    @Override
    public int getSeaLevel() {
        return (int) (63 - this.effectiveGround + getMinY()); // magic number
    }

    @Override
    public LevelLightEngine getLightEngine() {
        return null; // uh?
    }

    public BiomeManager getBiomeManager() {
        return this.biomeManager;
    }

    @Override
    public Holder<Biome> getUncachedBiome(int x, int y, int z) {
        return null;
    }

    @Override
    public RegistryAccess registryAccess() {
        return null;
    }

    @Override
    public FeatureFlagSet enabledFeatures() {
        return null;
    }
}
