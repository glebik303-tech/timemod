package com.krator.timemod.world;

import com.krator.timemod.KratorMod;
import com.krator.timemod.ModRegistry;
import com.krator.timemod.block.TimePortalBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/**
 * Строит портал "из-под земли" слой за слоем, а также отвечает за телепортацию между мирами.
 * Портал: рама 4x5, внутри 2x3 блоков портала.
 */
@Mod.EventBusSubscriber(modid = KratorMod.MODID)
public final class PortalBuilder {
    private PortalBuilder() {}

    public static final ResourceKey<Level> TIME_REALM =
            ResourceKey.create(Registries.DIMENSION, new ResourceLocation(KratorMod.MODID, "time_realm"));
    private static final String RETURN_TAG = "krator_return";

    private static final class Task {
        final ServerLevel level;
        final BlockPos base;
        final Direction.Axis axis;
        int step = -1;
        int wait = 12;

        Task(ServerLevel level, BlockPos base, Direction.Axis axis) {
            this.level = level;
            this.base = base;
            this.axis = axis;
        }
    }

    private static final List<Task> TASKS = new ArrayList<>();

    // ------------------------------------------------------------------ анимация появления
    public static void startEmerging(ServerLevel level, BlockPos base, Direction.Axis axis) {
        level.playSound(null, base, SoundEvents.WARDEN_EMERGE, SoundSource.BLOCKS, 3.0F, 0.6F);
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, groundState(level, base)),
                base.getX() + 0.5, base.getY() + 0.1, base.getZ() + 0.5, 80, 1.8, 0.1, 1.8, 0.2);
        TASKS.add(new Task(level, base, axis));
    }

    @SubscribeEvent
    public static void onTick(TickEvent.ServerTickEvent e) {
        if (e.phase != TickEvent.Phase.END || TASKS.isEmpty()) return;
        Iterator<Task> it = TASKS.iterator();
        while (it.hasNext()) {
            Task t = it.next();
            if (--t.wait > 0) continue;
            t.wait = 7;
            t.step++;
            if (t.step <= 4) {
                buildLayer(t.level, t.base, t.axis, t.step, true);
            } else {
                finish(t.level, t.base, t.axis, true);
                it.remove();
            }
        }
    }

    public static void buildInstant(ServerLevel level, BlockPos base, Direction.Axis axis) {
        for (int v = 0; v <= 4; v++) buildLayer(level, base, axis, v, false);
        finish(level, base, axis, false);
    }

    private static BlockState groundState(ServerLevel level, BlockPos base) {
        BlockState s = level.getBlockState(base.below());
        return s.isAir() ? Blocks.STONE.defaultBlockState() : s;
    }

    private static boolean breakable(ServerLevel level, BlockPos p) {
        return level.getBlockState(p).getDestroySpeed(level, p) >= 0;
    }

    private static void buildLayer(ServerLevel level, BlockPos base, Direction.Axis axis, int v, boolean fx) {
        Direction along = axis == Direction.Axis.X ? Direction.EAST : Direction.SOUTH;
        Direction normal = axis == Direction.Axis.X ? Direction.SOUTH : Direction.EAST;
        BlockState frame = ModRegistry.PORTAL_FRAME.get().defaultBlockState();
        for (int u = 0; u < 4; u++) {
            BlockPos p = base.relative(along, u - 1).above(v);
            boolean isFrame = u == 0 || u == 3 || v == 0 || v == 4;
            if (breakable(level, p)) level.setBlock(p, isFrame ? frame : Blocks.AIR.defaultBlockState(), 3);
            if (v == 0) {   // фундамент под рамой
                for (int d = 1; d <= 6; d++) {
                    BlockPos q = p.below(d);
                    BlockState qs = level.getBlockState(q);
                    if (qs.isAir() || qs.canBeReplaced() || !qs.getFluidState().isEmpty()) {
                        level.setBlock(q, ModRegistry.CHRONO_STONE.get().defaultBlockState(), 3);
                    } else break;
                }
            } else {        // расчищаем проход спереди и сзади
                for (int s = -1; s <= 1; s += 2) {
                    BlockPos q = p.relative(normal, s);
                    if (breakable(level, q) && !level.getBlockState(q).is(ModRegistry.PORTAL_FRAME.get())) {
                        level.setBlock(q, Blocks.AIR.defaultBlockState(), 3);
                    }
                }
            }
        }
        if (fx) {
            double cx = base.getX() + 0.5 + (axis == Direction.Axis.X ? 0.5 : 0);
            double cz = base.getZ() + 0.5 + (axis == Direction.Axis.Z ? 0.5 : 0);
            level.playSound(null, base.above(v), SoundEvents.DEEPSLATE_BREAK, SoundSource.BLOCKS, 2.0F, 0.5F + v * 0.1F);
            level.playSound(null, base.above(v), SoundEvents.ANVIL_PLACE, SoundSource.BLOCKS, 0.6F, 0.4F + v * 0.15F);
            level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, groundState(level, base)),
                    cx, base.getY() + v, cz, 40, 1.5, 0.3, 1.5, 0.15);
            level.sendParticles(ParticleTypes.REVERSE_PORTAL, cx, base.getY() + v + 0.5, cz, 25, 1.0, 0.4, 0.4, 0.1);
        }
    }

    private static void finish(ServerLevel level, BlockPos base, Direction.Axis axis, boolean fx) {
        Direction along = axis == Direction.Axis.X ? Direction.EAST : Direction.SOUTH;
        BlockState portal = ModRegistry.TIME_PORTAL.get().defaultBlockState().setValue(TimePortalBlock.AXIS, axis);
        for (int u = 1; u <= 2; u++) {
            for (int v = 1; v <= 3; v++) {
                level.setBlock(base.relative(along, u - 1).above(v), portal, 2);
            }
        }
        if (fx) {
            level.playSound(null, base, SoundEvents.BEACON_ACTIVATE, SoundSource.BLOCKS, 2.0F, 0.6F);
            level.playSound(null, base, SoundEvents.END_PORTAL_SPAWN, SoundSource.BLOCKS, 0.7F, 1.4F);
            LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(level);
            if (bolt != null) {
                bolt.moveTo(Vec3.atBottomCenterOf(base.above(5)));
                bolt.setVisualOnly(true);
                level.addFreshEntity(bolt);
            }
            level.sendParticles(ParticleTypes.END_ROD, base.getX() + 1.0, base.getY() + 2.5, base.getZ() + 0.5, 60, 0.8, 1.2, 0.8, 0.15);
        }
    }

    // ------------------------------------------------------------------ телепортация
    private static CompoundTag persisted(ServerPlayer p) {
        CompoundTag d = p.getPersistentData();
        if (!d.contains(Player.PERSISTED_NBT_TAG, 10)) d.put(Player.PERSISTED_NBT_TAG, new CompoundTag());
        return d.getCompound(Player.PERSISTED_NBT_TAG);
    }

    public static void travel(ServerPlayer sp) {
        MinecraftServer server = sp.server;
        ServerLevel from = sp.serverLevel();
        CompoundTag saved = persisted(sp);

        if (from.dimension() == TIME_REALM) {
            ServerLevel dest = server.overworld();
            double x, y, z;
            if (saved.contains(RETURN_TAG, 10)) {
                CompoundTag r = saved.getCompound(RETURN_TAG);
                ServerLevel d = server.getLevel(ResourceKey.create(Registries.DIMENSION, new ResourceLocation(r.getString("dim"))));
                if (d != null) dest = d;
                x = r.getDouble("x"); y = r.getDouble("y"); z = r.getDouble("z");
            } else {
                BlockPos s = dest.getSharedSpawnPos();
                x = s.getX() + 0.5; y = s.getY(); z = s.getZ() + 0.5;
            }
            sp.teleportTo(dest, x, y, z, sp.getYRot(), sp.getXRot());
        } else {
            ServerLevel dest = server.getLevel(TIME_REALM);
            if (dest == null) {
                sp.displayClientMessage(Component.translatable("message.krator.no_dimension"), true);
                return;
            }
            CompoundTag r = new CompoundTag();
            r.putString("dim", from.dimension().location().toString());
            r.putDouble("x", sp.getX());
            r.putDouble("y", sp.getY());
            r.putDouble("z", sp.getZ());
            saved.put(RETURN_TAG, r);
            ensureHub(dest);
            sp.teleportTo(dest, 0.5, 100.0, 3.5, 180.0F, 0.0F);
        }
        sp.getPersistentData().putLong("krator_cd", sp.level().getGameTime() + 100);
        sp.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 60, 0, false, false));
        sp.level().playSound(null, sp.blockPosition(), SoundEvents.PORTAL_TRAVEL, SoundSource.PLAYERS, 0.5F, 1.2F);
    }

    /** Площадка-хаб в Измерении Времени: круглая платформа-часы + обратный портал. */
    private static void ensureHub(ServerLevel d) {
        BlockPos center = new BlockPos(0, 99, 0);
        if (d.getBlockState(center).is(ModRegistry.CHRONO_BLOCK.get())) return;
        BlockState stone = ModRegistry.CHRONO_STONE.get().defaultBlockState();
        BlockState bricks = ModRegistry.CLOCKWORK_BRICKS.get().defaultBlockState();
        BlockState metal = ModRegistry.CHRONO_BLOCK.get().defaultBlockState();
        for (int x = -8; x <= 8; x++) {
            for (int z = -8; z <= 8; z++) {
                double r = Math.sqrt(x * x + z * z);
                if (r > 7.5) continue;
                for (int y = 100; y <= 108; y++) d.setBlock(new BlockPos(x, y, z), Blocks.AIR.defaultBlockState(), 2);
                d.setBlock(new BlockPos(x, 99, z), (r >= 5 && r < 6) ? bricks : stone, 2);
                if (r <= 6.2) d.setBlock(new BlockPos(x, 98, z), stone, 2);
                if (r <= 4.2) d.setBlock(new BlockPos(x, 97, z), stone, 2);
            }
        }
        for (int h = 0; h < 12; h++) {          // 12 часовых отметок
            double a = h * Math.PI / 6.0;
            int x = (int) Math.round(6.5 * Math.sin(a));
            int z = (int) Math.round(-6.5 * Math.cos(a));
            d.setBlock(new BlockPos(x, 99, z), metal, 2);
            if (h % 3 == 0 && !(x == 0 && z <= -6)) {
                d.setBlock(new BlockPos(x, 100, z), ModRegistry.PORTAL_FRAME.get().defaultBlockState(), 2);
                d.setBlock(new BlockPos(x, 101, z), Blocks.SOUL_LANTERN.defaultBlockState(), 2);
            }
        }
        d.setBlock(center, metal, 2);
        buildInstant(d, new BlockPos(0, 100, -4), Direction.Axis.X);
    }
}
