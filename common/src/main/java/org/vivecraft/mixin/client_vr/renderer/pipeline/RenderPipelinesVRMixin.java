package org.vivecraft.mixin.client_vr.renderer.pipeline;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.renderpearl.api.pipeline.CompareOp;
import com.mojang.renderpearl.api.pipeline.DepthStencilState;
import net.minecraft.client.renderer.oit.OitStage;
import net.minecraft.client.renderer.pipeline.RenderPipelines;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Group;

@Mixin(RenderPipelines.class)
public class RenderPipelinesVRMixin {

    @Group(name = "oitAlwaysDepth", min = 1, max = 1)
    @WrapOperation(method = "finishDynamicPipeline(Lcom/mojang/blaze3d/pipeline/RenderPipeline$Builder;Ljava/lang/String;ZLnet/minecraft/client/renderer/oit/OitStage;Ljava/util/function/Consumer;Ljava/util/function/Consumer;Ljava/util/function/Consumer;Ljava/util/function/Consumer;Ljava/lang/String;)Lcom/mojang/blaze3d/pipeline/RenderPipeline;", at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/pipeline/RenderPipeline$Builder;build()Lcom/mojang/blaze3d/pipeline/RenderPipeline;"), require = 0, expect = 0)
    private static RenderPipeline vivecraft$oitAlwaysDepth(
        RenderPipeline.Builder instance, Operation<RenderPipeline> original, @Local(argsOnly = true) OitStage oitStage,
        @Local(argsOnly = true, ordinal = 0) String baseName)
    {
        if (oitStage != null && baseName.endsWith("_always_vr")) {
            // the per oit pass snippets override our depth state
            instance.withDepthStencilState(new DepthStencilState(CompareOp.ALWAYS_PASS, false));
        }
        return original.call(instance);
    }

    @Group(name = "oitAlwaysDepth", min = 1, max = 1)
    @WrapOperation(method = "Lnet/minecraft/client/renderer/pipeline/RenderPipelines;finishDynamicPipeline(Lcom/mojang/blaze3d/pipeline/RenderPipeline$Builder;Lnet/minecraft/resources/Identifier;ZLnet/minecraft/client/renderer/oit/OitStage;Ljava/util/function/Consumer;Ljava/util/function/Consumer;Ljava/util/function/Consumer;Ljava/util/function/Consumer;Ljava/lang/String;)Lcom/mojang/blaze3d/pipeline/RenderPipeline;", at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/pipeline/RenderPipeline$Builder;build()Lcom/mojang/blaze3d/pipeline/RenderPipeline;"), require = 0, expect = 0)
    private static RenderPipeline vivecraft$oitAlwaysDepthNeoforge(
        RenderPipeline.Builder instance, Operation<RenderPipeline> original, @Local(argsOnly = true) OitStage oitStage,
        @Local(argsOnly = true, ordinal = 0) Identifier baseName)
    {
        if (oitStage != null && baseName.getPath().endsWith("_always_vr")) {
            // the per oit pass snippets override our depth state
            instance.withDepthStencilState(new DepthStencilState(CompareOp.ALWAYS_PASS, false));
        }
        return original.call(instance);
    }
}
