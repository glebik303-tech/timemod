package com.krator.timemod.entity;

import com.krator.timemod.ModRegistry;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.*;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * Хранитель Времени — босс часовой крепости.
 * Способности: остановка времени (сильное замедление), призыв хроно-призраков,
 * во второй фазе (<50% HP) ускоряется и "отматывает" своё здоровье.
 */
public class ChronoGuardian extends Monster {
    private final ServerBossEvent bossEvent = new ServerBossEvent(Component.translatable("entity.krator.chrono_guardian"),
            BossEvent.BossBarColor.PURPLE, BossEvent.BossBarOverlay.NOTCHED_10);

    public ChronoGuardian(EntityType<? extends ChronoGuardian> type, Level level) {
        super(type, level);
        this.xpReward = 250;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 300.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.30D)
                .add(Attributes.ATTACK_DAMAGE, 12.0D)
                .add(Attributes.ARMOR, 10.0D)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0D)
                .add(Attributes.FOLLOW_RANGE, 40.0D);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.1D, false));
        goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.6D));
        goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 16.0F));
        goalSelector.addGoal(7, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new HurtByTargetGoal(this));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    @Override
    public boolean doHurtTarget(Entity target) {
        boolean hit = super.doHurtTarget(target);
        if (hit && target instanceof LivingEntity le) {
            le.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 200, 2), this);
            le.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 200, 1), this);
        }
        return hit;
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        bossEvent.setProgress(getHealth() / getMaxHealth());
        if (getTarget() == null || !(level() instanceof ServerLevel sl)) return;
        boolean phase2 = getHealth() < getMaxHealth() * 0.5F;

        // Остановка времени
        if (tickCount % (phase2 ? 100 : 140) == 0) {
            for (Player p : sl.getEntitiesOfClass(Player.class, getBoundingBox().inflate(20.0D))) {
                p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 5), this);
                p.addEffect(new MobEffectInstance(MobEffects.DIG_SLOWDOWN, 100, 3), this);
                p.displayClientMessage(Component.translatable("message.krator.time_stop"), true);
            }
            sl.sendParticles(ParticleTypes.REVERSE_PORTAL, getX(), getY() + 1.5, getZ(), 120, 2.5, 1.5, 2.5, 0.25);
            sl.playSound(null, blockPosition(), SoundEvents.ENDER_DRAGON_GROWL, SoundSource.HOSTILE, 1.5F, 0.6F);
        }
        // Призыв призраков
        if (tickCount % 400 == 200) {
            for (int i = 0; i < 2; i++) {
                ChronoWraith w = ModRegistry.CHRONO_WRAITH.get().create(sl);
                if (w != null) {
                    w.moveTo(getX() + random.nextInt(7) - 3, getY(), getZ() + random.nextInt(7) - 3, random.nextFloat() * 360F, 0);
                    w.finalizeSpawn(sl, sl.getCurrentDifficultyAt(w.blockPosition()), MobSpawnType.MOB_SUMMONED, null, null);
                    sl.addFreshEntity(w);
                }
            }
            sl.playSound(null, blockPosition(), SoundEvents.EVOKER_PREPARE_SUMMON, SoundSource.HOSTILE, 1.5F, 0.7F);
        }
        // Фаза 2
        if (phase2) {
            addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 40, 1, false, false));
            if (tickCount % 200 == 0) {   // откат собственного времени
                heal(15.0F);
                sl.sendParticles(ParticleTypes.END_ROD, getX(), getY() + 1.5, getZ(), 40, 0.6, 1.2, 0.6, 0.1);
            }
        }
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (level().isClientSide && random.nextInt(2) == 0) {
            level().addParticle(ParticleTypes.REVERSE_PORTAL, getRandomX(0.6), getRandomY(), getRandomZ(0.6), 0, 0.03, 0);
        }
    }

    @Override public boolean canBeAffected(MobEffectInstance e) {
        return e.getEffect() != MobEffects.MOVEMENT_SLOWDOWN && e.getEffect() != MobEffects.DIG_SLOWDOWN && super.canBeAffected(e);
    }
    @Override public boolean canChangeDimensions() { return false; }
    @Override public boolean removeWhenFarAway(double d) { return false; }

    @Override public void startSeenByPlayer(ServerPlayer p) { super.startSeenByPlayer(p); bossEvent.addPlayer(p); }
    @Override public void stopSeenByPlayer(ServerPlayer p) { super.stopSeenByPlayer(p); bossEvent.removePlayer(p); }

    @Override protected SoundEvent getAmbientSound() { return SoundEvents.WARDEN_AMBIENT; }
    @Override protected SoundEvent getHurtSound(DamageSource s) { return SoundEvents.IRON_GOLEM_HURT; }
    @Override protected SoundEvent getDeathSound() { return SoundEvents.WARDEN_DEATH; }

    @Override
    protected void dropCustomDeathLoot(DamageSource src, int looting, boolean recent) {
        super.dropCustomDeathLoot(src, looting, recent);
        spawnAtLocation(new ItemStack(ModRegistry.TIME_HOURGLASS.get()));
        spawnAtLocation(new ItemStack(ModRegistry.CHRONO_CRYSTAL.get(), 4 + random.nextInt(5)));
        spawnAtLocation(new ItemStack(ModRegistry.CHRONO_INGOT.get(), 3 + random.nextInt(4)));
        spawnAtLocation(new ItemStack(ModRegistry.CHRONO_APPLE.get(), 1 + random.nextInt(2)));
    }
}
