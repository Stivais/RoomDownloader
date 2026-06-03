package com.github.stivais.roomdownloader.editor.secrets

import com.github.stivais.roomdownloader.RoomDownloader.mc
import com.github.stivais.roomdownloader.utilities.imgui.slider
import com.github.stivais.roomdownloader.utilities.imgui.spacedSeparator
import com.google.common.collect.ImmutableMultimap
import com.mojang.authlib.GameProfile
import com.mojang.authlib.properties.Property
import com.mojang.authlib.properties.PropertyMap
import kotlinx.serialization.Contextual
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext
import net.minecraft.client.renderer.blockentity.state.SkullBlockRenderState
import net.minecraft.core.BlockPos
import net.minecraft.core.component.DataComponentMap
import net.minecraft.core.component.DataComponentPatch
import net.minecraft.core.component.DataComponents
import net.minecraft.world.item.component.ResolvableProfile
import net.minecraft.world.level.block.Blocks
import net.minecraft.world.level.block.entity.BlockEntityType
import net.minecraft.world.level.block.entity.SkullBlockEntity
import net.minecraft.world.level.block.state.properties.RotationSegment
import java.util.*

@Serializable
@SerialName("essence")
class Essence(var rotation: Int, @Contextual override var position: BlockPos) : Secret() {

    override fun renderSettings() {
        spacedSeparator()
        rotation = slider("Rotation", rotation)
    }

    override fun render(context: WorldRenderContext) {
        // maybe simpler way
        val renderer = mc.blockEntityRenderDispatcher.getRenderer<SkullBlockEntity, SkullBlockRenderState>(blockEntity) ?: return
        val renderState = renderer.createRenderState()
        renderer.extractRenderState(blockEntity, renderState, context.gameRenderer().mainCamera.partialTickTime, context.gameRenderer().mainCamera.position(), null)

        renderState.rotationDegrees = RotationSegment.convertToDegrees(rotation)

        mc.blockEntityRenderDispatcher.submit(
            renderState,
            context.matrices(),
            context.commandQueue(),
            context.worldState().cameraRenderState
        )
    }

    companion object {
        private val blockEntity = kotlin.run {
            val it = BlockEntityType.SKULL.create(BlockPos.ZERO, Blocks.PLAYER_HEAD.defaultBlockState())
            val properties = ImmutableMultimap.of(
                "textures",
                Property(
                    "textures",
                    "ewogICJ0aW1lc3RhbXAiIDogMTYwMzYxMDQ0MzU4MywKICAicHJvZmlsZUlkIiA6ICIzM2ViZDMyYmIzMzk0YWQ5YWM2NzBjOTZjNTQ5YmE3ZSIsCiAgInByb2ZpbGVOYW1lIiA6ICJEYW5ub0JhbmFubm9YRCIsCiAgInNpZ25hdHVyZVJlcXVpcmVkIiA6IHRydWUsCiAgInRleHR1cmVzIiA6IHsKICAgICJTS0lOIiA6IHsKICAgICAgInVybCIgOiAiaHR0cDovL3RleHR1cmVzLm1pbmVjcmFmdC5uZXQvdGV4dHVyZS9lNDllYzdkODJiMTQxNWFjYWUyMDU5Zjc4Y2QxZDE3NTRiOWRlOWIxOGNhNTlmNjA5MDI0YzRhZjg0M2Q0ZDI0IgogICAgfQogIH0KfQ==",
                    null
                )
            )
            val gameProfile = GameProfile(UUID.randomUUID(), "", PropertyMap(properties))
            val profile = ResolvableProfile.createResolved(gameProfile)

            val map = DataComponentMap.builder()
                .set(DataComponents.PROFILE, profile)
                .build()

            val patch = DataComponentPatch.builder()
                .set(DataComponents.PROFILE, profile)
                .build()

            it.applyComponents(map, patch)
            it
        }
    }
}