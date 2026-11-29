package org.figuramc.figura.mixin.gui;

import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.layouts.GridLayout;
import net.minecraft.client.gui.layouts.LayoutElement;
import net.minecraft.client.gui.layouts.LinearLayout;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import org.figuramc.figura.avatar.AvatarManager;
import org.figuramc.figura.config.Configs;
import org.figuramc.figura.gui.screens.WardrobeScreen;
import org.figuramc.figura.gui.widgets.Button;
import org.figuramc.figura.utils.FiguraIdentifier;
import org.figuramc.figura.utils.FiguraText;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Slice;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.LocalCapture;

@Mixin(PauseScreen.class)
public class PauseScreenMixin extends Screen {

    protected PauseScreenMixin(Component title) {
        super(title);
    }

    @Unique
    private static final Identifier FIGURA_ICON = FiguraIdentifier.of("textures/gui/icon.png");

    @Unique
    private LayoutElement lanButton;

    @Inject(method = "createPauseMenu",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/Minecraft;isLocalServer()Z"),
            slice = @Slice(
                    from = @At(value = "INVOKE", target = "Lnet/minecraft/client/Minecraft;hasSingleplayerServer()Z"),
                    to = @At(value = "INVOKE", target = "Lnet/minecraft/client/Minecraft;isLocalServer()Z")
            ),
            locals = LocalCapture.CAPTURE_FAILSOFT
    )
    private void saveLanButton(CallbackInfo ci, GridLayout gridLayout, GridLayout.RowHelper rowHelper) {
        gridLayout.visitChildren(element -> lanButton = element);
    }

    @Inject(method = "createPauseMenu", at = @At("RETURN"))
    private void createPauseMenuButton(CallbackInfo ci) {
        int x = 0, y = 0;

        int config = Configs.BUTTON_LOCATION.value;

        if (config <= 0) return;

        switch (config) {
            case 1 -> { // top left
                x = 4;
                y = 4;
            }
            case 2 -> {// top right
                x = this.width - 68;
                y = 4;
            }
            case 3 -> { // bottom left
                x = 4;
                y = this.height - 24;
            }
            case 4 -> { // bottom right
                x = this.width - 68;
                y = this.height - 24;
            }
        }

        addRenderableWidget(new Button(x, y, 64, 20, FiguraText.of(), null, btn -> this.minecraft.gui.setScreen(new WardrobeScreen(this))) {
            @Override
            public void extractContents(GuiGraphicsExtractor gui, int mouseX, int mouseY, float delta) {
                ChatFormatting color;
                if (this.isHoveredOrFocused()) {
                    color = ChatFormatting.AQUA;
                } else if (AvatarManager.panic) {
                    color = ChatFormatting.GRAY;
                } else {
                    color = ChatFormatting.WHITE;
                }
                setMessage(getMessage().copy().withStyle(color));

                renderVanillaBackground(gui, mouseX, mouseY, delta);
                super.extractContents(gui, mouseX, mouseY, delta);
            }

            @Override
            protected void renderDefaultTexture(GuiGraphicsExtractor gui, float delta) {}
        });
    }

    @Inject(
        method = "createPauseMenu",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/client/gui/layouts/GridLayout$RowHelper;addChild(Lnet/minecraft/client/gui/layouts/LayoutElement;)Lnet/minecraft/client/gui/layouts/LayoutElement;",
            ordinal = 3,
            shift = At.Shift.BEFORE
        )
    )  // icon
    private void createPauseMenuButton(CallbackInfo ci, @Local LinearLayout iconButtonRow) {
        int config = Configs.BUTTON_LOCATION.value;

        if (config >= 1 && config <= 4) return;

        iconButtonRow.addChild(
                new Button(0, 0, 20, 20, 0, 0, 20, FiguraIdentifier.of("textures/gui/icon.png"), 60, 20, null, btn -> this.minecraft.gui.setScreen(new WardrobeScreen(this))) {
                    @Override
                    public void extractContents(GuiGraphicsExtractor gui, int mouseX, int mouseY, float delta) {
                        renderVanillaBackground(gui, mouseX, mouseY, delta);
                        super.extractContents(gui, mouseX, mouseY, delta);
                    }

                    @Override
                    protected int getU() {
                        int u = super.getU();

                        if (u == 1 && AvatarManager.panic)
                            return 0;

                        return u;
                    }
                });
    }
}
