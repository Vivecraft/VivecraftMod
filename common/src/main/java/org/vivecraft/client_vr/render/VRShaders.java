package org.vivecraft.client_vr.render;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.renderpearl.api.GpuFormat;
import com.mojang.renderpearl.api.buffers.GpuBuffer;
import com.mojang.renderpearl.api.buffers.GpuBufferSlice;
import com.mojang.renderpearl.api.pipeline.*;
import com.mojang.renderpearl.api.textures.AddressMode;
import com.mojang.renderpearl.api.textures.FilterMode;
import com.mojang.renderpearl.api.textures.GpuSampler;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.renderer.BindGroupLayouts;
import net.minecraft.client.renderer.ProjectionMatrixBuffer;
import net.minecraft.client.renderer.oit.OitStage;
import net.minecraft.client.renderer.pipeline.RenderPipelines;
import net.minecraft.client.renderer.pipeline.variant.EntityRenderPipelineVariant;
import net.minecraft.client.renderer.pipeline.variant.GuiRenderPipelineVariant;
import net.minecraft.resources.Identifier;
import org.joml.Matrix4f;
import org.vivecraft.client_vr.ClientDataHolderVR;
import org.vivecraft.client_vr.render.helpers.ShaderHelper;
import org.vivecraft.client_vr.render.ubos.LanczosUBO;
import org.vivecraft.client_vr.render.ubos.MixedRealityUBO;
import org.vivecraft.client_vr.render.ubos.PostProcessUBO;

import java.util.Locale;
import java.util.Optional;
import java.util.OptionalDouble;

public class VRShaders {

    public static final String CORE_TEXTURE_SAMPLER = "Sampler0";
    private static final BindGroupLayout CORE_TEXTURE_LAYOUT = BindGroupLayouts.SAMPLER0;
    public static final String CORE_OVERLAY_SAMPLER = "Sampler1";
    private static final BindGroupLayout CORE_OVERLAY_LAYOUT = BindGroupLayouts.SAMPLER1;
    public static final String CORE_LIGHTMAP_SAMPLER = "Sampler2";
    private static final BindGroupLayout CORE_LIGHTMAP_LAYOUT = BindGroupLayouts.SAMPLER2;

    // FSAA shader and its uniforms
    public static LanczosUBO LANCZOS_UBO;
    public static final String LANCZOS_COLOR_SAMPLER = "Sampler0";
    public static final String LANCZOS_DEPTH_SAMPLER = "Sampler1";
    public static final BindGroupLayout LANCZOS_BIND_GROUP = BindGroupLayout.builder()
        .withUniform(LanczosUBO.UBO_NAME, UniformType.UNIFORM_BUFFER)
        .withUniform(LANCZOS_COLOR_SAMPLER, UniformType.COMBINED_IMAGE_SAMPLER)
        .withUniform(LANCZOS_DEPTH_SAMPLER, UniformType.COMBINED_IMAGE_SAMPLER).build();

    public static final RenderPipeline LANCZOS_PIPELINE = RenderPipeline.builder()
        .withLocation(Identifier.fromNamespaceAndPath("vivecraft", "pipeline/vivecraft_lanczos"))
        .withVertexShader(Identifier.fromNamespaceAndPath("vivecraft", "core/lanczos_vr"))
        .withFragmentShader(Identifier.fromNamespaceAndPath("vivecraft", "core/lanczos_vr"))
        .withBindGroupLayout(LANCZOS_BIND_GROUP)
        .withVertexBinding(0, DefaultVertexFormat.POSITION_TEX)
        .withPrimitiveTopology(PrimitiveTopology.QUADS)
        .withColorTargetState(ColorTargetState.DEFAULT)
        .build();

    // mixed reality shader and its uniforms
    public static MixedRealityUBO MIXED_REALITY_UBO;
    public static final String MIXED_REALITY_FIRST_COLOR_SAMPLER = "firstPersonColor";
    public static final String MIXED_REALITY_THIRD_COLOR_SAMPLER = "thirdPersonColor";
    public static final String MIXED_REALITY_THIRD_DEPTH_SAMPLER = "thirdPersonDepth";
    public static final String MIXED_REALITY_GUI_COLOR_SAMPLER = "guiColor";
    public static final int MIXED_REALITY_GUI_FIRST = 1;
    public static final int MIXED_REALITY_GUI_THIRD = 2;
    public static final int MIXED_REALITY_GUI_SEPARATE = 4;
    public static final BindGroupLayout MIXED_REALITY_BIND_GROUP = BindGroupLayout.builder()
        .withUniform(MixedRealityUBO.UBO_NAME, UniformType.UNIFORM_BUFFER)
        .withUniform(MIXED_REALITY_FIRST_COLOR_SAMPLER, UniformType.COMBINED_IMAGE_SAMPLER)
        .withUniform(MIXED_REALITY_THIRD_COLOR_SAMPLER, UniformType.COMBINED_IMAGE_SAMPLER)
        .withUniform(MIXED_REALITY_THIRD_DEPTH_SAMPLER, UniformType.COMBINED_IMAGE_SAMPLER)
        .withUniform(MIXED_REALITY_GUI_COLOR_SAMPLER, UniformType.COMBINED_IMAGE_SAMPLER).build();

    public static final RenderPipeline MIXED_REALITY_PIPELINE = RenderPipeline.builder()
        .withLocation(Identifier.fromNamespaceAndPath("vivecraft", "pipeline/vivecraft_mixed_reality"))
        .withVertexShader(Identifier.fromNamespaceAndPath("vivecraft", "core/passthrough_vr"))
        .withFragmentShader(Identifier.fromNamespaceAndPath("vivecraft", "core/mixedreality_vr"))
        .withBindGroupLayout(MIXED_REALITY_BIND_GROUP)
        .withVertexBinding(0, DefaultVertexFormat.POSITION_TEX)
        .withPrimitiveTopology(PrimitiveTopology.QUADS)
        .withColorTargetState(ColorTargetState.DEFAULT)
        .build();

    // vr post shader and its uniforms
    public static PostProcessUBO POST_PROCESS_UBO;
    public static final String POST_PROCESSING_COLOR_SAMPLER = "Sampler0";
    public static final BindGroupLayout POST_PROCESS_BIND_GROUP = BindGroupLayout.builder()
        .withUniform(PostProcessUBO.UBO_NAME, UniformType.UNIFORM_BUFFER)
        .withUniform(POST_PROCESSING_COLOR_SAMPLER, UniformType.COMBINED_IMAGE_SAMPLER).build();

    public static final RenderPipeline POST_PROCESSING_PIPELINE = RenderPipeline.builder()
        .withLocation(Identifier.fromNamespaceAndPath("vivecraft", "pipeline/vivecraft_post_processing"))
        .withVertexShader(Identifier.fromNamespaceAndPath("vivecraft", "core/passthrough_vr"))
        .withFragmentShader(Identifier.fromNamespaceAndPath("vivecraft", "core/postprocessing_vr"))
        .withBindGroupLayout(POST_PROCESS_BIND_GROUP)
        .withVertexBinding(0, DefaultVertexFormat.POSITION_TEX)
        .withPrimitiveTopology(PrimitiveTopology.QUADS)
        .withColorTargetState(ColorTargetState.DEFAULT)
        .build();

    // blit shader
    public static final String BLIT_VR_COLOR_SAMPLER = "DiffuseSampler";
    public static final BindGroupLayout BLIT_VR_BIND_GROUP = BindGroupLayout.builder()
        .withUniform(BLIT_VR_COLOR_SAMPLER, UniformType.COMBINED_IMAGE_SAMPLER).build();

    public static final RenderPipeline BLIT_VR_PIPELINE = RenderPipeline.builder()
        .withLocation(Identifier.fromNamespaceAndPath("vivecraft", "pipeline/vivecraft_blit"))
        .withVertexShader(Identifier.fromNamespaceAndPath("vivecraft", "core/passthrough_vr"))
        .withFragmentShader(Identifier.fromNamespaceAndPath("vivecraft", "core/blit_vr"))
        .withBindGroupLayout(BLIT_VR_BIND_GROUP)
        .withVertexBinding(0, DefaultVertexFormat.POSITION_TEX)
        .withPrimitiveTopology(PrimitiveTopology.QUADS)
        .withColorTargetState(
            new ColorTargetState(Optional.empty(), ColorTargetState.WRITE_COLOR))
        .build();

    public static final RenderPipeline BLIT_VR_BLEND_PIPELINE = RenderPipeline.builder()
        .withLocation(Identifier.fromNamespaceAndPath("vivecraft", "pipeline/vivecraft_blit"))
        .withVertexShader(Identifier.fromNamespaceAndPath("vivecraft", "core/passthrough_vr"))
        .withFragmentShader(Identifier.fromNamespaceAndPath("vivecraft", "core/blit_vr"))
        .withBindGroupLayout(BLIT_VR_BIND_GROUP)
        .withVertexBinding(0, DefaultVertexFormat.POSITION_TEX)
        .withPrimitiveTopology(PrimitiveTopology.QUADS)
        .withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT))
        .build();

    public static final RenderPipeline GAMMA_CORRECTION_PIPELINE = RenderPipeline.builder()
        .withLocation(Identifier.fromNamespaceAndPath("vivecraft", "pipeline/vivecraft_gamma"))
        .withVertexShader(Identifier.fromNamespaceAndPath("vivecraft", "core/passthrough_vr"))
        .withFragmentShader(Identifier.fromNamespaceAndPath("vivecraft", "core/gamma"))
        .withBindGroupLayout(BLIT_VR_BIND_GROUP)
        .withVertexBinding(0, DefaultVertexFormat.POSITION_TEX)
        .withPrimitiveTopology(PrimitiveTopology.QUADS)
        .withColorTargetState(
            new ColorTargetState(Optional.empty(), ColorTargetState.WRITE_COLOR))
        .build();

    public static final RenderPassLayout GAMMA_CORRECTION_LAYOUT = RenderPassLayout.simple("Gamma Correction",
        GpuFormat.RGBA16_UNORM);

    public static final RenderPipeline SOLID_ALPHA_PIPELINE = RenderPipeline.builder()
        .withLocation(Identifier.fromNamespaceAndPath("vivecraft", "pipeline/vivecraft_solid_alpha"))
        .withVertexShader(Identifier.fromNamespaceAndPath("vivecraft", "core/black_vr"))
        .withFragmentShader(Identifier.fromNamespaceAndPath("vivecraft", "core/black_vr"))
        .withVertexBinding(0, DefaultVertexFormat.POSITION)
        .withPrimitiveTopology(PrimitiveTopology.QUADS)
        .withColorTargetState(
            new ColorTargetState(Optional.empty(), ColorTargetState.WRITE_ALPHA))
        .build();

    public static final GuiPipeline CROSSHAIR_MENU = GuiPipeline.of(
        new GuiRenderPipelineVariant("vivecraft_crosshair_menu_vr", true,
            new ColorTargetState(new BlendFunction(BlendFactor.ONE_MINUS_DST_COLOR, BlendFactor.ZERO,
                BlendFactor.ONE, BlendFactor.ONE))));

    public static final EntityRenderPipelineVariant CROSSHAIR_WORLD_PARAMETERS = new EntityRenderPipelineVariant(
        "crosshair_world_vr",
        new ColorTargetState(new BlendFunction(BlendFactor.ONE_MINUS_DST_COLOR, BlendFactor.ZERO,
            BlendFactor.ONE, BlendFactor.ONE_MINUS_SRC_ALPHA)),
        DepthStencilState.DEFAULT,
        EntityRenderPipelineVariant.Lighting.NONE,
        true,
        false,
        true,
        false,
        false,
        false,
        false,
        false,
        false
    );

    public static final EntityRenderPipelineVariant CROSSHAIR_WORLD_ALWAYS_PARAMETERS = new EntityRenderPipelineVariant(
        "crosshair_world_always_vr",
        new ColorTargetState(new BlendFunction(BlendFactor.ONE_MINUS_DST_COLOR, BlendFactor.ZERO,
            BlendFactor.ONE, BlendFactor.ONE_MINUS_SRC_ALPHA)),
        new DepthStencilState(CompareOp.ALWAYS_PASS, true),
        EntityRenderPipelineVariant.Lighting.NONE,
        true,
        false,
        true,
        false,
        false,
        false,
        false,
        false,
        false
    );

    public static final EntityRenderPipelineVariant ENTITY_SOLID_NO_CARDINAL_LIGHT_PARAMETERS = new EntityRenderPipelineVariant(
        "entity_solid_no_cardinal_light_vr",
        ColorTargetState.DEFAULT,
        DepthStencilState.DEFAULT,
        EntityRenderPipelineVariant.Lighting.NONE,
        false,
        false,
        false,
        false,
        false,
        false,
        false,
        false,
        false
    );

    public static final EntityRenderPipelineVariant ENTITY_TRANSLUCENT_NO_CARDINAL_LIGHT_PARAMETERS = new EntityRenderPipelineVariant(
        "entity_translucent_no_cardinal_light_vr",
        new ColorTargetState(BlendFunction.TRANSLUCENT),
        DepthStencilState.DEFAULT,
        EntityRenderPipelineVariant.Lighting.NONE,
        true,
        false,
        true,
        false,
        false,
        false,
        false,
        false,
        false
    );

    public static final EntityRenderPipelineVariant ENTITY_TRANSLUCENT_NO_CARDINAL_LIGHT_ALWAYS_PARAMETERS = new EntityRenderPipelineVariant(
        "entity_translucent_no_cardinal_light_always_vr",
        new ColorTargetState(BlendFunction.TRANSLUCENT),
        new DepthStencilState(CompareOp.ALWAYS_PASS, true),
        EntityRenderPipelineVariant.Lighting.NONE,
        true,
        false,
        true,
        false,
        false,
        false,
        false,
        false,
        false
    );

    public static final EntityRenderPipelineVariant ENTITY_CUTOUT_NO_CULL_NO_CARDINAL_LIGHT_PARAMETERS = new EntityRenderPipelineVariant(
        "entity_cutout_no_cull_no_cardinal_light_vr",
        ColorTargetState.DEFAULT,
        DepthStencilState.DEFAULT,
        EntityRenderPipelineVariant.Lighting.NONE,
        false,
        false,
        true,
        false,
        false,
        false,
        false,
        false,
        false
    );

    public static final EntityRenderPipelineVariant ENTITY_CUTOUT_NO_CULL_NO_CARDINAL_LIGHT_ALWAYS_PARAMETERS = new EntityRenderPipelineVariant(
        "entity_cutout_no_cull_no_cardinal_light_always_vr",
        ColorTargetState.DEFAULT,
        new DepthStencilState(CompareOp.ALWAYS_PASS, true),
        EntityRenderPipelineVariant.Lighting.NONE,
        false,
        false,
        true,
        false,
        false,
        false,
        false,
        false,
        false
    );

    // end portal shaders
    // need to make our own, because we override the shaders
    public static RenderPipeline endPortalVR(final RenderPipelines.EndPortalParameters params) {
        return RenderPipelines.dynamicPipeline(
            params,
            "end_portal_vr",
            parameters -> {
                RenderPipeline.Builder builder = RenderPipeline.builder(RenderPipelines.GLOBALS_SNIPPET)
                    .withBindGroupLayout(BindGroupLayouts.PROJECTION)
                    .withBindGroupLayout(BindGroupLayouts.DYNAMIC_TRANSFORMS)
                    .withBindGroupLayout(BindGroupLayouts.FOG)
                    .withVertexShader(Identifier.fromNamespaceAndPath("vivecraft", "core/rendertype_end_portal_vr"))
                    .withFragmentShader(Identifier.fromNamespaceAndPath("vivecraft", "core/rendertype_end_portal_vr"))
                    .withBindGroupLayout(BindGroupLayouts.SAMPLER0_SAMPLER1)
                    .withVertexBinding(0, DefaultVertexFormat.POSITION)
                    .withPrimitiveTopology(PrimitiveTopology.QUADS)
                    .withColorTargetState(ColorTargetState.DEFAULT)
                    .withShaderDefine("PORTAL_LAYERS", parameters.isGateway() ? 16 : 15)
                    .withLocation("pipeline/end_" + (parameters.isGateway() ? "gateway" : "portal") +
                        "_vr" + (parameters.isInGui() ? "_gui" : ""));
                if (!parameters.isInGui()) {
                    builder.withDepthStencilState(DepthStencilState.DEFAULT);
                }
                return builder.build();
            }
        );
    }

    public record GuiTexturedVRParameters(boolean depthAlways, OitStage oitStage) {}

    public static RenderPipeline guiTextured(final GuiTexturedVRParameters params) {
        return RenderPipelines.dynamicPipeline(
            params,
            "gui",
            parameters -> {
                RenderPipeline.Builder builder = RenderPipeline.builder(RenderPipelines.GLOBALS_SNIPPET)
                    .withBindGroupLayout(BindGroupLayouts.PROJECTION)
                    .withBindGroupLayout(BindGroupLayouts.DYNAMIC_TRANSFORMS)
                    .withPrimitiveTopology(PrimitiveTopology.QUADS)
                    .withVertexShader("core/position_tex_color")
                    .withFragmentShader("core/position_tex_color")
                    .withBindGroupLayout(BindGroupLayouts.SAMPLER0)
                    .withVertexBinding(0, DefaultVertexFormat.POSITION_TEX_COLOR);

                return RenderPipelines.finishDynamicPipeline(builder,
                    "gui_textured" + (parameters.depthAlways ? "_always" : "") + "_vr",
                    true,
                    parameters.oitStage,
                    nonOitBuilder -> nonOitBuilder
                        .withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT))
                        .withDepthStencilState(parameters.depthAlways ?
                            new DepthStencilState(CompareOp.ALWAYS_PASS, true) :
                            DepthStencilState.DEFAULT),
                    null, null, null, null);
            }
        );
    }

    public record DebugPrimitiveVRParameters(PrimitiveTopology topology, boolean depthAlways, OitStage oitStage) {}

    public static RenderPipeline debugPrimitive(DebugPrimitiveVRParameters params) {
        return RenderPipelines.dynamicPipeline(
            params,
            "debug_primitive",
            parameters -> {
                RenderPipeline.Builder builder = RenderPipeline.builder(RenderPipelines.GLOBALS_SNIPPET)
                    .withBindGroupLayout(BindGroupLayouts.PROJECTION)
                    .withBindGroupLayout(BindGroupLayouts.DYNAMIC_TRANSFORMS)
                    .withFragmentShader("core/position_color")
                    .withVertexShader("core/position_color")
                    .withVertexBinding(0, DefaultVertexFormat.POSITION_COLOR)
                    .withCull(false);

                builder.withPrimitiveTopology(parameters.topology);
                return RenderPipelines.finishDynamicPipeline(
                    builder,
                    "debug_primitive_" + parameters.topology.name().toLowerCase(Locale.ROOT) +
                        (parameters.depthAlways ? "_always" : "") + "_vr",
                    true,
                    parameters.oitStage,
                    nonOitBuilder -> nonOitBuilder
                        .withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT))
                        .withDepthStencilState(parameters.depthAlways ?
                            new DepthStencilState(CompareOp.ALWAYS_PASS, false) :
                            DepthStencilState.DEFAULT),
                    null, null, null, null);
            }
        );
    }

    public static RenderPipeline textNoCull(final RenderPipelines.TextParameters params) {
        return RenderPipelines.dynamicPipeline(
            params,
            "text_no_cull",
            parameters -> {
                RenderPipeline.Builder builder = RenderPipeline.builder(RenderPipelines.GLOBALS_SNIPPET)
                    .withBindGroupLayout(BindGroupLayouts.PROJECTION)
                    .withBindGroupLayout(BindGroupLayouts.DYNAMIC_TRANSFORMS)
                    .withBindGroupLayout(BindGroupLayouts.SAMPLER0)
                    .withCull(false)
                    .withVertexShader("core/text")
                    .withFragmentShader("core/text")
                    .withPrimitiveTopology(PrimitiveTopology.QUADS);
                if (parameters.variant().affectedByFogAndLight()) {
                    builder.withBindGroupLayout(BindGroupLayouts.FOG)
                        .withBindGroupLayout(BindGroupLayouts.SAMPLER2)
                        .withVertexBinding(0, DefaultVertexFormat.POSITION_TEX_LIGHTMAP_COLOR)
                        .withShaderDefine("AFFECTED_BY_FOG_AND_LIGHT");
                } else {
                    builder.withVertexBinding(0, DefaultVertexFormat.POSITION_TEX_COLOR);
                }

                if (parameters.variant().isGrayscale()) {
                    builder.withShaderDefine("IS_GRAYSCALE");
                }

                return RenderPipelines.finishDynamicPipeline(
                    builder,
                    "text_no_cull_" + parameters.variant().name().toLowerCase(Locale.ROOT),
                    parameters.variant().supportsOit(),
                    parameters.oitStage(),
                    nonOitBuilder -> {
                        nonOitBuilder.withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT));
                        if (parameters.variant().hasPolygonOffset()) {
                            nonOitBuilder.withDepthStencilState(
                                new DepthStencilState(CompareOp.GREATER_THAN_OR_EQUAL, true, 1.0F, 10.0F));
                        } else if (parameters.variant().affectedByFogAndLight()) {
                            nonOitBuilder.withDepthStencilState(DepthStencilState.DEFAULT);
                        } else {
                            nonOitBuilder.withDepthStencilState(Optional.empty());
                        }
                    },
                    null, null, null, null
                );
            }
        );
    }

    private static GpuSampler GUI_SAMPLER;
    private static GpuSampler GUI_SAMPLER_AF;

    private static ProjectionMatrixBuffer UNDISTORTED_PROJ;
    public static GpuBufferSlice UNDISTORTED_PROJ_BUFFER;

    public static GpuBuffer BLIT_QUAD_BUFFER;

    public static GpuSampler getGuiSampler() {
        if (GUI_SAMPLER == null || GUI_SAMPLER_AF == null) {
            updateGuiSampler();
        }
        return ClientDataHolderVR.getInstance().vrSettings.guiAnisotropicFiltering ? GUI_SAMPLER_AF : GUI_SAMPLER;
    }

    public static void updateGuiSampler() {
        if (GUI_SAMPLER != null) {
            GUI_SAMPLER.close();
            GUI_SAMPLER = null;
        }
        if (GUI_SAMPLER_AF != null) {
            GUI_SAMPLER_AF.close();
            GUI_SAMPLER_AF = null;
        }
        GUI_SAMPLER = RenderSystem.getDevice()
            .createSampler(AddressMode.CLAMP_TO_EDGE, AddressMode.CLAMP_TO_EDGE, FilterMode.LINEAR, FilterMode.LINEAR,
                1, OptionalDouble.empty());
        GUI_SAMPLER_AF = RenderSystem.getDevice()
            .createSampler(AddressMode.CLAMP_TO_EDGE, AddressMode.CLAMP_TO_EDGE, FilterMode.LINEAR, FilterMode.LINEAR,
                RenderSystem.getDevice().getDeviceInfo().limits().maxAnisotropy(), OptionalDouble.empty());
    }

    public static void setUndistortedProj(Matrix4f proj) {
        UNDISTORTED_PROJ_BUFFER = UNDISTORTED_PROJ.getBuffer(proj);
    }

    private VRShaders() {}

    public static void init() {
        MIXED_REALITY_UBO = new MixedRealityUBO();
        POST_PROCESS_UBO = new PostProcessUBO();
        LANCZOS_UBO = new LanczosUBO();
        UNDISTORTED_PROJ = new ProjectionMatrixBuffer("undistorted");
        BLIT_QUAD_BUFFER = RenderSystem.getDevice()
            .createBuffer(() -> "vr blit quad vertex buffer", GpuBuffer.USAGE_VERTEX | GpuBuffer.USAGE_COPY_DST,
                6L * DefaultVertexFormat.POSITION_TEX.getVertexSize());
    }

    public static void close() {
        if (MIXED_REALITY_UBO != null) {
            MIXED_REALITY_UBO.close();
            MIXED_REALITY_UBO = null;
        }
        if (POST_PROCESS_UBO != null) {
            POST_PROCESS_UBO.close();
            POST_PROCESS_UBO = null;
        }
        if (LANCZOS_UBO != null) {
            LANCZOS_UBO.close();
            LANCZOS_UBO = null;
        }
        if (GUI_SAMPLER != null) {
            GUI_SAMPLER.close();
            GUI_SAMPLER = null;
        }
        if (GUI_SAMPLER_AF != null) {
            GUI_SAMPLER_AF.close();
            GUI_SAMPLER_AF = null;
        }
        if (UNDISTORTED_PROJ != null) {
            UNDISTORTED_PROJ.close();
            UNDISTORTED_PROJ = null;
            UNDISTORTED_PROJ_BUFFER = null;
        }
        if (BLIT_QUAD_BUFFER != null) {
            BLIT_QUAD_BUFFER.close();
            BLIT_QUAD_BUFFER = null;
        }
        ShaderHelper.close();
    }
}
