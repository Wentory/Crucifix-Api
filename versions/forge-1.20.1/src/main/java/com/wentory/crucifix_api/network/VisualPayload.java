package com.wentory.crucifix_api.network;

import com.wentory.crucifix_api.CrucifixMod;
import java.util.UUID;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;

/** Server-to-client only. The client never chooses a target, cost or banishment outcome. */
public record VisualPayload(UUID id, ResourceLocation dimension, Vec3 anchor, Vec3 projection, UUID target,
                            long startTick, int captureTicks, int visualTicks, float scale, boolean active, boolean fadeTarget, boolean failure)
        {
    public static final UUID NO_ENTITY = new UUID(0, 0);
    public static void encode(VisualPayload value, FriendlyByteBuf buf) {
        buf.writeUUID(value.id); buf.writeResourceLocation(value.dimension);
        writeVector(buf, value.anchor); writeVector(buf, value.projection); buf.writeUUID(value.target);
        buf.writeLong(value.startTick); buf.writeVarInt(value.captureTicks); buf.writeVarInt(value.visualTicks);
        buf.writeFloat(value.scale); buf.writeBoolean(value.active); buf.writeBoolean(value.fadeTarget); buf.writeBoolean(value.failure);
    }
    public static VisualPayload decode(FriendlyByteBuf buf) {
        return new VisualPayload(buf.readUUID(), buf.readResourceLocation(), readVector(buf), readVector(buf),
            buf.readUUID(), buf.readLong(), buf.readVarInt(), buf.readVarInt(), buf.readFloat(), buf.readBoolean(), buf.readBoolean(), buf.readBoolean());
    }

    public VisualPayload(UUID id, ResourceLocation dimension, Vec3 anchor, Vec3 projection, UUID target,
                         long startTick, int captureTicks, int visualTicks, float scale, boolean active, boolean fadeTarget) {
        this(id, dimension, anchor, projection, target, startTick, captureTicks, visualTicks, scale, active, fadeTarget, false);
    }

    public VisualPayload {
        if (captureTicks < 1 || captureTicks > 1200 || visualTicks < captureTicks || visualTicks > 2400
                || !Float.isFinite(scale) || scale < 0.1F || scale > 8
                || !finite(anchor) || !finite(projection))
            throw new IllegalArgumentException("Invalid Crucifix visual payload");
    }
    private static boolean finite(Vec3 v) { return Double.isFinite(v.x) && Double.isFinite(v.y) && Double.isFinite(v.z); }
    private static void writeVector(FriendlyByteBuf buf, Vec3 v) { buf.writeDouble(v.x); buf.writeDouble(v.y); buf.writeDouble(v.z); }
    private static Vec3 readVector(FriendlyByteBuf buf) { return new Vec3(buf.readDouble(), buf.readDouble(), buf.readDouble()); }
    public VisualPayload stopped() {
        return new VisualPayload(id, dimension, anchor, projection, target, startTick, captureTicks, visualTicks, scale, false, fadeTarget, failure);
    }
}
