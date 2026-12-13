package org.figuramc.figura.utils;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.renderpearl.api.pipeline.ShaderType;
import net.minecraft.resources.Identifier;

/**
  * Structural pipeline classification helpers.
  *
  * <p>Emissive/glow pipelines use either the entity shader with the
  * {@code EMISSIVE} define (eyes / entity_translucent_emissive) or the
  * dedicated beacon-beam shader pipelines (beacon beams and Figura's
  * cutout/emissive solid material). Both are identified without looking at
  * pipeline names or part names.</p>
  */
public final class RenderPipelineUtils {

    private static final Identifier BEACON_BEAM_SHADER = Identifier.withDefaultNamespace("core/rendertype_beacon_beam");

    private RenderPipelineUtils() {
    }

    public static boolean isEmissive(RenderPipeline pipeline) {
        if (pipeline == null)
            return false;

        // Beacon-beam pipelines use their own shader program and do not carry the
        // entity EMISSIVE define; identify them by their fragment shader.
        if (BEACON_BEAM_SHADER.equals(pipeline.getShaders().get(ShaderType.FRAGMENT)))
            return true;

        for (String flag : pipeline.getShaderDefines().flags()) {
            if ("EMISSIVE".equals(flag))
                return true;
        }

        return false;
    }
}