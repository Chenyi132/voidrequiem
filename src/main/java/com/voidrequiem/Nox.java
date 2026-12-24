package com.voidrequiem;

import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.monster.Vex;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.EvokerFangs;
import net.minecraft.world.level.Level;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.object.PlayState;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

public class Nox extends Monster implements GeoEntity {
    private static final EntityDataAccessor<Integer> PHASE = SynchedEntityData.defineId(Nox.class, EntityDataSerializers.INT);
    private static final String[] NAMES = {"THE AWAKENING", "VOID CORRUPTION", "THE ABYSS", "ANNIHILATION"};
    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private final ServerBossEvent bar = new ServerBossEvent(Component.literal("NØX"),
            BossEvent.BossBarColor.PURPLE, BossEvent.BossBarOverlay.NOTCHED_20);
    private String action = "";
    private net.minecraft.core.BlockPos lastSafe;
    private int stomp;
    private int actionTicks, cooldown = 40, transition;

    public Nox(EntityType<? extends Monster> type, Level level) {
        super(type, level);
        xpReward = 500;
        setPersistenceRequired();
        setMaxUpStep(1.5f);
    }

    public static AttributeSupplier.Builder attributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 1000).add(Attributes.ARMOR, 10)
                .add(Attributes.ATTACK_DAMAGE, 14).add(Attributes.MOVEMENT_SPEED, 0.25)
                .add(Attributes.FOLLOW_RANGE, 48).add(Attributes.KNOCKBACK_RESISTANCE, 0.5);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(PHASE, 1);
    }

    public int phase() { return entityData.get(PHASE); }

    @Override
    protected void registerGoals() {
        targetSelector.addGoal(1, new HurtByTargetGoal(this));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        ServerLevel level = (ServerLevel) level();
        bar.setProgress(getHealth() / getMaxHealth());
        bar.setName(Component.literal("NØX, The Void Annihilator | Fase " + phase() + ": " + NAMES[phase() - 1]));

        if (voidReturn(level)) return;

        float hp = getHealth() / getMaxHealth();
        int wanted = hp > 0.75f ? 1 : hp > 0.5f ? 2 : hp > 0.25f ? 3 : 4;
        if (wanted > phase()) {
            entityData.set(PHASE, phase() + 1);
            transition = 60;
            actionTicks = 0;
            getNavigation().stop();
            triggerAnim("action", "phase");
            sound(SoundEvents.WITHER_SPAWN, 0.6f);
            for (ServerPlayer p : bar.getPlayers())
                p.displayClientMessage(Component.literal("§5" + NAMES[phase() - 1]), true);
        }
        setNoGravity(phase() >= 3);
        if (phase() >= 2) particles(ParticleTypes.REVERSE_PORTAL, phase() * 3);

        if (transition > 0) {
            transition--;
            setDeltaMovement(0, 0, 0);
            particles(ParticleTypes.DRAGON_BREATH, 10);
            return;
        }

        LivingEntity target = getTarget();
        if (target == null || !target.isAlive()) {
            setDeltaMovement(getDeltaMovement().multiply(0.8, 0.8, 0.8));
            return;
        }
        getLookControl().setLookAt(target, 30, 30);

        if (phase() >= 3) {
            var to = target.position().add(0, 2, 0).subtract(position());
            var move = to.horizontalDistance() > 3 ? to.normalize().scale(phase() == 4 ? 0.3 : 0.2)
                    : new net.minecraft.world.phys.Vec3(0, Math.signum(to.y - 2) * 0.1, 0);
            setDeltaMovement(move);
            setYRot((float) (Math.atan2(to.z, to.x) * 180 / Math.PI) - 90);
            yBodyRot = getYRot();
        } else if (tickCount % 10 == 0) {
            getNavigation().moveTo(target, phase() == 2 ? 1.2 : 1.0);
        }

        if (actionTicks > 0) {
            if (--actionTicks == 0) resolve(level, target);
        } else if (--cooldown <= 0) {
            choose(target);
            cooldown = 70 - phase() * 10;
        }
    }

    // si cae al vacio vuelve desde el cielo con un zapatazo
    private boolean voidReturn(ServerLevel level) {
        boolean abyss = level.dimension() == Story.ABYSS;
        if (lastSafe == null || onGround() && stomp == 0) lastSafe = blockPosition();
        if (getY() < (abyss ? 30 : level.getMinBuildHeight() - 10)) {
            double x = abyss ? 0.5 : lastSafe.getX() + 0.5;
            double z = abyss ? 0.5 : lastSafe.getZ() + 0.5;
            teleportTo(x, (abyss ? 63 : lastSafe.getY()) + 35, z);
            stomp = 100;
            actionTicks = 0;
            getNavigation().stop();
            sound(SoundEvents.ENDER_DRAGON_GROWL, 0.4f);
            triggerAnim("action", "fall");
        }
        if (stomp == 0) return false;
        setNoGravity(true);
        setDeltaMovement(0, -1.5, 0);
        if (--stomp == 0 || onGround()) {
            stomp = 0;
            setDeltaMovement(0, 0, 0);
            triggerAnim("action", "stomp");
            particles(ParticleTypes.EXPLOSION_EMITTER, 6);
            sound(SoundEvents.GENERIC_EXPLODE, 0.4f);
            for (Player p : level.getEntitiesOfClass(Player.class, getBoundingBox().inflate(18, 4, 18))) {
                p.hurt(damageSources().mobAttack(this), 16);
                p.knockback(2.5, getX() - p.getX(), getZ() - p.getZ());
                p.push(0, 0.8, 0);
                p.hurtMarked = true;
            }
        }
        return true;
    }

    private void choose(LivingEntity target) {
        String[] options = distanceToSqr(target) < 110 ? new String[]{"attack", "attack", "roar", "slam"}
                : phase() == 1 ? new String[]{"roar", "summon", "slam", "pull"}
                : phase() == 2 ? new String[]{"bolt", "teleport", "summon", "skulls", "pull"}
                : phase() == 3 ? new String[]{"bolt", "teleport", "fangs", "skulls", "lightning", "darkness"}
                : new String[]{"bolt", "fangs", "skulls", "lightning", "darkness", "pull", "slam", "summon"};
        action = options[random.nextInt(options.length)];
        String anim = switch (action) {
            case "attack", "slam" -> "attack";
            case "roar", "pull", "darkness" -> "roar";
            case "teleport" -> "teleport";
            default -> "summon";
        };
        triggerAnim("action", anim);
        actionTicks = anim.equals("roar") || anim.equals("summon") ? 20 : 10;
    }

    private void resolve(ServerLevel level, LivingEntity target) {
        float power = 1 + (phase() - 1) * 0.25f;
        switch (action) {
            case "attack" -> {
                if (distanceToSqr(target) < 130) doHurtTarget(target);
            }
            case "roar" -> {
                sound(SoundEvents.ENDER_DRAGON_GROWL, 0.5f);
                particles(ParticleTypes.SONIC_BOOM, 8);
                for (Player p : level.getEntitiesOfClass(Player.class, getBoundingBox().inflate(9))) {
                    p.hurt(damageSources().mobAttack(this), 8 * power);
                    p.knockback(1.6, getX() - p.getX(), getZ() - p.getZ());
                    p.hurtMarked = true;
                }
            }
            case "summon" -> {
                if (level.getEntitiesOfClass(Vex.class, getBoundingBox().inflate(32)).size() >= 6) return;
                for (int i = 0; i < 2; i++) {
                    Vex vex = EntityType.VEX.create(level);
                    if (vex == null) continue;
                    vex.moveTo(getX() + random.nextInt(7) - 3, getY() + 10, getZ() + random.nextInt(7) - 3, 0, 0);
                    vex.setTarget(target);
                    vex.setLimitedLife(600);
                    level.addFreshEntity(vex);
                }
            }
            case "bolt" -> {
                var from = position().add(0, 9, 0);
                var step = target.getEyePosition().subtract(from).scale(0.05);
                for (int i = 0; i <= 20; i++) {
                    var p = from.add(step.scale(i));
                    level.sendParticles(ParticleTypes.DRAGON_BREATH, p.x, p.y, p.z, 4, 0.1, 0.1, 0.1, 0);
                }
                if (hasLineOfSight(target)) target.hurt(damageSources().indirectMagic(this, this), 9 * power);
                sound(SoundEvents.SHULKER_SHOOT, 0.5f);
            }
            case "teleport" -> {
                particles(ParticleTypes.PORTAL, 80);
                if (randomTeleport(target.getX() + random.nextInt(19) - 9, target.getY(), target.getZ() + random.nextInt(19) - 9, true))
                    sound(SoundEvents.ENDERMAN_TELEPORT, 0.5f);
            }
            case "fangs" -> {
                int ring = phase() == 4 ? 16 : 8;
                for (int i = 0; i < ring; i++) {
                    double a = Math.PI * 2 * i / ring;
                    level.addFreshEntity(new EvokerFangs(level, target.getX() + Math.cos(a) * 2, target.getY(),
                            target.getZ() + Math.sin(a) * 2, (float) a, 10, this));
                }
                level.addFreshEntity(new EvokerFangs(level, target.getX(), target.getY(), target.getZ(), 0, 16, this));
            }
            case "slam" -> {
                particles(ParticleTypes.EXPLOSION, 30);
                sound(SoundEvents.GENERIC_EXPLODE, 0.5f);
                for (Player p : level.getEntitiesOfClass(Player.class, getBoundingBox().inflate(14, 2, 14))) {
                    if (!p.onGround()) continue;
                    p.hurt(damageSources().mobAttack(this), 10 * power);
                    p.push(0, 1.1, 0);
                    p.hurtMarked = true;
                }
            }
            case "pull" -> {
                sound(SoundEvents.WARDEN_SONIC_CHARGE, 0.6f);
                for (Player p : level.getEntitiesOfClass(Player.class, getBoundingBox().inflate(24))) {
                    var v = position().subtract(p.position()).normalize().scale(1.8);
                    p.push(v.x, 0.4, v.z);
                    p.hurtMarked = true;
                }
            }
            case "skulls" -> {
                for (int i = -1; i <= 1; i++) {
                    var from = position().add(i * 5, 13, 0);
                    var to = target.getEyePosition().subtract(from);
                    var skull = new net.minecraft.world.entity.projectile.WitherSkull(level, this, to.x, to.y, to.z);
                    skull.setPos(from.x, from.y, from.z);
                    level.addFreshEntity(skull);
                }
                sound(SoundEvents.WITHER_SHOOT, 0.7f);
            }
            case "lightning" -> {
                for (int i = 0; i < 4; i++) {
                    var bolt = EntityType.LIGHTNING_BOLT.create(level);
                    if (bolt == null) continue;
                    double spread = i == 0 ? 0 : 6;
                    bolt.moveTo(target.getX() + (random.nextDouble() - 0.5) * spread, target.getY(),
                            target.getZ() + (random.nextDouble() - 0.5) * spread);
                    level.addFreshEntity(bolt);
                }
            }
            case "darkness" -> {
                sound(SoundEvents.WARDEN_ROAR, 0.6f);
                for (Player p : level.getEntitiesOfClass(Player.class, getBoundingBox().inflate(24))) {
                    p.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.DARKNESS, 120));
                    p.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.MOVEMENT_SLOWDOWN, 80, 1));
                }
            }
            default -> { }
        }
    }

    private void particles(ParticleOptions type, int count) {
        ((ServerLevel) level()).sendParticles(type, getX(), getY() + 7, getZ(), count, 1.5, 2, 1.5, 0.02);
    }

    private void sound(SoundEvent s, float pitch) {
        level().playSound(null, blockPosition(), s, getSoundSource(), 3, pitch);
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        return transition > 0 && !source.is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY)
                ? false : super.hurt(source, source.is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY) ? amount : amount * 0.2f);
    }

    @Override
    public boolean causeFallDamage(float d, float m, DamageSource s) { return false; }

    @Override
    protected void tickDeath() {
        deathTime++;
        if (!level().isClientSide) {
            particles(ParticleTypes.DRAGON_BREATH, 12);
            bar.setProgress(0);
            if (deathTime >= 80 && !isRemoved()) remove(RemovalReason.KILLED);
        }
    }

    @Override
    public void die(DamageSource source) {
        super.die(source);
        sound(SoundEvents.ENDER_DRAGON_DEATH, 0.6f);
        if (level() instanceof ServerLevel sl && sl.dimension() == Story.ABYSS) Story.reset(sl);
        if (!level().isClientSide) {
            var drop = spawnAtLocation(VoidRequiem.BLADE.get());
            if (drop != null) drop.setUnlimitedLifetime();
            var orb = spawnAtLocation(VoidRequiem.ORB.get());
            if (orb != null) orb.setUnlimitedLifetime();
        }
        for (ServerPlayer p : bar.getPlayers())
            p.sendSystemMessage(Component.literal("§5NØX ha regresado al vacío."));
    }

    @Override
    public void startSeenByPlayer(ServerPlayer p) {
        super.startSeenByPlayer(p);
        bar.addPlayer(p);
    }

    @Override
    public void stopSeenByPlayer(ServerPlayer p) {
        super.stopSeenByPlayer(p);
        bar.removePlayer(p);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("Phase", phase());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("Phase")) entityData.set(PHASE, Mth.clamp(tag.getInt("Phase"), 1, 4));
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar c) {
        c.add(new AnimationController<>(this, "main", 5, state -> {
            if (isDeadOrDying()) return state.setAndContinue(RawAnimation.begin().thenPlayAndHold("death"));
            String name = phase() >= 3 ? "fly" : state.isMoving() ? "walk" : "idle";
            return state.setAndContinue(RawAnimation.begin().thenLoop(name));
        }));
        var actions = new AnimationController<>(this, "action", 3, state -> PlayState.STOP);
        for (String n : new String[]{"attack", "roar", "summon", "teleport", "phase", "stomp", "fall"})
            actions.triggerableAnim(n, RawAnimation.begin().thenPlay(n));
        c.add(actions);
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() { return cache; }
}
