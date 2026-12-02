package com.wentory.crucifix_api.api;

import com.wentory.crucifix_api.CrucifixMod;
import com.wentory.crucifix_api.api.event.CrucifixUseEvent;
import com.wentory.crucifix_api.api.event.CrucifixUsedEvent;
import com.wentory.crucifix_api.internal.InteractionRegistry;
import java.util.List;
import java.util.HashSet;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.function.Predicate;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import com.wentory.crucifix_api.api.event.CrucifixEvents;

/** Public integration entry point. No Ransom classes, vanilla entity handlers or client types are required. */
public final class CrucifixApi {
    public static final TagKey<Item> CRUCIFIXES = TagKey.create(Registries.ITEM, CrucifixMod.id("crucifixes"));
    private static final InteractionRegistry<CrucifixContext, CrucifixResult> INTERACTIONS = new InteractionRegistry<>();
    private static final Set<UUID> IN_USE = new HashSet<>();
    private CrucifixApi() {}

    /** Register during common setup. Higher priority wins; ties are sorted by interaction ID. IDs must be unique. */
    public static void register(Identifier id, int priority, Predicate<CrucifixContext> matches, CrucifixInteraction handler) {
        Objects.requireNonNull(handler);
        INTERACTIONS.register(id.toString(), priority, matches, handler::interact);
    }
    public static void registerEntity(Identifier id, int priority, EntityType<?> type, CrucifixInteraction handler) {
        register(id, priority, c -> c.target() instanceof CrucifixTarget.EntityTarget t && t.entity().getType() == type, handler);
    }

    /** Register standard removal for an opted-in mob type. A success costs one durability. */
    public static void registerBanishment(Identifier id, EntityType<? extends Mob> type, BanishmentStyle style) {
        Objects.requireNonNull(style);
        registerEntity(id, 0, type, context -> banish(context, style));
    }

    /** Standard removal for use inside a registered handler, including one with custom conditions. */
    public static CrucifixResult banish(CrucifixContext context, BanishmentStyle style) {
        Objects.requireNonNull(style);
        if (!(context.target() instanceof CrucifixTarget.EntityTarget target) || !(target.entity() instanceof Mob mob)
                || !mob.isAlive() || mob.isRemoved() || mob.level() != context.level()) return CrucifixResult.PASS;
        if (CrucifixBanishments.isActive(mob)) return CrucifixResult.resisted(0, 0);
        if (style == BanishmentStyle.CIRCLE) {
            return CrucifixBanishments.start(context, mob, BanishmentOptions.DEFAULT.withTargetAnimation(), Entity::discard)
                    .isPresent() ? CrucifixResult.success(1, 20) : CrucifixResult.resisted(0, 0);
        }
        mob.discard();
        return CrucifixResult.success(1, 20);
    }

    public static void registerBlock(Identifier id, int priority, Block block, CrucifixInteraction handler) {
        register(id, priority, c -> c.target() instanceof CrucifixTarget.BlockTarget t && c.level().getBlockState(t.pos()).is(block), handler);
    }
    public static List<String> registeredInteractions() { return INTERACTIONS.ids(); }
    public static boolean isCrucifix(ItemStack stack) { return stack.is(CRUCIFIXES); }

    /** Also callable by trusted server-side addons for defensive/automatic reactions. */
    public static CrucifixResult tryUse(ServerPlayer player, InteractionHand hand, CrucifixTarget target, CrucifixTrigger trigger) {
        return tryUseSource(player, hand, player.getItemInHand(hand),
                hand == InteractionHand.OFF_HAND ? 40 : player.getInventory().getSelectedSlot(), target, trigger);
    }

    /** Trusted server integrations can activate an owned inventory stack without moving it into the hand. */
    public static CrucifixResult tryUseInventory(ServerPlayer player, int slot, CrucifixTarget target, CrucifixTrigger trigger) {
        if (slot < 0 || slot >= player.getInventory().getContainerSize()) return CrucifixResult.PASS;
        return tryUseSource(player, slot == 40 ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND,
                player.getInventory().getItem(slot), slot, target, trigger);
    }

    private static CrucifixResult tryUseSource(ServerPlayer player, InteractionHand hand, ItemStack stack, int slot,
                                               CrucifixTarget target, CrucifixTrigger trigger) {
        Objects.requireNonNull(player); Objects.requireNonNull(hand); Objects.requireNonNull(target); Objects.requireNonNull(trigger);
        if (!player.level().getServer().isSameThread())
            throw new IllegalStateException("Crucifix interactions must run on the server thread");
        if (!player.isAlive() || player.isSpectator() || !isCrucifix(stack) || player.getCooldowns().isOnCooldown(stack))
            return CrucifixResult.PASS;
        if (target instanceof CrucifixTarget.EntityTarget t && (t.entity().isRemoved() || t.entity().level() != player.level()))
            return CrucifixResult.PASS;
        if (target instanceof CrucifixTarget.BlockTarget t && !player.level().hasChunkAt(t.pos()))
            return CrucifixResult.PASS;
        var context = new CrucifixContext(player, hand, stack, target, trigger, slot);
        if (!IN_USE.add(player.getUUID())) return CrucifixResult.PASS;
        try {
            var use = new CrucifixUseEvent(context);
            CrucifixEvents.USE.invoker().onUse(use);
            if (use.isCanceled()) return CrucifixResult.PASS;
            var result = INTERACTIONS.dispatch(context, CrucifixResult.PASS, CrucifixResult::handled);
            if (result.handled()) {
                var cooldownGroup = player.getCooldowns().getCooldownGroup(stack);
                if (result.durabilityCost() > 0 && player.getInventory().getItem(slot) == stack) {
                    boolean held = context.held();
                    stack.hurtAndBreak(result.durabilityCost(), player.level(), player, item -> {
                        if (held) player.onEquippedItemBroken(item,
                                hand == InteractionHand.MAIN_HAND ? EquipmentSlot.MAINHAND : EquipmentSlot.OFFHAND);
                        else player.awardStat(Stats.ITEM_BROKEN.get(item));
                    });
                    player.getInventory().setChanged();
                    player.inventoryMenu.broadcastChanges();
                }
                if (result.cooldownTicks() > 0) player.getCooldowns().addCooldown(cooldownGroup, result.cooldownTicks());
                CrucifixEvents.USED.invoker().onUsed(new CrucifixUsedEvent(context, result));
            }
            return result;
        } finally {
            IN_USE.remove(player.getUUID());
        }
    }
}
