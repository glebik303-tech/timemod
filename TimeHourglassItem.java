package com.krator.timemod.item;

import com.krator.timemod.KratorMod;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import javax.annotation.Nullable;

import java.util.ArrayDeque;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/** ПКМ — откат времени: игрок возвращается на позицию (и здоровье) ~10 секунд назад. */
@Mod.EventBusSubscriber(modid = KratorMod.MODID)
public class TimeHourglassItem extends Item {
    private record Snapshot(ResourceKey<Level> dim, Vec3 pos, float health, float yRot, float xRot) {}

    private static final Map<UUID, ArrayDeque<Snapshot>> HISTORY = new ConcurrentHashMap<>();

    public TimeHourglassItem(Properties props) {
        super(props);
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent e) {
        if (e.phase != TickEvent.Phase.END || !(e.player instanceof ServerPlayer p) || p.tickCount % 20 != 0) return;
        ArrayDeque<Snapshot> q = HISTORY.computeIfAbsent(p.getUUID(), k -> new ArrayDeque<>());
        q.addLast(new Snapshot(p.level().dimension(), p.position(), p.getHealth(), p.getYRot(), p.getXRot()));
        while (q.size() > 10) q.removeFirst();
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player.getCooldowns().isOnCooldown(this)) return InteractionResultHolder.fail(stack);
        if (player instanceof ServerPlayer sp) {
            ArrayDeque<Snapshot> q = HISTORY.get(sp.getUUID());
            Snapshot snap = q == null ? null : q.peekFirst();
            if (snap == null || snap.dim() != level.dimension() || q.size() < 3) {
                sp.displayClientMessage(Component.translatable("message.krator.no_history"), true);
                return InteractionResultHolder.fail(stack);
            }
            ServerLevel sl = sp.serverLevel();
            sl.sendParticles(ParticleTypes.REVERSE_PORTAL, sp.getX(), sp.getY(0.5), sp.getZ(), 40, 0.4, 0.8, 0.4, 0.2);
            sp.connection.teleport(snap.pos().x, snap.pos().y, snap.pos().z, snap.yRot(), snap.xRot());
            sp.setHealth(Math.min(sp.getMaxHealth(), Math.max(sp.getHealth(), snap.health())));
            sp.fallDistance = 0;
            sp.removeEffect(MobEffects.MOVEMENT_SLOWDOWN);
            sp.removeEffect(MobEffects.DIG_SLOWDOWN);
            sp.removeEffect(MobEffects.WEAKNESS);
            sl.sendParticles(ParticleTypes.REVERSE_PORTAL, snap.pos().x, snap.pos().y + 1, snap.pos().z, 40, 0.4, 0.8, 0.4, 0.2);
            sl.playSound(null, sp.blockPosition(), SoundEvents.BEACON_POWER_SELECT, SoundSource.PLAYERS, 1.0F, 0.6F);
            sp.displayClientMessage(Component.translatable("message.krator.rewind"), true);
            q.clear();
            player.getCooldowns().addCooldown(this, 600);
            stack.hurtAndBreak(1, player, p -> p.broadcastBreakEvent(hand));
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return true;
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tip, TooltipFlag flag) {
        tip.add(Component.translatable("tooltip.krator.hourglass"));
    }
}
