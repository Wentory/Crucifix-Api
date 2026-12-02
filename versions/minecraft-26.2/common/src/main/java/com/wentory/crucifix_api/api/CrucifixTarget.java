package com.wentory.crucifix_api.api;

import java.util.Objects;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.BlockHitResult;

/** Targets are inspected by integrations; no target type has built-in banishment behavior. */
public sealed interface CrucifixTarget {
    record EntityTarget(Entity entity) implements CrucifixTarget {
        public EntityTarget { Objects.requireNonNull(entity); }
    }
    record BlockTarget(BlockPos pos, BlockHitResult hit) implements CrucifixTarget {
        public BlockTarget { pos = Objects.requireNonNull(pos).immutable(); Objects.requireNonNull(hit); }
    }
    record Air() implements CrucifixTarget {}
}
