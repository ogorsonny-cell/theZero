package com.thezero;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.BossEvent;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

public class TheZeroBoss extends Monster {
    private static final EntityDataAccessor<Boolean> PHASE_TWO = SynchedEntityData.defineId(TheZeroBoss.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> CASTING = SynchedEntityData.defineId(TheZeroBoss.class, EntityDataSerializers.BOOLEAN);

    private static final float PHASE_TWO_HP = 150.0F;
    private static final int INTRO_TICKS = 60;
    private static final int DEATH_TICKS = 60;
    private static final DustParticleOptions RED = new DustParticleOptions(0xFF0000, 2.0F);
    private static final DustParticleOptions BLACK = new DustParticleOptions(0x050005, 1.5F);

    private enum Attack { NONE, COMMAND, LIGHTNING, SUMMON, VANISH }

    private final ServerBossEvent bossEvent = new ServerBossEvent(getUUID(), getDisplayName(),
            BossEvent.BossBarColor.PURPLE, BossEvent.BossBarOverlay.PROGRESS);
    private final List<UUID> minions = new ArrayList<>();

    private Attack attack = Attack.NONE;
    private int attackTick;
    private Vec3 lightningPos = Vec3.ZERO;
    private int globalCooldown = 40;
    private int commandCooldown = 120;
    private int lightningCooldown = 40;
    private int summonCooldown = 200;
    private int vanishCooldown = 100;
    private int waveTimer = 100;
    private int introTicks;
    private Vec3 lastPos = Vec3.ZERO;
    private int stuckChecks;

    public TheZeroBoss(EntityType<? extends TheZeroBoss> type, Level level) {
        super(type, level);
        setPersistenceRequired();
        setCustomNameVisible(true);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 510.0)
                .add(Attributes.ARMOR, 6.0)
                .add(Attributes.ARMOR_TOUGHNESS, 4.0)
                .add(Attributes.ATTACK_DAMAGE, 10.0)
                .add(Attributes.MOVEMENT_SPEED, 0.22)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0)
                .add(Attributes.FOLLOW_RANGE, 64.0)
                .add(Attributes.STEP_HEIGHT, 1.2)
                .add(Attributes.SCALE, 1.2);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(PHASE_TWO, false);
        builder.define(CASTING, false);
    }

    public boolean isPhaseTwo() {
        return entityData.get(PHASE_TWO);
    }

    public boolean isCasting() {
        return entityData.get(CASTING);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.0, true));
        goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 24.0F));
        goalSelector.addGoal(7, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new HurtByTargetGoal(this));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, false));
    }

    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty,
            EntitySpawnReason reason, @Nullable SpawnGroupData data) {
        introTicks = INTRO_TICKS;
        return super.finalizeSpawn(level, difficulty, reason, data);
    }

    // ---- glowna petla serwera ----

    @Override
    protected void customServerAiStep(ServerLevel level) {
        super.customServerAiStep(level);
        bossEvent.setProgress(getHealth() / getMaxHealth());

        if (introTicks > 0) {
            tickIntro(level);
            return;
        }
        if (tickCount % 4 == 0) {
            level.sendParticles(ParticleTypes.SMOKE, getX(), getY() + 1.6, getZ(), 6, 0.5, 1.2, 0.5, 0.01);
            level.sendParticles(BLACK, getX(), getY() + 1.6, getZ(), 4, 0.6, 1.3, 0.6, 0);
        }
        if (!isPhaseTwo() && getHealth() <= PHASE_TWO_HP) startPhaseTwo(level);
        if (isPhaseTwo()) tickWave(level);

        if (globalCooldown > 0) globalCooldown--;
        if (commandCooldown > 0) commandCooldown--;
        if (lightningCooldown > 0) lightningCooldown--;
        if (summonCooldown > 0) summonCooldown--;
        if (vanishCooldown > 0) vanishCooldown--;

        LivingEntity target = getTarget();
        if (target == null || !target.isAlive()) {
            endAttack();
            return;
        }
        if (attack != Attack.NONE) {
            tickAttack(level, target);
        } else {
            if (globalCooldown == 0) chooseAttack(level, target);
            if (tickCount % 20 == 0) checkStuck(level, target);
        }
    }

    private void tickIntro(ServerLevel level) {
        if (introTicks == INTRO_TICKS) {
            playSound(TheZeroMod.S_SPAWN.get(), 4.0F, 1.0F);
            Component title = Component.literal("THE ZERO – Pierwszy Błąd").withStyle(ChatFormatting.DARK_RED, ChatFormatting.BOLD);
            for (ServerPlayer p : level.players()) {
                if (p.distanceToSqr(this) < 64 * 64) p.sendOverlayMessage(title);
            }
        }
        introTicks--;
        getNavigation().stop();
        setDeltaMovement(0, Math.min(0, getDeltaMovement().y), 0);
        double angle = introTicks * 0.45;
        double height = (INTRO_TICKS - introTicks) * 0.055;
        for (int i = 0; i < 3; i++) {
            double a = angle + i * Math.PI * 2 / 3;
            particle(level, RED, getX() + Math.cos(a) * 1.5, getY() + height, getZ() + Math.sin(a) * 1.5);
        }
        level.sendParticles(ParticleTypes.LARGE_SMOKE, getX(), getY() + 0.5, getZ(), 8, 0.8, 0.4, 0.8, 0.02);
        if (introTicks == 0) level.sendParticles(ParticleTypes.EXPLOSION_EMITTER, getX(), getY() + 1.5, getZ(), 1, 0, 0, 0, 0);
    }

    // ---- ataki ----

    private void chooseAttack(ServerLevel level, LivingEntity target) {
        boolean rooted = target.hasEffect(TheZeroMod.ROZKAZ);
        double dist = distanceToSqr(target);
        List<Attack> ready = new ArrayList<>();
        // unieruchomionego gracza boss nie atakuje piorunem ani teleportem, zeby walka byla fair
        if (commandCooldown == 0 && !rooted && dist < 24 * 24 && hasLineOfSight(target)) ready.add(Attack.COMMAND);
        if (lightningCooldown == 0 && !rooted && dist < 40 * 40) ready.add(Attack.LIGHTNING);
        if (summonCooldown == 0 && livingMinions(level) == 0) ready.add(Attack.SUMMON);
        if (vanishCooldown == 0 && !rooted && dist < 40 * 40) ready.add(Attack.VANISH);
        if (ready.isEmpty()) return;

        attack = ready.get(random.nextInt(ready.size()));
        attackTick = 0;
        entityData.set(CASTING, true);
        switch (attack) {
            case COMMAND -> playSound(TheZeroMod.S_COMMAND.get(), 2.5F, 1.0F);
            case LIGHTNING -> {
                lightningPos = target.position();
                playSound(TheZeroMod.S_CHARGE.get(), 2.5F, 1.0F);
            }
            case SUMMON -> playSound(TheZeroMod.S_SUMMON.get(), 2.5F, 1.0F);
            case VANISH -> {
                smokeBurst(level);
                if (teleportBehind(level, target)) {
                    playSound(TheZeroMod.S_TELEPORT.get(), 2.0F, 1.0F);
                    smokeBurst(level);
                } else {
                    vanishCooldown = 60;
                    endAttack();
                }
            }
            default -> { }
        }
    }

    private void tickAttack(ServerLevel level, LivingEntity target) {
        attackTick++;
        getNavigation().stop();
        getLookControl().setLookAt(target, 30.0F, 30.0F);
        switch (attack) {
            case COMMAND -> {
                ring(level, RED, target.position().add(0, 1.0, 0), 1.0);
                if (attackTick >= 20) {
                    // schowanie sie za sciana przerywa rozkaz
                    if (hasLineOfSight(target)) {
                        target.addEffect(new MobEffectInstance(TheZeroMod.ROZKAZ, 40, 0), this);
                        knock(target, new Vec3(-target.getDeltaMovement().x, 0, -target.getDeltaMovement().z));
                    }
                    commandCooldown = cooldown(240);
                    finishAttack();
                }
            }
            case LIGHTNING -> {
                if (attackTick % 3 == 0) ring(level, RED, lightningPos.add(0, 0.2, 0), 2.0);
                if (attackTick >= (isPhaseTwo() ? 22 : 30)) {
                    strikeLightning(level);
                    lightningCooldown = cooldown(120);
                    finishAttack();
                }
            }
            case SUMMON -> {
                ring(level, ParticleTypes.SOUL_FIRE_FLAME, position().add(0, 0.2, 0), 3.0);
                if (attackTick >= 30) {
                    for (int i = 0; i < 4; i++) summon(level, EntityTypes.ZOMBIE, i, target);
                    for (int i = 4; i < 6; i++) summon(level, EntityTypes.SKELETON, i, target);
                    summonCooldown = cooldown(600);
                    finishAttack();
                }
            }
            case VANISH -> {
                // 0,6 s na odskoczenie po teleporcie
                if (attackTick >= 12) {
                    swing(net.minecraft.world.InteractionHand.MAIN_HAND);
                    if (distanceToSqr(target) < 3.5 * 3.5) target.hurtServer(level, damageSources().mobAttack(this), 12.0F);
                    vanishCooldown = cooldown(160);
                    finishAttack();
                }
            }
            default -> finishAttack();
        }
    }

    private void finishAttack() {
        endAttack();
        globalCooldown = cooldown(60);
    }

    private void endAttack() {
        if (attack != Attack.NONE) {
            attack = Attack.NONE;
            entityData.set(CASTING, false);
        }
    }

    private int cooldown(int ticks) {
        return isPhaseTwo() ? ticks * 6 / 10 : ticks;
    }

    private void strikeLightning(ServerLevel level) {
        double x = lightningPos.x;
        double z = lightningPos.z;
        for (double h = 0; h < 14; h += 0.35) {
            x += (random.nextDouble() - 0.5) * 0.35;
            z += (random.nextDouble() - 0.5) * 0.35;
            particle(level, RED, x, lightningPos.y + h, z);
        }
        level.sendParticles(ParticleTypes.EXPLOSION, lightningPos.x, lightningPos.y + 0.3, lightningPos.z, 3, 0.5, 0.2, 0.5, 0);
        level.playSound(null, BlockPos.containing(lightningPos), TheZeroMod.S_LIGHTNING.get(), getSoundSource(), 3.0F, 1.0F);
        for (ServerPlayer p : level.players()) {
            double dx = p.getX() - lightningPos.x;
            double dz = p.getZ() - lightningPos.z;
            if (isEnemy(p) && dx * dx + dz * dz <= 4.0 && Math.abs(p.getY() - lightningPos.y) < 3.0) {
                p.hurtServer(level, damageSources().lightningBolt(), 12.0F);
            }
        }
    }

    private <T extends Mob> void summon(ServerLevel level, EntityType<T> type, int index, LivingEntity target) {
        T mob = type.create(level, EntitySpawnReason.MOB_SUMMONED);
        if (mob == null) return;
        double a = index * Math.PI / 3;
        mob.snapTo(getX() + Math.cos(a) * 3, getY(), getZ() + Math.sin(a) * 3, random.nextFloat() * 360F, 0);
        if (!level.noCollision(mob)) mob.snapTo(getX(), getY(), getZ(), getYRot(), 0);
        mob.finalizeSpawn(level, level.getCurrentDifficultyAt(mob.blockPosition()), EntitySpawnReason.MOB_SUMMONED, null);
        mob.setTarget(target);
        level.addFreshEntity(mob);
        minions.add(mob.getUUID());
        level.sendParticles(ParticleTypes.SOUL, mob.getX(), mob.getY() + 1, mob.getZ(), 15, 0.3, 0.6, 0.3, 0.02);
    }

    private int livingMinions(ServerLevel level) {
        minions.removeIf(uuid -> {
            Entity e = level.getEntity(uuid);
            return e == null || !e.isAlive();
        });
        return minions.size();
    }

    // ---- ruch ----

    private boolean teleportBehind(ServerLevel level, LivingEntity target) {
        Vec3 look = Vec3.directionFromRotation(0, target.getYRot());
        for (double dist = 2.0; dist >= 1.0; dist -= 0.5) {
            if (tryTeleport(level, target.position().subtract(look.scale(dist)))) {
                setYRot(target.getYRot());
                setYHeadRot(target.getYRot());
                setYBodyRot(target.getYRot());
                return true;
            }
        }
        return false;
    }

    private boolean tryTeleport(ServerLevel level, Vec3 to) {
        for (int dy : new int[] {0, 1, -1, 2, -2}) {
            double y = Math.floor(to.y) + dy;
            BlockPos below = BlockPos.containing(to.x, y - 0.5, to.z);
            if (level.getBlockState(below).isAir()) continue;
            if (!level.noCollision(this, getBoundingBox().move(to.x - getX(), y - getY(), to.z - getZ()))) continue;
            teleportTo(to.x, y, to.z);
            getNavigation().stop();
            return true;
        }
        return false;
    }

    /** Jesli boss stoi w miejscu i nie moze dojsc do gracza, przenosi sie blisko niego. */
    private void checkStuck(ServerLevel level, LivingEntity target) {
        boolean stuck = distanceToSqr(target) > 16 && position().distanceToSqr(lastPos) < 0.25;
        stuckChecks = stuck ? stuckChecks + 1 : 0;
        lastPos = position();
        if (stuckChecks >= 4) {
            stuckChecks = 0;
            smokeBurst(level);
            if (!teleportBehind(level, target)) tryTeleport(level, target.position());
        }
    }

    // ---- faza 2 ----

    private void startPhaseTwo(ServerLevel level) {
        entityData.set(PHASE_TWO, true);
        AttributeInstance speed = getAttribute(Attributes.MOVEMENT_SPEED);
        if (speed != null) {
            speed.addOrUpdateTransientModifier(new AttributeModifier(TheZeroMod.id("phase_two"), 1.0,
                    AttributeModifier.Operation.ADD_MULTIPLIED_BASE));
        }
        bossEvent.setColor(BossEvent.BossBarColor.RED);
        waveTimer = 100;
        playSound(TheZeroMod.S_SPAWN.get(), 4.0F, 0.6F);
        level.sendParticles(ParticleTypes.EXPLOSION_EMITTER, getX(), getY() + 1.5, getZ(), 2, 0.5, 0.5, 0.5, 0);
    }

    private void tickWave(ServerLevel level) {
        if (--waveTimer > 0) {
            if (waveTimer < 20 && waveTimer % 4 == 0) ring(level, RED, position().add(0, 0.3, 0), waveTimer * 0.15);
            return;
        }
        waveTimer = 100;
        playSound(TheZeroMod.S_WAVE.get(), 3.0F, 1.0F);
        for (double r = 2; r <= 8; r += 2) ring(level, ParticleTypes.REVERSE_PORTAL, position().add(0, 0.6, 0), r);
        level.sendParticles(ParticleTypes.SONIC_BOOM, getX(), getY() + 1.5, getZ(), 1, 0, 0, 0, 0);
        for (ServerPlayer p : level.players()) {
            if (!isEnemy(p) || distanceToSqr(p) > 8 * 8) continue;
            Vec3 out = new Vec3(p.getX() - getX(), 0, p.getZ() - getZ());
            out = out.lengthSqr() < 1.0E-4 ? new Vec3(1, 0, 0) : out.normalize();
            knock(p, out.scale(1.4).add(0, 0.45, 0));
        }
    }

    // ---- pomocnicze ----

    private static boolean isEnemy(Player p) {
        return p.isAlive() && !p.isCreative() && !p.isSpectator();
    }

    private static void knock(LivingEntity e, Vec3 impulse) {
        e.setDeltaMovement(e.getDeltaMovement().add(impulse));
        e.needsSync = true;
        if (e instanceof ServerPlayer sp) sp.connection.send(new ClientboundSetEntityMotionPacket(sp));
    }

    private void particle(ServerLevel level, ParticleOptions p, double x, double y, double z) {
        level.sendParticles(p, x, y, z, 1, 0, 0, 0, 0);
    }

    private void ring(ServerLevel level, ParticleOptions p, Vec3 c, double radius) {
        for (int i = 0; i < 24; i++) {
            double a = i * Math.PI / 12;
            particle(level, p, c.x + Math.cos(a) * radius, c.y, c.z + Math.sin(a) * radius);
        }
    }

    private void smokeBurst(ServerLevel level) {
        level.sendParticles(ParticleTypes.LARGE_SMOKE, getX(), getY() + 1.5, getZ(), 30, 0.4, 1.0, 0.4, 0.03);
    }

    // ---- obrazenia, smierc, pasek bossa ----

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        if (introTicks > 0 && !source.is(DamageTypes.GENERIC_KILL)) return false;
        if (source.is(DamageTypes.IN_WALL)) return false;
        Entity attacker = source.getEntity();
        if (attacker != null && minions.contains(attacker.getUUID())) return false;
        return super.hurtServer(level, source, amount);
    }

    @Override
    public void die(DamageSource source) {
        super.die(source);
        if (level() instanceof ServerLevel level) {
            bossEvent.setProgress(0);
            for (UUID uuid : minions) {
                Entity e = level.getEntity(uuid);
                if (e != null) e.discard();
            }
            minions.clear();
        }
    }

    @Override
    protected void tickDeath() {
        deathTime++;
        if (!(level() instanceof ServerLevel level)) return;
        level.sendParticles(ParticleTypes.LARGE_SMOKE, getX(), getY() + 1.2, getZ(), 6, 0.6, 1.0, 0.6, 0.05);
        level.sendParticles(RED, getX(), getY() + 1.2, getZ(), deathTime / 3, 1.0, 1.4, 1.0, 0);
        if (deathTime >= DEATH_TICKS && !isRemoved()) {
            level.sendParticles(ParticleTypes.EXPLOSION_EMITTER, getX(), getY() + 1.5, getZ(), 3, 0.8, 0.8, 0.8, 0);
            level.broadcastEntityEvent(this, (byte) 60);
            remove(Entity.RemovalReason.KILLED);
        }
    }

    @Override
    protected int getBaseExperienceReward(ServerLevel level) {
        return 1000;
    }

    @Override
    public void startSeenByPlayer(ServerPlayer player) {
        super.startSeenByPlayer(player);
        bossEvent.addPlayer(player);
    }

    @Override
    public void stopSeenByPlayer(ServerPlayer player) {
        super.stopSeenByPlayer(player);
        bossEvent.removePlayer(player);
    }

    @Override
    public void setCustomName(@Nullable Component name) {
        super.setCustomName(name);
        bossEvent.setName(getDisplayName());
    }

    @Override
    public boolean removeWhenFarAway(double distanceSqr) {
        return false;
    }

    @Override
    public boolean canUsePortal(boolean ignorePassenger) {
        return false;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return TheZeroMod.S_AMBIENT.get();
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return TheZeroMod.S_HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return TheZeroMod.S_DEATH.get();
    }
}
