package com.krator.timemod.world;

import com.krator.timemod.KratorMod;
import com.krator.timemod.ModRegistry;
import com.krator.timemod.entity.ChronoGuardian;
import com.mojang.serialization.Codec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.block.entity.SpawnerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/**
 * Часовая крепость 15x15: внешняя стена, 4 угловые башни (2 с сундуками, 2 со спавнерами),
 * внутренний бастион с пауками, сундуком с лутом и боссом — Хранителем Времени.
 */
public class ClockworkFortressFeature extends Feature<NoneFeatureConfiguration> {
    private static final ResourceLocation LOOT = new ResourceLocation(KratorMod.MODID, "chests/fortress");

    public ClockworkFortressFeature(Codec<NoneFeatureConfiguration> codec) {
        super(codec);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> ctx) {
        WorldGenLevel level = ctx.level();
        RandomSource rnd = ctx.random();
        BlockPos o = ctx.origin();
        final int ox = o.getX() - 7, oz = o.getZ() - 7;

        // подходящая поверхность? (острова в пустоте — нужна почти ровная земля)
        int min = Integer.MAX_VALUE, max = Integer.MIN_VALUE;
        int[][] pts = {{0, 0}, {14, 0}, {0, 14}, {14, 14}, {7, 7}, {7, 0}, {0, 7}, {14, 7}, {7, 14}};
        for (int[] p : pts) {
            int h = level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, ox + p[0], oz + p[1]);
            if (h <= level.getMinBuildHeight() + 8) return false;
            min = Math.min(min, h);
            max = Math.max(max, h);
        }
        if (max - min > 5 || max > 230) return false;
        final int base = max;

        BlockState B = ModRegistry.CLOCKWORK_BRICKS.get().defaultBlockState();
        BlockState S = ModRegistry.CHRONO_STONE.get().defaultBlockState();
        BlockState K = ModRegistry.CHRONO_BLOCK.get().defaultBlockState();
        BlockState F = ModRegistry.PORTAL_FRAME.get().defaultBlockState();
        BlockState AIR = Blocks.AIR.defaultBlockState();
        BlockState LANTERN = Blocks.SOUL_LANTERN.defaultBlockState();

        // расчистка + пол + фундамент
        for (int lx = 0; lx < 15; lx++) {
            for (int lz = 0; lz < 15; lz++) {
                for (int ly = 0; ly <= 11; ly++) set(level, ox + lx, base + ly, oz + lz, AIR);
                set(level, ox + lx, base - 1, oz + lz, rnd.nextInt(5) == 0 ? B : S);
                for (int y = base - 2; y > base - 14; y--) {
                    BlockPos p = new BlockPos(ox + lx, y, oz + lz);
                    BlockState bs = level.getBlockState(p);
                    if (bs.isAir() || bs.canBeReplaced() || !bs.getFluidState().isEmpty()) level.setBlock(p, B, 2);
                    else break;
                }
            }
        }

        // внешняя стена
        for (int lx = 0; lx < 15; lx++) {
            for (int lz = 0; lz < 15; lz++) {
                if (lx == 0 || lx == 14 || lz == 0 || lz == 14) {
                    for (int ly = 0; ly <= 5; ly++) set(level, ox + lx, base + ly, oz + lz, rnd.nextInt(9) == 0 ? S : B);
                    if ((lx + lz) % 2 == 0) set(level, ox + lx, base + 6, oz + lz, B);
                }
            }
        }
        // южные ворота
        for (int lx = 6; lx <= 8; lx++) for (int ly = 0; ly <= 3; ly++) set(level, ox + lx, base + ly, oz + 14, AIR);
        for (int ly = 0; ly <= 5; ly++) {
            set(level, ox + 5, base + ly, oz + 14, F);
            set(level, ox + 9, base + ly, oz + 14, F);
        }
        set(level, ox + 5, base + 6, oz + 14, LANTERN);
        set(level, ox + 9, base + 6, oz + 14, LANTERN);

        // угловые башни
        int[][] corners = {{0, 0}, {12, 0}, {0, 12}, {12, 12}};
        for (int[] c : corners) {
            for (int tx = 0; tx < 3; tx++) {
                for (int tz = 0; tz < 3; tz++) {
                    boolean centre = tx == 1 && tz == 1;
                    for (int ly = 0; ly <= 8; ly++) {
                        set(level, ox + c[0] + tx, base + ly, oz + c[1] + tz, centre ? AIR : B);
                    }
                    if (!centre && (tx == 0 || tx == 2) && (tz == 0 || tz == 2)) {
                        set(level, ox + c[0] + tx, base + 9, oz + c[1] + tz, B);
                    }
                }
            }
            int doorX = c[0] == 0 ? c[0] + 2 : c[0];          // проём в сторону двора
            for (int ly = 0; ly <= 1; ly++) set(level, ox + doorX, base + ly, oz + c[1] + 1, AIR);
            set(level, ox + c[0] + (c[0] == 0 ? 0 : 2), base + 10, oz + c[1] + (c[1] == 0 ? 0 : 2), LANTERN);
            set(level, ox + c[0] + 1, base + 9, oz + c[1] + 1, K);   // светящийся потолок
        }
        chest(level, rnd, ox + 1, base, oz + 1);
        chest(level, rnd, ox + 13, base, oz + 1);
        spawner(level, rnd, ox + 1, base, oz + 13, ModRegistry.CHRONO_WRAITH.get());
        spawner(level, rnd, ox + 13, base, oz + 13, ModRegistry.CLOCKWORK_SENTINEL.get());

        // внутренний бастион 7x7
        for (int lx = 4; lx <= 10; lx++) {
            for (int lz = 4; lz <= 10; lz++) {
                boolean wall = lx == 4 || lx == 10 || lz == 4 || lz == 10;
                if (wall) for (int ly = 0; ly <= 6; ly++) set(level, ox + lx, base + ly, oz + lz, B);
                set(level, ox + lx, base + 7, oz + lz, S);
                if (!wall) set(level, ox + lx, base - 1, oz + lz, (lx + lz) % 2 == 0 ? K : S);
            }
        }
        for (int lx = 6; lx <= 8; lx++) for (int ly = 0; ly <= 2; ly++) set(level, ox + lx, base + ly, oz + 10, AIR);
        set(level, ox + 7, base + 7, oz + 7, Blocks.SEA_LANTERN.defaultBlockState());
        set(level, ox + 5, base, oz + 9, F); set(level, ox + 9, base, oz + 9, F);
        spawner(level, rnd, ox + 9, base + 1, oz + 5, ModRegistry.TIME_SPIDER.get());
        set(level, ox + 9, base, oz + 5, B);
        chest(level, rnd, ox + 7, base, oz + 5);

        // босс
        ChronoGuardian boss = ModRegistry.CHRONO_GUARDIAN.get().create(level.getLevel());
        if (boss != null) {
            boss.moveTo(ox + 7.5, base, oz + 7.5, 0.0F, 0.0F);
            boss.finalizeSpawn(level, level.getCurrentDifficultyAt(boss.blockPosition()), MobSpawnType.STRUCTURE, null, null);
            boss.setPersistenceRequired();
            level.addFreshEntityWithPassengers(boss);
        }
        return true;
    }

    private static void set(WorldGenLevel l, int x, int y, int z, BlockState s) {
        l.setBlock(new BlockPos(x, y, z), s, 2);
    }

    private static void chest(WorldGenLevel l, RandomSource r, int x, int y, int z) {
        BlockPos p = new BlockPos(x, y, z);
        l.setBlock(p, Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, Direction.SOUTH), 2);
        RandomizableContainerBlockEntity.setLootTable(l, r, p, LOOT);
    }

    private static void spawner(WorldGenLevel l, RandomSource r, int x, int y, int z, EntityType<?> type) {
        BlockPos p = new BlockPos(x, y, z);
        l.setBlock(p, Blocks.SPAWNER.defaultBlockState(), 2);
        BlockEntity be = l.getBlockEntity(p);
        if (be instanceof SpawnerBlockEntity sp) sp.setEntityId(type, r);
    }
}
