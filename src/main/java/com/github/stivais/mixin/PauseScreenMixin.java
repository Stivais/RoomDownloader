package com.github.stivais.mixin;

import com.github.stivais.roomdownloader.editor.RoomEditor;
import com.github.stivais.roomdownloader.editor.RoomServer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import static com.github.stivais.roomdownloader.download.RoomDownload.downloadRoom;
import static com.github.stivais.roomdownloader.editor.RoomEditor.openRoomSelector;
import static net.minecraft.network.chat.Component.literal;

@Mixin(PauseScreen.class)
public class PauseScreenMixin extends Screen {

    protected PauseScreenMixin(Component title) {
        super(title);
    }

    @Inject(method = "init", at = @At("TAIL"))
    private void add(CallbackInfo ci) {
        int xPos = this.width / 2 - 100;
        int yPos = this.height / 4 + 156;

        Button button1;
        Button button2;
        if (Minecraft.getInstance().getSingleplayerServer() instanceof RoomServer) {
            button1 = Button.builder(literal("Change Room"), b -> openRoomSelector())
                    .bounds(xPos, yPos, 200, 20)
                    .build();
            button2 = Button.builder(literal("Save Room Changes"), b -> {
                        minecraft.setScreen(null);
                        var editor = RoomEditor.getInstance();
                        if (editor != null) {
                            editor.save();
                        }
                    })
                    .bounds(xPos, yPos + 24, 200, 20)
                    .build();
        } else {
            button1 = Button.builder(literal("Open Room Editor"), b -> openRoomSelector())
                    .bounds(xPos, yPos, 200, 20)
                    .build();
            button2 = Button.builder(literal("Download Room"), b -> downloadRoom())
                    .bounds(xPos, yPos + 24, 200, 20)
                    .build();
        }


        this.addRenderableWidget(button1);
        this.addRenderableWidget(button2);
    }
}
