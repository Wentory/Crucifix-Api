package com.wentory.crucifix_api;

import com.wentory.crucifix_api.api.BanishmentOptions;
import com.wentory.crucifix_api.api.CrucifixResult;
import com.wentory.crucifix_api.internal.InteractionRegistry;
import com.wentory.crucifix_api.network.VisualPayload;
import com.google.gson.JsonParser;
import com.wentory.crucifix_api.client.BanishmentVertexConsumerTest;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import io.netty.buffer.Unpooled;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.RegistryAccess;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;

public final class ApiTest {
    public static void main(String[] args) throws Exception {
        registry();
        validation();
        packets();
        resources();
        BanishmentVertexConsumerTest.main(args);
        System.out.println("Crucifix API: empty registry, priorities, PASS fallback, filters, duplicate IDs, snapshots, costs, profiles and packet round-trips passed");
    }
    private static void registry() {
        var registry = new InteractionRegistry<String, CrucifixResult>();
        check(registry.dispatch("zombie", CrucifixResult.PASS, CrucifixResult::handled) == CrucifixResult.PASS, "empty API must not handle vanilla mobs");
        var calls = new ArrayList<String>();
        registry.register("other:z", 0, value -> true, value -> { calls.add("z"); return CrucifixResult.success(9, 1); });
        registry.register("other:a", 0, value -> true, value -> { calls.add("a"); return CrucifixResult.success(2, 1); });
        registry.register("other:high", 10, value -> true, value -> { calls.add("high"); return CrucifixResult.PASS; });
        registry.register("other:filtered", 100, value -> false, value -> { throw new AssertionError("filtered handler invoked"); });
        var result = registry.dispatch("zombie", CrucifixResult.PASS, CrucifixResult::handled);
        check(result.durabilityCost() == 2 && calls.equals(List.of("high", "a")), "priority, ID tie-breaking and PASS fallback");
        invalid(() -> registry.register("other:a", 999, value -> true, value -> CrucifixResult.PASS));
        var snapshot = registry.ids();
        registry.register("new:rule", -1, value -> true, value -> CrucifixResult.PASS);
        check(!snapshot.contains("new:rule"), "registration snapshots must remain immutable");
        var refusal = new InteractionRegistry<String, CrucifixResult>();
        refusal.register("a:deny", 1, value -> true, value -> CrucifixResult.resisted(0, 0));
        refusal.register("b:lower", 0, value -> true, value -> { throw new AssertionError("RESISTED must stop lower rules"); });
        check(!refusal.dispatch("boss", CrucifixResult.PASS, CrucifixResult::handled).successful(), "resisted outcome");
    }
    private static void validation() {
        check(!CrucifixResult.PASS.handled(), "PASS is not a success");
        check(CrucifixResult.success(1, 20).successful(), "success result");
        invalid(() -> CrucifixResult.success(-1, 20));
        invalid(() -> CrucifixResult.resisted(0, -1));
        invalid(() -> new CrucifixResult(CrucifixResult.Outcome.PASS, 1, 0));
        invalid(() -> new BanishmentOptions(0, 10, 1, true, true, true));
        invalid(() -> new BanishmentOptions(100, 99, 1, true, true, true));
        invalid(() -> new BanishmentOptions(1, 10, Float.NaN, true, true, true));
        check(BanishmentOptions.DEFAULT.captureTicks() < BanishmentOptions.DEFAULT.visualTicks(), "visual outro survives capture");
        check(!BanishmentOptions.DEFAULT.fadeTarget(), "target animation must be opt-in");
        var options = BanishmentOptions.DEFAULT.withTiming(80, 160).withScale(1.5F)
                .withTargetFrozen(false).withDamageProtection(false).withTargetAnimation();
        check(options.absorptionStartTick() == 56 && options.visualTicks() == 160 && options.scale() == 1.5F
                && !options.freezeTarget() && !options.protectTarget() && options.fadeTarget(), "named banishment settings");
    }
    private static void packets() {
        var payload = new VisualPayload(UUID.randomUUID(), ResourceLocation.withDefaultNamespace("overworld"),
                new Vec3(1, 70, -8), new Vec3(2, 71, -9), UUID.randomUUID(), 1234, 100, 180, 1.5F, true, true);
        for (var value : List.of(payload, payload.stopped(), new VisualPayload(payload.id(), payload.dimension(),
                payload.anchor(), payload.projection(), payload.target(), 1234, 190, 238, 1, true, false, true))) {
            var buffer = new RegistryFriendlyByteBuf(Unpooled.buffer(), RegistryAccess.EMPTY);
            try {
                VisualPayload.CODEC.encode(buffer, value);
                check(VisualPayload.CODEC.decode(buffer).equals(value) && !buffer.isReadable(), "visual packet round-trip");
            } finally { buffer.release(); }
        }
        invalid(() -> new VisualPayload(payload.id(), payload.dimension(), new Vec3(Double.NaN, 0, 0),
                payload.projection(), payload.target(), 0, 1, 2, 1, true, true));
    }
    private static void resources() throws Exception {
        var loader = ApiTest.class.getClassLoader();
        for (String name : List.of("crucifix", "crucifix_circle", "crucifix_circle_shine")) {
            try (var input = loader.getResourceAsStream("assets/crucifix_api/models/item/" + name + ".json")) {
                check(input != null, "missing model: " + name);
                var model = JsonParser.parseReader(new InputStreamReader(input, StandardCharsets.UTF_8)).getAsJsonObject();
                for (var value : model.getAsJsonObject("textures").entrySet()) {
                    var id = ResourceLocation.parse(value.getValue().getAsString());
                    check(id.getNamespace().equals("crucifix_api") && id.getPath().startsWith("item/"), "item texture must be in the item atlas: " + id);
                    String texture = "assets/" + id.getNamespace() + "/textures/" + id.getPath() + ".png";
                    check(loader.getResource(texture) != null, "missing texture: " + texture);
                }
            }
        }
        try (var input = loader.getResourceAsStream("assets/crucifix_api/sounds/crucifix/success.ogg")) {
            check(input != null && new String(input.readNBytes(4), StandardCharsets.US_ASCII).equals("OggS"), "missing/invalid sound");
        }
        try (var input = loader.getResourceAsStream("data/crucifix_api/tags/item/crucifixes.json")) {
            check(input != null, "missing Crucifix tag");
            var tag = JsonParser.parseReader(new InputStreamReader(input, StandardCharsets.UTF_8)).getAsJsonObject();
            check(tag.getAsJsonArray("values").get(0).getAsString().equals("crucifix_api:crucifix"), "base Crucifix must be recognized by the API");
        }
        System.out.println("Crucifix resources: authored model texture paths, item atlas placement, OGG sound and base-item tag passed");
    }
    private static void invalid(Runnable action) {
        try { action.run(); } catch (IllegalArgumentException expected) { return; }
        throw new AssertionError("Invalid API input was accepted");
    }
    private static void check(boolean condition, String message) { if (!condition) throw new AssertionError(message); }
}
