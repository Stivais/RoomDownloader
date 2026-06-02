package com.github.stivais.mixin;

import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import static com.github.stivais.roomdownloader.editor.RoomEditor.openRoomSelector;
import static net.minecraft.network.chat.Component.literal;

@Mixin(TitleScreen.class)
public class TitleScreenMixin extends Screen {

    protected TitleScreenMixin(Component title) {
        super(title);
    }

    @Inject(method = "init", at = @At("TAIL"))
    private void add(CallbackInfo ci) {
        int xPos = this.width / 2 - 100;
        int yPos = this.height / 4 + 156;

        Button button = Button.builder(literal("Open Room Editor"), b -> openRoomSelector())
                .bounds(xPos, yPos, 200, 20)
                .build();

        this.addRenderableWidget(button);
    }
}
