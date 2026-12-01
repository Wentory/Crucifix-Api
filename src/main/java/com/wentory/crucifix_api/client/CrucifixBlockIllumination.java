package com.wentory.crucifix_api.client;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/** Additive blue tint on real block-model faces; no light disk or replacement blocks. */
final class CrucifixBlockIllumination {
    private static final int RADIUS = 8;
    private static final int REFRESH_TICKS = 10;
    private final List<Surface> surfaces = new ArrayList<>();
    private final RandomSource random = RandomSource.create(0);
    private long refreshed = Long.MIN_VALUE;

    void render(Vec3 anchor, float intensity, float retreat, int color, PoseStack pose,
                MultiBufferSource.BufferSource buffers, Vec3 camera) {
        var minecraft = Minecraft.getInstance();
        long tick = minecraft.level.getGameTime();
        if (refreshed == Long.MIN_VALUE || tick - refreshed >= REFRESH_TICKS) {
            rebuild(minecraft, anchor);
            refreshed = tick;
        }
        var type = CrucifixRenderTypes.BLOCK_GLOW;
        var consumer = buffers.getBuffer(type);
        float currentRadius = RADIUS * Mth.clamp(intensity * 2, 0, 1) * retreat;
        pose.pushPose();
        try {
            pose.translate(-camera.x, -camera.y, -camera.z);
            for (Surface surface : surfaces) {
                if (surface.distance >= currentRadius) continue;
                float radial = 1 - surface.distance / currentRadius;
                int alpha = Math.round(255 * Math.min(1, intensity * 1.2F) * retreat * radial * radial * surface.weight);
                if (alpha == 0) continue;
                int[] data = surface.quad.getVertices();
                int stride = data.length / 4;
                for (int vertex = 0; vertex < 4; vertex++) {
                    int offset = vertex * stride;
                    consumer.addVertex(pose.last().pose(),
                                    surface.pos.getX() + Float.intBitsToFloat(data[offset]),
                                    surface.pos.getY() + Float.intBitsToFloat(data[offset + 1]),
                                    surface.pos.getZ() + Float.intBitsToFloat(data[offset + 2]))
                            .setUv(Float.intBitsToFloat(data[offset + 4]), Float.intBitsToFloat(data[offset + 5]))
                            .setColor(color >> 16 & 255, color >> 8 & 255, color & 255, alpha);
                }
            }
            buffers.endBatch(type);
        } finally {
            pose.popPose();
        }
    }

    private void rebuild(Minecraft minecraft, Vec3 anchor) {
        surfaces.clear();
        BlockPos center = BlockPos.containing(anchor);
        Vec3 source = anchor.add(0, 0.35, 0);
        int radius = RADIUS;
        for (BlockPos pos : BlockPos.betweenClosed(center.offset(-radius, -radius, -radius),
                center.offset(radius, radius, radius))) {
            if (!minecraft.level.hasChunkAt(pos)) continue;
            double distance = Vec3.atCenterOf(pos).distanceTo(source);
            if (distance >= radius) continue;
            var state = minecraft.level.getBlockState(pos);
            if (state.getRenderShape() != RenderShape.MODEL) continue;
            var model = minecraft.getBlockRenderer().getBlockModel(state);
            var modelData = minecraft.level.getModelDataManager().getAt(pos);
            if (modelData == null) modelData = net.neoforged.neoforge.client.model.data.ModelData.EMPTY;
            for (var layer : model.getRenderTypes(state, random, modelData)) {
                for (Direction direction : Direction.values()) {
                    if (!Block.shouldRenderFace(state, minecraft.level, pos, direction, pos.relative(direction))) continue;
                    random.setSeed(state.getSeed(pos));
                    add(minecraft, pos, model.getQuads(state, direction, random, modelData, layer), source, (float) distance);
                }
                random.setSeed(state.getSeed(pos));
                add(minecraft, pos, model.getQuads(state, null, random, modelData, layer), source, (float) distance);
            }
        }
    }

    private void add(Minecraft minecraft, BlockPos pos, List<BakedQuad> quads, Vec3 source, float distance) {
        for (BakedQuad quad : quads) {
            int[] vertices = quad.getVertices();
            int stride = vertices.length / 4;
            double x = 0, y = 0, z = 0;
            for (int i = 0; i < 4; i++) {
                x += Float.intBitsToFloat(vertices[i * stride]);
                y += Float.intBitsToFloat(vertices[i * stride + 1]);
                z += Float.intBitsToFloat(vertices[i * stride + 2]);
            }
            Vec3 faceCenter = new Vec3(pos.getX() + x / 4, pos.getY() + y / 4, pos.getZ() + z / 4);
            Vec3 towardSource = source.subtract(faceCenter).normalize();
            // End just outside this face: its own block must not count as an obstruction.
            Vec3 endpoint = faceCenter.add(towardSource.scale(0.02));
            var hit = minecraft.level.clip(new ClipContext(source, endpoint, ClipContext.Block.COLLIDER,
                    ClipContext.Fluid.NONE, minecraft.player) {
                @Override
                public VoxelShape getBlockShape(BlockState state, BlockGetter level, BlockPos checkedPos) {
                    // Only a full opaque block blocks the ritual light. Glass and partial
                    // shapes (fences, slabs, stairs, etc.) let it reach surfaces behind them.
                    if (!state.isSolidRender(level, checkedPos)) return Shapes.empty();
                    return super.getBlockShape(state, level, checkedPos);
                }
            });
            if (hit.getType() != HitResult.Type.MISS) continue;
            surfaces.add(new Surface(pos.immutable(), quad, 1, distance));
        }
    }

    private record Surface(BlockPos pos, BakedQuad quad, float weight, float distance) {}

}
