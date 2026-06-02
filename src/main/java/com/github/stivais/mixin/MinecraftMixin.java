package com.github.stivais.mixin;

import com.github.stivais.MinecraftExtension;
import com.github.stivais.roomdownloader.editor.RoomServer;
import com.github.stivais.roomdownloader.utilities.imgui.ImGuiImplementation;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.platform.Window;
import net.minecraft.client.Minecraft;
import net.minecraft.client.main.GameConfig;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.Services;
import net.minecraft.server.WorldStem;
import net.minecraft.server.level.progress.LevelLoadListener;
import net.minecraft.server.packs.repository.PackRepository;
import net.minecraft.world.level.storage.LevelStorageSource;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.nio.file.Path;
import java.util.function.Function;

@Mixin(Minecraft.class)
public abstract class MinecraftMixin implements MinecraftExtension {
    @Shadow
    @Final
    private Window window;

    @Shadow
    @Final
    private Services services;

    @Shadow
    public abstract void doWorldLoad(LevelStorageSource.LevelStorageAccess levelStorageAccess, PackRepository packRepository, WorldStem worldStem, boolean bl);

    @Inject(method = "<init>", at = @At("RETURN"))
    public void initImGui(GameConfig args, CallbackInfo ci) {
        ImGuiImplementation.create(window.handle());
    }

    @Inject(method = "close", at = @At("HEAD"))
    public void closeImGui(CallbackInfo ci) {
        ImGuiImplementation.dispose();
    }

    @Unique
    private final ThreadLocal<Path> path = new ThreadLocal<>();

    @WrapOperation(method = "doWorldLoad", at = @At(value = "INVOKE", target = "Lnet/minecraft/server/MinecraftServer;spin(Ljava/util/function/Function;)Lnet/minecraft/server/MinecraftServer;"))
    public MinecraftServer doWorldLoad_spin(
            Function<Thread, MinecraftServer> function,
            Operation<MinecraftServer> original,
            @Local(argsOnly = true) LevelStorageSource.LevelStorageAccess levelStorageAccess,
            @Local(argsOnly = true) PackRepository packRepository,
            @Local(argsOnly = true) WorldStem stem,
            @Local LevelLoadListener levelLoadListener
    ) {
        Path path1 = this.path.get();
        if (path1 != null) {
            function = thread -> new RoomServer(path1, thread, (Minecraft) (Object) this, levelStorageAccess, packRepository, stem, this.services, levelLoadListener);
        }
        return original.call(function);
    }

    @Unique
    public void room_downloader$startRoomServer(
            LevelStorageSource.LevelStorageAccess levelStorageAccess,
            PackRepository packRepository,
            WorldStem worldStem,
            Path roomPath
    ) {
        this.path.set(roomPath);
        try {
            this.doWorldLoad(levelStorageAccess, packRepository, worldStem, true);
        } finally {
            this.path.remove();
        }
    }
}