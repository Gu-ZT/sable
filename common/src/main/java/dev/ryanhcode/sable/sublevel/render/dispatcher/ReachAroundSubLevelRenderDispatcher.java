package dev.ryanhcode.sable.sublevel.render.dispatcher;

import dev.ryanhcode.sable.sublevel.ClientSubLevel;
import dev.ryanhcode.sable.sublevel.render.SubLevelRenderData;
import dev.ryanhcode.sable.sublevel.render.vanilla.VanillaChunkedSubLevelRenderData;
import dev.ryanhcode.sable.sublevel.render.vanilla.VanillaSingleSubLevelRenderData;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.RenderBuffers;
import net.minecraft.client.renderer.SectionBufferBuilderPool;
import net.minecraft.client.renderer.chunk.SectionCompiler;
import net.minecraft.client.renderer.chunk.SectionRenderDispatcher;
import net.minecraft.util.Util;
import net.minecraft.util.profiling.Profiler;
import net.minecraft.util.profiling.ProfilerFiller;

public class ReachAroundSubLevelRenderDispatcher extends VanillaSubLevelRenderDispatcher {

    private SectionBufferBuilderPool sectionBufferPool;
    private SectionRenderDispatcher sectionRenderDispatcher;

    public ReachAroundSubLevelRenderDispatcher() {
        final int processors = Runtime.getRuntime().availableProcessors();
        final int num = Math.max(1, processors / 4);
        this.sectionBufferPool = SectionBufferBuilderPool.allocate(num);
    }

    private SectionRenderDispatcher getSectionRenderDispatcher(final LevelRenderer levelRenderer, final ClientLevel level) {
        if (this.sectionRenderDispatcher == null) {
            final Minecraft minecraft = Minecraft.getInstance();
            final RenderBuffers renderBuffers = minecraft.gameRenderer.renderBuffers();
            final SectionCompiler sectionCompiler = new SectionCompiler(
                    minecraft.options.ambientOcclusion().get(),
                    minecraft.options.cutoutLeaves().get(),
                    minecraft.getModelManager().getBlockStateModelSet(),
                    minecraft.getModelManager().getFluidStateModelSet(),
                    minecraft.getBlockColors()
            );

            this.sectionRenderDispatcher = new SectionRenderDispatcher(
                    Util.backgroundExecutor(), renderBuffers, sectionCompiler, section -> {}
            );

            this.sectionRenderDispatcher.bufferPool = this.sectionBufferPool;
        }

        return this.sectionRenderDispatcher;
    }

    @Override
    public void rebuild(final Iterable<ClientSubLevel> sublevels) {
        if (this.sectionRenderDispatcher != null) {
            this.sectionRenderDispatcher.clearCompileQueue();
        }

        super.rebuild(sublevels);
    }

    @Override
    public SubLevelRenderData createRenderData(final ClientSubLevel subLevel) {
        if (isSingleBlock(subLevel)) {
            return new VanillaSingleSubLevelRenderData(subLevel);
        }

        final Minecraft minecraft = Minecraft.getInstance();
        final LevelRenderer levelRenderer = minecraft.levelRenderer;
        final SectionRenderDispatcher sectionRenderDispatcher = this.getSectionRenderDispatcher(levelRenderer, subLevel.getLevel());

        return new VanillaChunkedSubLevelRenderData(subLevel, sectionRenderDispatcher);
    }

    @Override
    public void preRenderChunks(final Camera camera) {
        if (this.sectionRenderDispatcher != null) {
            this.sectionRenderDispatcher.setCameraPosition(camera.position());

            final ProfilerFiller profiler = Profiler.get();
            profiler.push("sub_level_upload");
            this.sectionRenderDispatcher.lock();
            try {
                this.sectionRenderDispatcher.uploadTerrainBuffersToGpu();
            } finally {
                this.sectionRenderDispatcher.unlock();
            }
            profiler.pop();
        }
    }

    @Override
    public void free() {
        if (this.sectionRenderDispatcher != null) {
            this.sectionRenderDispatcher.dispose();
            this.sectionRenderDispatcher = null;
            this.sectionBufferPool = null;
        }

        super.free();
    }
}
