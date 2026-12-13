package org.figuramc.figura.mixin.render;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import net.minecraft.client.renderer.oit.OitStage;
import net.minecraft.client.renderer.rendertype.PreparedRenderType;
import org.figuramc.figura.FiguraMod;
import org.figuramc.figura.utils.HudRenderContext;
import org.figuramc.figura.utils.HudRenderPipelines;
import org.figuramc.figura.utils.RenderPipelineUtils;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

import java.util.function.Function;

@Mixin(PreparedRenderType.class)
public class PreparedRenderTypeMixin {
    @ModifyVariable(method = "<init>", at = @At("HEAD"), argsOnly = true, index = 2, require = 0)
    private static Function<OitStage, RenderPipeline> figura$hudTextNoDepth(Function<OitStage, RenderPipeline> pipelineProvider) {
        if (pipelineProvider == null)
            return null;

        boolean text = HudRenderContext.isTextPass();
        boolean hud = HudRenderContext.isHudPass();

        if (!text && !hud)
            return pipelineProvider;

        return oitStage -> {
            RenderPipeline pipeline = pipelineProvider.apply(oitStage);
            if (pipeline == null)
                return null;

            boolean emissiveOverlay = hud && RenderPipelineUtils.isEmissive(pipeline);
            if (!text && !emissiveOverlay)
                return pipeline;

            try {
                return text ? HudRenderPipelines.noDepth(pipeline) : HudRenderPipelines.noCull(pipeline);
            } catch (Throwable throwable) {
                FiguraMod.LOGGER.error("[HUD] failed to create overlay pipeline, falling back", throwable);
                return pipeline;
            }
        };
    }
}
