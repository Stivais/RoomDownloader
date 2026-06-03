package com.github.stivais.mixin;

import com.github.stivais.roomdownloader.editor.RoomEditor;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import org.lwjgl.glfw.GLFW;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(KeyMapping.class)
public class KeyMappingMixin {
    @Inject(method = "click", at = @At("HEAD"), cancellable = true)
    private static void onKeyPressed(InputConstants.Key key, CallbackInfo ci) {
        if (key.getValue() == GLFW.GLFW_MOUSE_BUTTON_RIGHT) {
            if (RoomEditor.onRightClick()) {
                ci.cancel();
            }
        }
    }
}