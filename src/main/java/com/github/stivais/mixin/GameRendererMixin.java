package com.github.stivais.mixin;

import com.github.stivais.roomdownloader.utilities.imgui.ImGuiImplementation;
import com.github.stivais.roomdownloader.utilities.imgui.ImGuiScreen;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GameRenderer.class)
public class GameRendererMixin {

    @Shadow
    @Final
    private Minecraft minecraft;

    @Inject(method = "render", at = @At("RETURN"))
    private void render(DeltaTracker tickCounter, boolean tick, CallbackInfo ci) {
        if (minecraft.screen instanceof final ImGuiScreen renderInterface) {
            ImGuiImplementation.beginImGuiRendering();
            renderInterface.render();
            ImGuiImplementation.endImGuiRendering();
        } else {
            // prevent inputs from stacking up
            ImGuiImplementation.clearInputs();
        }
    }

}