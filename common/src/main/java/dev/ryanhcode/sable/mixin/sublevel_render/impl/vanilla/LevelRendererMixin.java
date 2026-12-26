package dev.ryanhcode.sable.mixin.sublevel_render.impl.vanilla;

import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.renderpearl.api.commands.RenderPass;
import com.mojang.renderpearl.api.textures.GpuSampler;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.api.sublevel.ClientSubLevelContainer;
import dev.ryanhcode.sable.api.sublevel.SubLevelContainer;
import dev.ryanhcode.sable.mixinterface.plot.SubLevelContainerHolder;
import dev.ryanhcode.sable.sublevel.ClientSubLevel;
import dev.ryanhcode.sable.sublevel.render.SubLevelRenderData;
import dev.ryanhcode.sable.sublevel.render.dispatcher.SubLevelRenderDispatcher;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.PrioritizeChunkUpdates;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.chunk.ChunkSectionLayerGroup;
import net.minecraft.client.renderer.chunk.ChunkSectionsToRender;
import net.minecraft.client.renderer.chunk.RenderRegionCache;
import net.minecraft.client.renderer.feature.FeatureRenderDispatcher;
import net.minecraft.client.renderer.oit.OitStage;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.state.level.LevelRenderState;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4fc;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = LevelRenderer.class, priority = 1002) // Higher priority to go after Flywheel
public abstract class LevelRendererMixin {

    @Shadow
    @Final
    private TextureManager textureManager;

    @Shadow
    private @Nullable GpuSampler chunkLayerSampler;

    @Shadow
    @Final
    private LevelRenderState levelRenderState;

    @Shadow
    @Final
    private GameRenderer gameRenderer;

    @Inject(method = "compileSections", at = @At("TAIL"))
    private void sable$compileSections(final CameraRenderState cameraState, final CallbackInfo ci) {
        final Minecraft minecraft = Minecraft.getInstance();
        final ClientLevel level = minecraft.level;
        if (level == null) {
            return;
        }

        final Camera camera = minecraft.gameRenderer.mainCamera();
        final Iterable<ClientSubLevel> sublevels = ((ClientSubLevelContainer) ((SubLevelContainerHolder) level).sable$getPlotContainer()).getAllSubLevels();
        final RenderRegionCache renderRegionCache = new RenderRegionCache();
        final PrioritizeChunkUpdates chunkUpdates = minecraft.options.prioritizeChunkUpdates().get();

        for (final ClientSubLevel sublevel : sublevels) {
            sublevel.getRenderData().compileSections(chunkUpdates, renderRegionCache, camera);
        }

        SubLevelRenderDispatcher.get().preRenderChunks(camera);
    }

    @Inject(method = "isSectionCompiledAndVisible", at = @At("HEAD"), cancellable = true)
    private void sable$isSectionCompiled(final BlockPos blockPos, final long chunkFadeDuration, final CallbackInfoReturnable<Boolean> cir) {
        final ClientLevel level = Minecraft.getInstance().level;
        if (level == null) {
            return;
        }

        final ClientSubLevelContainer container = SubLevelContainer.getContainer(level);
        if (container == null) {
            return;
        }

        if (container.inBounds(blockPos)) {
            final ClientSubLevel subLevel = (ClientSubLevel) Sable.HELPER.getContaining(level, blockPos);
            if (subLevel == null) {
                cir.setReturnValue(false);
            } else {
                final SubLevelRenderData renderData = subLevel.getRenderData();
                final SectionPos sectionPos = SectionPos.of(blockPos);
                cir.setReturnValue(renderData.isSectionCompiled(sectionPos.x(), sectionPos.y(), sectionPos.z()));
            }
        }
    }

    @Inject(method = "prepareChunkRenders", at = @At("RETURN"))
    private void sable$prepareChunkRenders(final Matrix4fc modelViewMatrix, final boolean respectTranslucentOrder, final CallbackInfoReturnable<ChunkSectionsToRender> cir) {
        this.sable$prepareSubLevelChunks(modelViewMatrix, respectTranslucentOrder);
    }

    @Inject(method = "prepareChunkRendersIndirect", at = @At("RETURN"))
    private void sable$prepareChunkRendersIndirect(final Matrix4fc modelViewMatrix, final boolean respectTranslucentOrder, final CallbackInfoReturnable<ChunkSectionsToRender> cir) {
        this.sable$prepareSubLevelChunks(modelViewMatrix, respectTranslucentOrder);
    }

    @Unique
    private void sable$prepareSubLevelChunks(final Matrix4fc modelViewMatrix, final boolean respectTranslucentOrder) {
        final ClientLevel level = Minecraft.getInstance().level;
        if (level == null) {
            return;
        }

        final Iterable<ClientSubLevel> sublevels = ((ClientSubLevelContainer) ((SubLevelContainerHolder) level).sable$getPlotContainer()).getAllSubLevels();
        final Vec3 camPos = this.levelRenderState.cameraRenderState.pos;
        final GpuTextureView blockAtlas = this.textureManager.getTexture(TextureAtlas.LOCATION_BLOCKS).textureView();
        SubLevelRenderDispatcher.get().prepareChunkRenders(
                sublevels,
                modelViewMatrix,
                camPos.x,
                camPos.y,
                camPos.z,
                respectTranslucentOrder,
                blockAtlas.getWidth(0),
                blockAtlas.getHeight(0)
        );
    }

    @Inject(
            method = "executeSolid",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/renderer/chunk/ChunkSectionsToRender;renderGroup(Lnet/minecraft/client/renderer/chunk/ChunkSectionLayerGroup;Lcom/mojang/renderpearl/api/commands/RenderPass;Lcom/mojang/renderpearl/api/textures/GpuSampler;Lcom/mojang/renderpearl/api/textures/GpuTextureView;Lnet/minecraft/client/renderer/chunk/ChunkSectionsToRender$ImprovedFogTextures;ZZ)V",
                    shift = At.Shift.AFTER
            )
    )
    private void sable$renderSolidSubLevels(
            final ChunkSectionsToRender chunkSectionsToRender,
            final ChunkSectionsToRender.@Nullable ImprovedFogTextures improvedFogTextures,
            final FeatureRenderDispatcher.PreparedFrame featureFrame,
            final RenderPass renderPass,
            final boolean hasWaterMask,
            final CallbackInfo ci,
            @Local final GpuTextureView blockAtlas) {
        if (this.chunkLayerSampler != null) {
            SubLevelRenderDispatcher.get().renderLayerGroup(
                    ChunkSectionLayerGroup.OPAQUE,
                    renderPass,
                    this.chunkLayerSampler,
                    blockAtlas,
                    improvedFogTextures,
                    this.levelRenderState.renderWireframeTerrain,
                    hasWaterMask
            );
        }
    }

    @Inject(
            method = "executeClassicTransparency",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/renderer/chunk/ChunkSectionsToRender;renderGroup(Lnet/minecraft/client/renderer/chunk/ChunkSectionLayerGroup;Lcom/mojang/renderpearl/api/commands/RenderPass;Lcom/mojang/renderpearl/api/textures/GpuSampler;Lcom/mojang/renderpearl/api/textures/GpuTextureView;Lnet/minecraft/client/renderer/chunk/ChunkSectionsToRender$ImprovedFogTextures;ZZ)V",
                    shift = At.Shift.AFTER
            )
    )
    private void sable$renderTranslucentSubLevels(
            final ChunkSectionsToRender chunkSectionsToRender,
            final ChunkSectionsToRender.@Nullable ImprovedFogTextures improvedFogTextures,
            final FeatureRenderDispatcher.PreparedFrame featureFrame,
            final RenderPass renderPass,
            final boolean hasWaterMask,
            final CallbackInfo ci,
            @Local final GpuTextureView blockAtlas) {
        if (this.chunkLayerSampler != null) {
            SubLevelRenderDispatcher.get().renderLayerGroup(
                    ChunkSectionLayerGroup.TRANSLUCENT,
                    renderPass,
                    this.chunkLayerSampler,
                    blockAtlas,
                    improvedFogTextures,
                    this.levelRenderState.renderWireframeTerrain,
                    hasWaterMask
            );
        }
    }

    @Inject(
            method = "executeOit",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/renderer/chunk/ChunkSectionsToRender;renderLayers([Lnet/minecraft/client/renderer/chunk/ChunkSectionLayer;Lcom/mojang/renderpearl/api/textures/GpuSampler;Lcom/mojang/renderpearl/api/commands/RenderPass;Lcom/mojang/renderpearl/api/textures/GpuTextureView;Lcom/mojang/renderpearl/api/textures/GpuTextureView;Lnet/minecraft/client/renderer/chunk/ChunkSectionsToRender$ImprovedFogTextures;ZLnet/minecraft/client/renderer/oit/OitStage;Z)V",
                    shift = At.Shift.AFTER
            )
    )
    private void sable$renderOitSubLevels(
            final ChunkSectionsToRender chunkSectionsToRender,
            final FeatureRenderDispatcher.PreparedFrame featureFrame,
            final boolean hasWaterMask,
            final CallbackInfo ci,
            @Local final RenderPass renderPass,
            @Local final OitStage stage,
            @Local final ChunkSectionsToRender.@Nullable ImprovedFogTextures improvedFogTextures) {
        if (this.chunkLayerSampler != null) {
            final GpuTextureView blockAtlas = this.textureManager.getTexture(TextureAtlas.LOCATION_BLOCKS).textureView();
            final GpuTextureView lightmap = this.gameRenderer.lightmap();
            SubLevelRenderDispatcher.get().renderLayers(
                    ChunkSectionLayerGroup.TRANSLUCENT.layers(),
                    this.chunkLayerSampler,
                    renderPass,
                    blockAtlas,
                    lightmap,
                    improvedFogTextures,
                    this.levelRenderState.renderWireframeTerrain,
                    stage,
                    hasWaterMask
            );
        }
    }
}
