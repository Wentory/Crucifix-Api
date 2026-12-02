package com.wentory.crucifix_api.client;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.model.geometry.BakedQuad;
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
    private static final int RADIUS = 20;
    private static final int REFRESH_TICKS = 10;
    private final List<Surface> surfaces = new ArrayList<>();
    private final RandomSource random = RandomSource.create(0);
    private long refreshed = Long.MIN_VALUE;

    void render(Vec3 anchor, float strength, float retreat, int color, PoseStack pose,
                DeferredBuffers buffers, Vec3 camera) {
        float intensity = strength * retreat;
        var minecraft = Minecraft.getInstance();
        long tick = minecraft.level.getGameTime();
        if (refreshed == Long.MIN_VALUE || tick - refreshed >= REFRESH_TICKS) {
            rebuild(minecraft, anchor);
            refreshed = tick;
        }
        var type = CrucifixPipelines.blockLight();
        var consumer = buffers.getBuffer(type);
        float currentRadius = RADIUS * retreat;
        pose.pushPose();
        try {
            pose.translate(-camera.x, -camera.y, -camera.z);
            for (Surface surface : surfaces) {
                if (surface.distance >= currentRadius) continue;
                float radial = 1 - surface.distance / currentRadius;
                int alpha = Math.round(255 * Math.min(1, intensity * 1.2F) * radial * radial * surface.weight);
                if (alpha == 0) continue;
                for(int vertex=0;vertex<4;vertex++) {
                    var point=surface.quad.position(vertex);
                    consumer.addVertex(pose.last().pose(),surface.pos.getX()+point.x(),surface.pos.getY()+point.y(),surface.pos.getZ()+point.z())
                            .setUv(net.minecraft.client.model.geom.builders.UVPair.unpackU(surface.quad.packedUV(vertex)),
                                    net.minecraft.client.model.geom.builders.UVPair.unpackV(surface.quad.packedUV(vertex)))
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
            double distance = new Vec3(pos.getX()+.5,pos.getY()+.5,pos.getZ()+.5).distanceTo(source);
            if (distance >= radius) continue;
            var state = minecraft.level.getBlockState(pos);
            if (state.getRenderShape() != RenderShape.MODEL) continue;
            var model = minecraft.getModelManager().getBlockStateModelSet().get(state);
            var parts=new java.util.ArrayList<net.minecraft.client.renderer.block.dispatch.BlockStateModelPart>();
            random.setSeed(state.getSeed(pos));
            CrucifixModelParts.collect(model,minecraft.level,pos,state,random,parts);
            for(var part:parts){
                for(Direction direction:Direction.values()) {
                    if(!Block.shouldRenderFace(state,minecraft.level.getBlockState(pos.relative(direction)),direction))continue;
                    add(minecraft,pos,part.getQuads(direction),source,(float)distance);
                }
                add(minecraft,pos,part.getQuads(null),source,(float)distance);
            }
        }
    }

    private void add(Minecraft minecraft, BlockPos pos, List<BakedQuad> quads, Vec3 source, float distance) {
        for (BakedQuad quad : quads) {
            double x=0,y=0,z=0;
            for(int i=0;i<4;i++){var point=quad.position(i);x+=point.x();y+=point.y();z+=point.z();}
            Vec3 faceCenter = new Vec3(pos.getX() + x / 4, pos.getY() + y / 4, pos.getZ() + z / 4);
            Vec3 towardSource = source.subtract(faceCenter).normalize();
            // End just outside this face: its own block must not count as an obstruction.
            Vec3 endpoint = faceCenter.add(towardSource.scale(0.02));
            var hit = minecraft.level.clip(new ClipContext(source, endpoint, ClipContext.Block.COLLIDER,
                    ClipContext.Fluid.NONE, minecraft.player) {
                @Override
                public VoxelShape getBlockShape(BlockState state, BlockGetter level, BlockPos checkedPos) {
                    return super.getBlockShape(state, level, checkedPos);
                }
            });
            if (hit.getType() != HitResult.Type.MISS) continue;
            surfaces.add(new Surface(pos.immutable(), quad, 1, distance));
        }
    }

    private record Surface(BlockPos pos, BakedQuad quad, float weight, float distance) {}

}
