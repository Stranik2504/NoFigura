package org.figuramc.figura.mixin.render.layers;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.CapeLayer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.figuramc.figura.avatar.Avatar;
import org.figuramc.figura.avatar.AvatarManager;
import org.figuramc.figura.ducks.FiguraEntityRenderStateExtension;
import org.figuramc.figura.ducks.FiguraSubmitCallBackExtension;
import org.figuramc.figura.ducks.PlayerModelCapeAccessor;
import org.figuramc.figura.lua.api.vanilla_model.VanillaPart;
import org.figuramc.figura.mixin.ClientAvatarStateAccessor;
import org.figuramc.figura.permissions.Permissions;
import org.figuramc.figura.utils.RenderUtils;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(CapeLayer.class)
public abstract class CapeLayerMixin extends RenderLayer<AvatarRenderState, PlayerModel> {
    @Shadow @Final private HumanoidModel<AvatarRenderState> model;

    public CapeLayerMixin(RenderLayerParent<AvatarRenderState, PlayerModel> renderLayerParent) {
        super(renderLayerParent);
    }

    @Inject(method = "submit(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;ILnet/minecraft/client/renderer/entity/state/AvatarRenderState;FF)V", at = @At("HEAD"))
    private void preRender(PoseStack pose, SubmitNodeCollector submitNodeCollector, int i, AvatarRenderState playerRenderState, float f, float g, CallbackInfo ci) {
        ItemStack itemStack = playerRenderState.chestEquipment;
        if (playerRenderState.isInvisible || itemStack.is(Items.ELYTRA))
            return;

        Avatar localAvatar = AvatarManager.getAvatar(playerRenderState);
        if (localAvatar == null)
            return;

        // Acquire reference to fake cloak
        ModelPart fakeCloak = ((PlayerModelCapeAccessor) model).figura$getFakeCloak();
        ModelPart realCloak = ((PlayerModelCapeAccessor) model).figura$getCloak();

        // Do math for fake cloak
        fakeCloak.loadPose(realCloak.storePose());

        // REFERENCED FROM CODE IN CapeLayer (CapeFeatureRenderer for Yarn), logic now in ClientAvatarState
        AbstractClientPlayer entity = (AbstractClientPlayer) (Minecraft.getInstance().level.getEntity(playerRenderState.id));
        float tickDelta = ((FiguraEntityRenderStateExtension)playerRenderState).figura$getTickDelta();

        ClientAvatarStateAccessor entityState = (ClientAvatarStateAccessor) entity.avatarState();
        double d = Mth.lerp(tickDelta, entityState.figura$xCloakO(), entityState.figura$xCloak()) - Mth.lerp(tickDelta, entity.xo, entity.getX());
        double e = Mth.lerp(tickDelta, entityState.figura$yCloakO(), entityState.figura$yCloak()) - Mth.lerp(tickDelta, entity.yo, entity.getY());
        double m = Mth.lerp(tickDelta, entityState.figura$zCloakO(), entityState.figura$zCloak()) - Mth.lerp(tickDelta, entity.zo, entity.getZ());
        float n = Mth.rotLerp(tickDelta, entity.yBodyRotO, entity.yBodyRot);
        n = (float) Math.toRadians(n);
        double o = Mth.sin(n);
        double p = -Mth.cos(n);
        float q = (float) e * 10f;
        q = Math.clamp(q, -6f, 32f);
        float r = (float) (d * o + m * p) * 100f;
        r = Math.clamp(r, 0f, 150f);
        float s = (float) (d * p - m * o) * 100f;
        s = Math.clamp(s, -20f, 20f);
        r = Math.max(r, 0f);
        float t = Mth.lerp(tickDelta, entityState.figura$bobO(), entityState.figura$bob());
        q += Mth.sin(Mth.lerp(tickDelta, entityState.figura$walkDistO(), entityState.figura$walkDist()) * 6f) * 32f * t;

        // Just going to ignore the fact that vanilla uses XZY rotation order for capes...
        // As a result, the cape rotation is slightly off.
        // Another inaccuracy results from the fact that the cape also moves its position without moving its pivot point,
        // I'm pretty sure. This is due to it using the matrix stack instead of setting x,y,z,xRot,yRot,zRot on the parts.
        // The cape functions completely differently than all other model parts of the player. Quite frankly,
        // I don't want to deal with it any more than I already have, and I'm just going to leave this alone now and call it
        // close enough.

        // If someone wants to spend the time to correct these inaccuracies for us, feel free to make a pull request.

        // pos
        if (itemStack.isEmpty() || (localAvatar.luaRuntime != null && !localAvatar.luaRuntime.vanilla_model.CHESTPLATE_BODY.checkVisible())) {
            if (entity.isCrouching()) {
                q += 25f;
                fakeCloak.y = 2.25f;
                fakeCloak.z = -0.25f;
            } else {
                fakeCloak.y = 0f;
                fakeCloak.z = 0f;
            }
        } else if (entity.isCrouching()) {
            q += 25f;
            fakeCloak.y = 0.85f;
            fakeCloak.z = 0.15f;
        } else {
            fakeCloak.y = -1f;
            fakeCloak.z = 1f;
        }


        float finalR = r;
        float finalS = s;
        float finalQ = q;

        FiguraSubmitCallBackExtension submitCallBackExtension = (FiguraSubmitCallBackExtension) (Object) model;

        submitCallBackExtension.figura$addPreRenderingCallback((multiBufferSource, poseStack) -> {
            // rot
            fakeCloak.setRotation(
                    (float) Math.toRadians(6f + finalR / 2f + finalQ),
                    (float) -Math.toRadians(finalS / 2f),
                    (float) Math.toRadians(finalS / 2f)
            );

            // Copy rotations from fake cloak
            if (localAvatar.luaRuntime != null) {
                VanillaPart part = localAvatar.luaRuntime.vanilla_model.CAPE;
                part.save(model);
                if (localAvatar.permissions.get(Permissions.VANILLA_MODEL_EDIT) == 1)
                    part.preTransform(model);
            }

            // Setup visibility for real cloak
            if (RenderUtils.vanillaModelAndScript(localAvatar))
                localAvatar.luaRuntime.vanilla_model.CAPE.posTransform(model);

            return true;
        });

        PoseStack poseStack = new PoseStack();
        poseStack.pushPose();
        poseStack.last().set(pose.last());

        fakeCloak.setRotation(
            (float) Math.toRadians(6f + finalR / 2f + finalQ),
            (float) -Math.toRadians(finalS / 2f),
            (float) Math.toRadians(finalS / 2f)
        );

        // Copy rotations from fake cloak
        if (localAvatar.luaRuntime != null) {
            VanillaPart part = localAvatar.luaRuntime.vanilla_model.CAPE;
            part.save(model);
            if (localAvatar.permissions.get(Permissions.VANILLA_MODEL_EDIT) == 1)
                part.preTransform(model);
        }

        localAvatar.capeRender(entity, poseStack, submitNodeCollector, playerRenderState.lightCoords, tickDelta, fakeCloak);

        submitCallBackExtension.figura$addPostRenderingCallback(() -> {
            if (localAvatar.luaRuntime != null)
                localAvatar.luaRuntime.vanilla_model.CAPE.restore(model);
        });
    }

    @Inject(method = "submit(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;ILnet/minecraft/client/renderer/entity/state/AvatarRenderState;FF)V", at = @At("RETURN"))
    private void figura$flushUnsubmittedCallbacks(PoseStack pose, SubmitNodeCollector submitNodeCollector, int i, AvatarRenderState playerRenderState, float f, float g, CallbackInfo ci) {
        FiguraSubmitCallBackExtension ext = (FiguraSubmitCallBackExtension) (Object) model;
        ext.figura$getPreRenderingCallbacks().clear();

        java.util.List<Runnable> post = ext.figura$getPostRenderingCallbacks();

        if (!post.isEmpty()) {
            for (Runnable callback : post)
                callback.run();

            post.clear();
        }
    }
}
