package net.walksanator.hexdim.client;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.renderpearl.api.pipeline.ColorTargetState;
import com.mojang.renderpearl.api.pipeline.DepthStencilState;
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.FaceInfo;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.renderer.chunk.RenderSectionRegion;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.SectionPos;
import net.minecraft.resources.Identifier;
import net.minecraft.util.RandomSource;
import net.minecraft.util.context.ContextKey;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.AddSectionGeometryEvent;
import net.neoforged.neoforge.client.event.ExtractLevelRenderStateEvent;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.neoforge.client.event.RegisterRenderPipelinesEvent;
import net.neoforged.neoforge.client.event.SubmitCustomGeometryEvent;
import net.neoforged.neoforge.event.level.ChunkEvent;
import net.neoforged.neoforge.event.level.LevelEvent;
import net.walksanator.hexdim.blocks.SkyboxBlock;
import org.joml.Vector3f;
import org.joml.Vector3fc;

@EventBusSubscriber(modid = "hexdim", value = Dist.CLIENT)
public final class SkyboxRenderer {
    private static final Identifier SHADER = Identifier.fromNamespaceAndPath("hexdim", "core/rendertype_hexdim_skybox");
    private static final RenderPipeline PIPELINE = RenderPipeline.builder(RenderPipelines.MATRICES_FOG_SNIPPET)
        .withLocation(Identifier.fromNamespaceAndPath("hexdim", "pipeline/skybox"))
        .withVertexShader(SHADER)
        .withFragmentShader(SHADER)
        .withVertexBinding(0, DefaultVertexFormat.POSITION)
        .withPrimitiveTopology(PrimitiveTopology.QUADS)
        .withColorTargetState(ColorTargetState.DEFAULT)
        .withDepthStencilState(DepthStencilState.DEFAULT)
        .build();
    private static final RenderType RENDER_TYPE = RenderType.create("hexdim_skybox", RenderSetup.builder(PIPELINE).createRenderSetup());
    private static final ContextKey<Map<Long, List<Face>>> SKYBOX_FACES =
        new ContextKey<>(Identifier.fromNamespaceAndPath("hexdim", "skybox_faces"));
    private static final Direction[] DIRECTIONS = Direction.values();
    private static final Map<Direction, List<Vector3fc>> QUADS = makeQuads();
    private static final Map<Long, List<Face>> sections = new HashMap<>();
    private static Map<Long, List<Face>> snapshot = Map.of();
    private static Level cachedLevel;
    private static boolean dirty;

    private static boolean enabled() {
        return System.getProperty("hexdim.disableShader") == null
            && !ModList.get().isLoaded("sodium")
            && !ModList.get().isLoaded("iris");
    }

    @SubscribeEvent
    public static void registerPipeline(RegisterRenderPipelinesEvent event) {
        if (enabled()) {
            event.registerPipeline(PIPELINE);
        }
    }

    @SubscribeEvent
    public static void replaceTerrainModel(ModelEvent.ModifyBakingResult event) {
        if (enabled()) {
            event.getBakingResult().blockStateModels().replaceAll((state, model) ->
                state.getBlock() instanceof SkyboxBlock ? new SkyboxModel(model) : model);
        }
    }

    @SubscribeEvent
    public static void rebuildSection(AddSectionGeometryEvent event) {
        Level level = event.getLevel();
        if (!enabled() || !level.isClientSide() || level != Minecraft.getInstance().level) {
            return;
        }

        useLevel(level);
        BlockPos origin = event.getSectionOrigin();
        SectionPos sectionPos = SectionPos.of(origin);
        LevelChunkSection section = findSection(level, sectionPos);
        if (section == null || !section.maybeHas(SkyboxRenderer::isSkybox)) {
            dirty |= sections.remove(sectionPos.asLong()) != null;
            return;
        }

        List<Face> faces = new ArrayList<>();
        if (section.maybeHas(state -> !isSkybox(state))) {
            for (BlockPos pos : BlockPos.betweenClosed(origin, origin.offset(15, 15, 15))) {
                BlockState state = level.getBlockState(pos);
                if (isSkybox(state)) {
                    for (Direction direction : DIRECTIONS) {
                        addExposedFace(level, pos, state, direction, faces);
                    }
                }
            }
        } else {
            // The dimension is filled with Skybox. Only the seams of a solid section can face a room.
            for (Direction direction : DIRECTIONS) {
                var adjacent = sectionPos.offset(direction.getStepX(), direction.getStepY(), direction.getStepZ());
                var neighbor = findSection(level, adjacent);
                if (neighbor == null && adjacent.y() >= level.getMinSectionY() && adjacent.y() <= level.getMaxSectionY()) continue;
                if (neighbor != null && !neighbor.maybeHas(state -> !isSkybox(state))) continue;
                var min = origin.offset(Math.max(0, direction.getStepX()) * 15,
                    Math.max(0, direction.getStepY()) * 15, Math.max(0, direction.getStepZ()) * 15);
                var max = origin.offset((1 + Math.min(0, direction.getStepX())) * 15,
                    (1 + Math.min(0, direction.getStepY())) * 15, (1 + Math.min(0, direction.getStepZ())) * 15);
                for (BlockPos pos : BlockPos.betweenClosed(min, max)) {
                    addExposedFace(level, pos, level.getBlockState(pos), direction, faces);
                }
            }
        }
        if (faces.isEmpty()) {
            dirty |= sections.remove(sectionPos.asLong()) != null;
        } else {
            sections.put(sectionPos.asLong(), List.copyOf(faces));
            dirty = true;
        }
    }

    @SubscribeEvent
    public static void unloadChunk(ChunkEvent.Unload event) {
        if (event.getLevel() == cachedLevel) {
            var pos = event.getChunk().getPos();
            for (int y = cachedLevel.getMinSectionY(); y <= cachedLevel.getMaxSectionY(); y++) {
                dirty |= sections.remove(SectionPos.asLong(pos.x(), y, pos.z())) != null;
            }
        }
    }

    @SubscribeEvent
    public static void unloadLevel(LevelEvent.Unload event) {
        if (event.getLevel() == cachedLevel) {
            useLevel(null);
        }
    }

    @SubscribeEvent
    public static void extract(ExtractLevelRenderStateEvent event) {
        useLevel(event.getLevel());
        if (dirty) {
            snapshot = Map.copyOf(sections);
            dirty = false;
        }
        if (!snapshot.isEmpty()) {
            event.getRenderState().setRenderData(SKYBOX_FACES, snapshot);
        }
    }

    @SubscribeEvent
    public static void submit(SubmitCustomGeometryEvent event) {
        var state = event.getLevelRenderState();
        var visibleFaces = state.getRenderData(SKYBOX_FACES);
        if (visibleFaces == null) {
            return;
        }

        var camera = state.cameraRenderState.pos;
        var pose = event.getPoseStack();
        event.getRenderableSections().forEach(section -> {
            BlockPos origin = section.getRenderOrigin();
            List<Face> faces = visibleFaces.get(SectionPos.asLong(origin));
            if (faces != null) {
                pose.pushPose();
                pose.translate(origin.getX() - camera.x, origin.getY() - camera.y, origin.getZ() - camera.z);
                event.getSubmitNodeCollector().submitCustomGeometry(pose, RENDER_TYPE, (transform, buffer) -> {
                    for (Face face : faces) {
                        // Keep vertices section-relative so distant rooms retain block precision.
                        var pos = face.pos();
                        for (var vertex : QUADS.get(face.direction())) {
                            buffer.addVertex(transform, (pos.getX() & 15) + vertex.x(),
                                (pos.getY() & 15) + vertex.y(), (pos.getZ() & 15) + vertex.z());
                        }
                    }
                });
                pose.popPose();
            }
        });
    }

    private static LevelChunkSection findSection(Level level, SectionPos position) {
        int index = level.getSectionIndexFromSectionY(position.y());
        if (index < 0 || index >= level.getSectionsCount()) return null;
        var chunk = level.getChunkSource().getChunk(position.x(), position.z(), ChunkStatus.FULL, false);
        return chunk == null ? null : chunk.getSection(index);
    }

    private static void addExposedFace(Level level, BlockPos pos, BlockState state, Direction direction, List<Face> faces) {
        if (Block.shouldRenderFace(level, pos, state, level.getBlockState(pos.relative(direction)), direction)) {
            faces.add(new Face(pos.immutable(), direction));
        }
    }

    private static Map<Direction, List<Vector3fc>> makeQuads() {
        Vector3fc min = new Vector3f();
        Vector3fc max = new Vector3f(1);
        var quads = new EnumMap<Direction, List<Vector3fc>>(Direction.class);
        for (Direction direction : DIRECTIONS) {
            var face = FaceInfo.fromFacing(direction);
            quads.put(direction, List.of(face.getVertexInfo(0).select(min, max),
                face.getVertexInfo(1).select(min, max), face.getVertexInfo(2).select(min, max),
                face.getVertexInfo(3).select(min, max)));
        }
        return quads;
    }

    private static boolean isSkybox(BlockState state) {
        return state.getBlock() instanceof SkyboxBlock;
    }

    private static void useLevel(Level level) {
        if (level != cachedLevel) {
            cachedLevel = level;
            sections.clear();
            snapshot = Map.of();
            dirty = false;
        }
    }

    private record Face(BlockPos pos, Direction direction) {}

    // The baked model still supplies particles, break overlays, and non-world previews.
    private record SkyboxModel(BlockStateModel original) implements BlockStateModel {
        @Override
        public void collectParts(BlockAndTintGetter level, BlockPos pos, BlockState state,
                                 RandomSource random, List<BlockStateModelPart> output) {
            if (!(level instanceof RenderSectionRegion)) {
                original.collectParts(level, pos, state, random, output);
            }
        }

        @Override
        public void collectParts(RandomSource random, List<BlockStateModelPart> output) {
            original.collectParts(random, output);
        }

        @Override
        public Material.Baked particleMaterial() {
            return original.particleMaterial();
        }

        @Override
        public int materialFlags() {
            return original.materialFlags();
        }
    }
}
