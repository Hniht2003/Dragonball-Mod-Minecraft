package hniht203.dragonball.dragonballmod.entity;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.animal.IronGolem;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

import java.util.EnumSet;
import java.util.List;

public class GokuEntity extends Monster {
    private static final EntityDataAccessor<Boolean> IS_CHARGING_KI = SynchedEntityData.defineId(GokuEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> IS_CASTING_KAME = SynchedEntityData.defineId(GokuEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> IS_CASTING_SOLAR = SynchedEntityData.defineId(GokuEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> IS_POWERED_UP = SynchedEntityData.defineId(GokuEntity.class, EntityDataSerializers.BOOLEAN);

    private static final EntityDataAccessor<Integer> KAIOKEN_LEVEL = SynchedEntityData.defineId(GokuEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> IS_CHARGING_KAIOKEN = SynchedEntityData.defineId(GokuEntity.class, EntityDataSerializers.BOOLEAN);

    private static final EntityDataAccessor<Boolean> IS_CASTING_GENKI_DAMA = SynchedEntityData.defineId(GokuEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Integer> GENKI_DAMA_TICKS = SynchedEntityData.defineId(GokuEntity.class, EntityDataSerializers.INT);

    // [CẬP NHẬT] Thanh máu Boss màu Trắng, Tên màu Trắng (Mặc định có viền đen)
    private final ServerBossEvent bossEvent = (ServerBossEvent) (new ServerBossEvent(
            Component.literal("Son Goku").withStyle(Style.EMPTY.withColor(ChatFormatting.WHITE)),
            BossEvent.BossBarColor.WHITE,
            BossEvent.BossBarOverlay.PROGRESS)).setDarkenScreen(true);

    public int combatTimer = 0;
    private int powerUpDuration = 0;

    private int kaiokenTicks = 0;
    private boolean usedKaioken10 = false;
    private boolean usedKaioken20 = false;
    public int pendingKaiokenLevel = 0;

    private int stuckCheckTimer = 0;
    private Vec3 lastPos = Vec3.ZERO;
    private int debuffTimer = 0;

    public GokuEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level);
        this.setMaxUpStep(1.2F);
        // [CẬP NHẬT] Tên trên đầu màu Trắng viền đen
        this.setCustomName(Component.literal("Son Goku").withStyle(ChatFormatting.WHITE));
        this.setCustomNameVisible(true);
        // [CẬP NHẬT] Không bao giờ bị biến mất (Despawn) khi người chơi đi xa
        this.setPersistenceRequired();
    }

    // Ghi đè hàm xóa Mob ở khoảng cách xa
    @Override
    public boolean removeWhenFarAway(double pDistanceToClosestPlayer) { return false; }

    @Override
    public boolean causeFallDamage(float pFallDistance, float pMultiplier, DamageSource pSource) { return false; }
    @Override
    protected void checkFallDamage(double pY, boolean pOnGround, BlockState pState, BlockPos pPos) { }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(IS_CHARGING_KI, false);
        this.entityData.define(IS_CASTING_KAME, false);
        this.entityData.define(IS_CASTING_SOLAR, false);
        this.entityData.define(IS_POWERED_UP, false);
        this.entityData.define(KAIOKEN_LEVEL, 0);
        this.entityData.define(IS_CHARGING_KAIOKEN, false);
        this.entityData.define(IS_CASTING_GENKI_DAMA, false);
        this.entityData.define(GENKI_DAMA_TICKS, 0);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 50000.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.4D)
                .add(Attributes.ATTACK_DAMAGE, 1000.0D)
                .add(Attributes.FOLLOW_RANGE, 100.0D)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.8D)
                .add(Attributes.ATTACK_KNOCKBACK, 4.0D)
                .add(Attributes.ARMOR, 20.0D)
                .add(Attributes.ARMOR_TOUGHNESS, 10.0D);
    }

    public float getPowerMultiplier() {
        float healthPct = this.getHealth() / this.getMaxHealth();
        float saiyanBuff = 1.0f + (1.0f - healthPct) * 2.0f;
        int level = this.entityData.get(KAIOKEN_LEVEL);
        float kaiokenMul = (level == 20) ? 20.0F : (level == 10 ? 10.0F : 1.0F);
        float superMul = this.entityData.get(IS_POWERED_UP) ? 3.0F : 1.0F;
        return kaiokenMul * superMul * saiyanBuff;
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new ChargeKiGoal(this));
        this.goalSelector.addGoal(0, new ChargeKaiokenGoal(this));
        this.goalSelector.addGoal(1, new GokuCombatGoal(this));
        this.goalSelector.addGoal(2, new WaterAvoidingRandomStrollGoal(this, 0.7D));
        this.goalSelector.addGoal(3, new RandomLookAroundGoal(this));
        this.targetSelector.addGoal(1, new NearestAttackableTargetGoal<>(this, IronGolem.class, true));
        this.targetSelector.addGoal(2, new HurtByTargetGoal(this).setAlertOthers());
    }

    @Override
    public void tick() {
        super.tick();
        this.bossEvent.setProgress(this.getHealth() / this.getMaxHealth());

        if (!this.level().isClientSide) {
            float healthPct = this.getHealth() / this.getMaxHealth();
            if (healthPct <= 0.25f && !usedKaioken20) { this.pendingKaiokenLevel = 20; this.usedKaioken20 = true; }
            else if (healthPct <= 0.50f && !usedKaioken10 && !usedKaioken20 && this.pendingKaiokenLevel == 0) { this.pendingKaiokenLevel = 10; this.usedKaioken10 = true; }

            int currentKaioken = this.entityData.get(KAIOKEN_LEVEL);
            if (currentKaioken > 0) {
                this.kaiokenTicks++;
                if (this.kaiokenTicks > (currentKaioken == 10 ? 1200 : 600)) deactivateKaioken();
            }

            // ================== BẢO VỆ THE VOID (HỐ ĐEN) ==================
            // Nếu rơi quá giới hạn The End/Overworld -> Bật lơ lửng, bay ngược lên
            if (this.getY() < this.level().getMinBuildHeight() - 10) {
                this.setNoGravity(true);
                this.setDeltaMovement(0, 1.5, 0); // Vọt lên
                if (this.tickCount % 10 == 0) {
                    this.playSound(SoundEvents.ENDERMAN_TELEPORT, 1.0F, 1.0F);
                    // Ép vị trí về bề mặt an toàn cao nhất của tọa độ hiện tại
                    BlockPos surfacePos = this.level().getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, this.blockPosition());
                    this.teleportTo(surfacePos.getX(), surfacePos.getY() + 1, surfacePos.getZ());
                }
            } else if (!this.entityData.get(IS_CASTING_GENKI_DAMA)) {
                this.setNoGravity(false);
            }

            // ================== SINH TỒN & PHÁ KHỐNG CHẾ ==================

                // [MỚI] CHỐNG BỊ CÁT/SỎI ĐÈ HOẶC KẸT TRONG TƯỜNG (SUFFOCATION)
            if (this.tickCount % 10 == 0) { // Quét kiểm tra mỗi nửa giây
                BlockPos headPos = BlockPos.containing(this.getX(), this.getEyeY(), this.getZ());
                // Nếu khối ở ngay vị trí đầu của Goku là khối đặc (Cát, sỏi, đá...)
                if (this.level().getBlockState(headPos).isSolidRender(this.level(), headPos)) {
                    // Quét tìm bề mặt an toàn cao nhất ở ngay tọa độ đó
                    BlockPos safeSurf = this.level().getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, this.blockPosition());

                    // Dịch chuyển thẳng lên trên bề mặt đó
                    this.teleportTo(safeSurf.getX(), safeSurf.getY() + 1, safeSurf.getZ());

                    // Phát tiếng nổ (kiểu gồng Ki phá cát bay ra)
                    this.playSound(SoundEvents.GENERIC_EXPLODE, 1.0F, 1.5F);
                }
            }

            if (this.getAirSupply() < this.getMaxAirSupply() / 2) {
                this.setDeltaMovement(this.getDeltaMovement().add(0, 0.2, 0));
                if (this.getAirSupply() < this.getMaxAirSupply() / 5) {
                    // Dịch chuyển thẳng lên bề mặt cao nhất của hòn đảo/đất liền
                    BlockPos safeAir = this.level().getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, this.blockPosition());
                    this.teleportTo(safeAir.getX(), safeAir.getY() + 1, safeAir.getZ());
                    this.playSound(hniht203.dragonball.dragonballmod.Dragonballmod.TELEPORT.get(), 1.0F, 1.0F);
                    this.setAirSupply(this.getMaxAirSupply());
                }
            }

            if (this.isOnFire() || !this.getActiveEffects().isEmpty()) {
                this.debuffTimer++;
                if (this.debuffTimer > 60) {
                    this.clearFire();
                    this.removeAllEffects();
                    this.playSound(SoundEvents.GENERIC_EXPLODE, 1.0F, 1.5F);
                    this.debuffTimer = 0;
                }
            } else { this.debuffTimer = 0; }

            // Phá Hố Đen / Trói chân (Hard CC) & Chống kẹt hang
            if (this.getTarget() != null) {
                boolean isCasting = this.entityData.get(IS_CASTING_GENKI_DAMA) || this.entityData.get(IS_CASTING_KAME) || this.entityData.get(IS_CASTING_SOLAR);
                if (!isCasting) {
                    this.stuckCheckTimer++;
                    if (this.stuckCheckTimer >= 40) {
                        boolean isImmobile = this.getDeltaMovement().lengthSqr() < 0.001 || this.hasEffect(MobEffects.MOVEMENT_SLOWDOWN);
                        if (isImmobile && this.position().distanceToSqr(lastPos) < 0.25) {
                            List<LivingEntity> near = this.level().getEntitiesOfClass(LivingEntity.class, this.getBoundingBox().inflate(6.0D));
                            for (LivingEntity e : near) {
                                if (e != this) e.knockback(3.0D, this.getX() - e.getX(), this.getZ() - e.getZ());
                            }
                            // Bị kẹt -> Dịch chuyển thẳng ra bề mặt thoáng nhất gần mục tiêu
                            BlockPos targetSurf = this.level().getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, this.getTarget().blockPosition());
                            this.teleportTo(targetSurf.getX() + (this.random.nextDouble() - 0.5) * 8, targetSurf.getY() + 1, targetSurf.getZ() + (this.random.nextDouble() - 0.5) * 8);
                            this.playSound(SoundEvents.GENERIC_EXPLODE, 2.0F, 1.0F);
                        }
                        this.lastPos = this.position();
                        this.stuckCheckTimer = 0;
                    }
                }
            }

            if (this.getTarget() != null && this.getTarget().isAlive()) {
                this.combatTimer++;
                if (this.entityData.get(IS_POWERED_UP)) {
                    this.powerUpDuration++;
                    if (this.powerUpDuration > 2400) resetPowerUp();
                }
            } else {
                this.combatTimer = 0;
                if (this.getHealth() < this.getMaxHealth() && this.tickCount % 20 == 0) {
                    this.heal(this.getMaxHealth() * 0.01F);
                }
            }
        } else { renderParticles(); }
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (this.entityData.get(IS_CHARGING_KI) || this.entityData.get(IS_CHARGING_KAIOKEN)) {
            return false;
        }
        if (source.is(net.minecraft.tags.DamageTypeTags.IS_EXPLOSION)) return false;
        if (source.is(net.minecraft.tags.DamageTypeTags.IS_FIRE) || source.is(net.minecraft.tags.DamageTypeTags.IS_DROWNING)) {
            amount *= 0.2F;
        }
        if (source.is(net.minecraft.tags.DamageTypeTags.BYPASSES_ARMOR)) {
            amount *= 0.1F;
        }

        boolean flag = super.hurt(source, amount);
        if (flag) { this.hurtMarked = true; }
        return flag;
    }

    @Override
    public void startSeenByPlayer(ServerPlayer player) { super.startSeenByPlayer(player); this.bossEvent.addPlayer(player); }
    @Override
    public void stopSeenByPlayer(ServerPlayer player) { super.stopSeenByPlayer(player); this.bossEvent.removePlayer(player); }

    public void activateKaioken(int level) {
        this.entityData.set(KAIOKEN_LEVEL, level);
        this.kaiokenTicks = 0;
        this.playSound(SoundEvents.GENERIC_EXPLODE, 3.0F, level == 20 ? 0.8F : 1.2F);
    }

    private void deactivateKaioken() {
        this.entityData.set(KAIOKEN_LEVEL, 0);
        this.kaiokenTicks = 0;
    }

    private void renderParticles() {
        if (this.entityData.get(IS_CHARGING_KI)) {
            for (int i = 0; i < 40; i++) {
                double angle = this.random.nextDouble() * Math.PI * 2;
                double radius = 0.5 + this.random.nextDouble() * 0.8;
                double offsetX = Math.cos(angle) * radius;
                double offsetZ = Math.sin(angle) * radius;
                double velocityY = 0.5 + this.random.nextDouble() * 0.6;
                double velocityX = offsetX * 0.15;
                double velocityZ = offsetZ * 0.15;

                this.level().addParticle(ParticleTypes.END_ROD,
                        this.getX() + offsetX, this.getY() + (this.random.nextDouble() * 0.5), this.getZ() + offsetZ,
                        velocityX, velocityY, velocityZ);

                if (i % 4 == 0) {
                    this.level().addParticle(ParticleTypes.FIREWORK,
                            this.getX() + offsetX, this.getY() + 0.5, this.getZ() + offsetZ,
                            velocityX * 1.5, velocityY * 1.2, velocityZ * 1.5);
                }
            }
            if (this.random.nextFloat() < 0.5f) {
                this.level().addParticle(ParticleTypes.FLASH, this.getX(), this.getY() + 1.0, this.getZ(), 0, 0, 0);
            }
        }

        if (this.entityData.get(IS_CHARGING_KAIOKEN)) {
            for (int i = 0; i < 15; i++) {
                double offsetX = (this.random.nextDouble() - 0.5) * 2.0;
                double offsetY = this.random.nextDouble() * 3.0;
                double offsetZ = (this.random.nextDouble() - 0.5) * 2.0;
                this.level().addParticle(new net.minecraft.core.particles.DustParticleOptions(new org.joml.Vector3f(1.0f, 0.1f, 0.1f), 2.0f),
                        this.getX() + offsetX, this.getY() + offsetY, this.getZ() + offsetZ, 0, -0.1, 0);
                if (i % 3 == 0) this.level().addParticle(ParticleTypes.FLAME, this.getX() + offsetX, this.getY() + offsetY, this.getZ() + offsetZ, 0, 0.05, 0);
            }
        }

        int kaiokenLvl = this.entityData.get(KAIOKEN_LEVEL);
        if (kaiokenLvl > 0) {
            float scale = (kaiokenLvl == 20) ? 1.5F : 1.0F;
            int count = (kaiokenLvl == 20) ? 15 : 8;
            for (int i = 0; i < count; i++) {
                double radius = 0.8 * scale;
                double angle = this.random.nextDouble() * Math.PI * 2;
                double offsetX = Math.cos(angle) * radius;
                double offsetZ = Math.sin(angle) * radius;
                double offsetY = this.random.nextDouble() * 2.2;
                this.level().addParticle(new net.minecraft.core.particles.DustParticleOptions(new org.joml.Vector3f(1.0f, 0.0f, 0.0f), 1.5f * scale),
                        this.getX() + offsetX, this.getY() + offsetY, this.getZ() + offsetZ, 0, 0.1, 0);
            }
        }

        if (this.entityData.get(IS_CASTING_GENKI_DAMA)) {
            int ticks = this.entityData.get(GENKI_DAMA_TICKS);
            double radius = Math.min(12.0, (ticks / 100.0) * 12.0);

            for (int i = 0; i < 20; i++) {
                double dx = (this.random.nextDouble() - 0.5) * 30.0;
                double dz = (this.random.nextDouble() - 0.5) * 30.0;
                this.level().addParticle(ParticleTypes.ENCHANT, this.getX() + dx, this.getY(), this.getZ() + dz, 0, 2.0, 0);
            }

            org.joml.Vector3f blueColor = new org.joml.Vector3f(0.2f, 0.8f, 1.0f);
            for (int i = 0; i < 150; i++) {
                double angle1 = this.random.nextDouble() * Math.PI * 2;
                double angle2 = this.random.nextDouble() * Math.PI * 2;
                double x = radius * Math.sin(angle1) * Math.cos(angle2);
                double y = radius * Math.sin(angle1) * Math.sin(angle2);
                double z = radius * Math.cos(angle1);

                this.level().addParticle(new net.minecraft.core.particles.DustParticleOptions(blueColor, 6.0f),
                        this.getX() + x, this.getY() + radius + 1.0 + y, this.getZ() + z, 0, 0, 0);
            }
        }

        if (this.entityData.get(IS_POWERED_UP) && kaiokenLvl == 0 && !this.entityData.get(IS_CHARGING_KAIOKEN)) {
            for (int i = 0; i < 3; i++) this.level().addParticle(ParticleTypes.END_ROD, this.getRandomX(0.8), this.getRandomY(), this.getRandomZ(0.8), 0, 0.1, 0);
        }

        if (this.entityData.get(IS_CASTING_SOLAR)) {
            for (int i = 0; i < 10; i++) this.level().addParticle(ParticleTypes.FLASH, this.getRandomX(1.0), this.getRandomY() + 1.0, this.getRandomZ(1.0), 0, 0, 0);
        }
        if (this.entityData.get(IS_CASTING_KAME)) {
            for (int i = 0; i < 5; i++) this.level().addParticle(ParticleTypes.SOUL_FIRE_FLAME, this.getX(), this.getEyeY() - 0.5, this.getZ(), 0, 0, 0);
        }
    }

    private void resetPowerUp() { this.entityData.set(IS_POWERED_UP, false); this.powerUpDuration = 0; }

    class ChargeKaiokenGoal extends Goal {
        private final GokuEntity goku;
        private int timer;

        public ChargeKaiokenGoal(GokuEntity goku) {
            this.goku = goku;
            this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }
        @Override public boolean canUse() { return goku.pendingKaiokenLevel > 0 && goku.entityData.get(KAIOKEN_LEVEL) == 0; }
        @Override public void start() { this.timer = 20; goku.entityData.set(IS_CHARGING_KAIOKEN, true); goku.getNavigation().stop(); goku.playSound(hniht203.dragonball.dragonballmod.Dragonballmod.KAIOKEN.get(), 3.0F, 1.0F); }
        @Override public void tick() { this.timer--; }
        @Override public boolean canContinueToUse() { return this.timer > 0; }
        @Override public void stop() { goku.entityData.set(IS_CHARGING_KAIOKEN, false); goku.activateKaioken(goku.pendingKaiokenLevel); goku.pendingKaiokenLevel = 0; }
    }

    class GokuCombatGoal extends Goal {
        private final GokuEntity goku;
        private int stateTicks = 0;
        // [MỚI] Thêm trạng thái METEOR_SMASH vào danh sách chiêu thức
        private enum State { IDLE, MELEE, KI_BLAST, BARRAGE, KAME, SOLAR, GENKI_DAMA, METEOR_SMASH }
        private State currentState = State.IDLE;
        private boolean isAirCombat = false;

        public GokuCombatGoal(GokuEntity goku) { this.goku = goku; this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK)); }

        @Override public boolean canUse() { return goku.getTarget() != null && goku.getTarget().isAlive(); }

        @Override
        public void stop() {
            goku.setNoGravity(false);
            if (currentState == State.GENKI_DAMA) {
                goku.entityData.set(IS_CASTING_GENKI_DAMA, false);
                goku.entityData.set(GENKI_DAMA_TICKS, 0);
            }
            currentState = State.IDLE;
        }

        @Override
        public void tick() {
            LivingEntity target = goku.getTarget();
            if (target == null) return;
            goku.getLookControl().setLookAt(target, 60.0F, 60.0F);
            double distSq = goku.distanceToSqr(target);

            if (currentState != State.GENKI_DAMA && goku.getRandom().nextFloat() < 0.12f) { performInstantTransmission(target, distSq); }

            if (currentState == State.IDLE) { chooseNextAction(distSq); }
            else { executeState(target, distSq); }
        }

        private void chooseNextAction(double distSq) {
            float chance = goku.getRandom().nextFloat();
            LivingEntity target = goku.getTarget();
            boolean isSuper = goku.entityData.get(IS_POWERED_UP) || goku.entityData.get(KAIOKEN_LEVEL) > 0;
            this.isAirCombat = goku.getRandom().nextFloat() < 0.5f || target.getY() > goku.getY() + 2;

            if (isSuper) {
                // ================= TRẠNG THÁI GỒNG KI / KAIOKEN =================
                if (chance < 0.01f) {
                    currentState = (distSq < 25.0D) ? State.SOLAR : State.MELEE; // 1% Thái Dương Hạ San
                } else if (chance < 0.11f) {
                    currentState = goku.onGround() ? State.GENKI_DAMA : State.MELEE; // 10% Genki Dama (0.01 -> 0.11)
                } else if (chance < 0.25f) {
                    currentState = State.KAME; // 14% Kamehameha (0.11 -> 0.25)
                } else if (chance < 0.35f) {
                    currentState = State.BARRAGE; // 10% Bắn Ki liên hoàn (0.25 -> 0.35)
                } else if (chance < 0.41f) {
                    currentState = State.METEOR_SMASH; // 6% Đập Búa Tạ (0.35 -> 0.41)
                } else if (chance < 0.45f) {
                    currentState = State.KI_BLAST; // 4% Bắn Ki 1 phát (0.41 -> 0.45)
                } else {
                    currentState = State.MELEE; // 55% Đánh thường (Từ 0.45 -> 1.00)
                }
            } else {
                // ================= TRẠNG THÁI BASE BÌNH THƯỜNG =================
                if (chance < 0.01f) {
                    currentState = (distSq < 25.0D) ? State.SOLAR : State.MELEE; // 1% Thái Dương Hạ San
                } else if (chance < 0.11f) {
                    currentState = State.METEOR_SMASH; // 10% Đập Búa Tạ (0.01 -> 0.11)
                } else if (chance < 0.28f) {
                    currentState = State.BARRAGE; // 17% Bắn Ki liên hoàn (0.11 -> 0.28)
                } else if (chance < 0.45f) {
                    currentState = State.KI_BLAST; // 17% Bắn Ki 1 phát (0.28 -> 0.45)
                } else {
                    currentState = State.MELEE; // 55% Đánh thường (Từ 0.45 -> 1.00)
                }
            }
            stateTicks = 0;
        }

        private void executeState(LivingEntity target, double distSq) {
            stateTicks++;

            if (isAirCombat && currentState != State.GENKI_DAMA && currentState != State.IDLE) {
                goku.setNoGravity(true);
            } else if (currentState != State.GENKI_DAMA) {
                goku.setNoGravity(false);
            }

            switch (currentState) {
                // ================== CHIÊU MỚI: ĐẬP BÚA TẠ (METEOR SMASH) ==================
                case METEOR_SMASH:
                    if (stateTicks < 20) {
                        // Giai đoạn 1: Chạy lại gần mục tiêu
                        goku.getNavigation().moveTo(target, 1.8D);
                        if (distSq <= 9.0D) { // Áp sát thành công (Khoảng cách < 3 block)
                            // ĐẤM MÓC LÊN TRỜI!
                            target.setDeltaMovement(target.getDeltaMovement().x, 1.5, target.getDeltaMovement().z); // Hất tung
                            goku.playSound(hniht203.dragonball.dragonballmod.Dragonballmod.GOKU_PUNCH.get(), 1.5F, 1.0F);
                            goku.doHurtTarget(target);
                            stateTicks = 20; // Bỏ qua chạy, nhảy thẳng sang bước tiếp theo
                        }
                    } else if (stateTicks == 30) {
                        // Giai đoạn 2: Sau nửa giây mục tiêu bay lên, Goku dịch chuyển theo
                        goku.teleportTo(target.getX(), target.getY() + 2.5, target.getZ());
                        goku.playSound(hniht203.dragonball.dragonballmod.Dragonballmod.TELEPORT.get(), 1.0F, 1.0F);
                    } else if (stateTicks == 35) {
                        // Giai đoạn 3: Đập tay xuống (Smash)
                        target.setDeltaMovement(0, -3.0, 0); // Phóng cắm đầu xuống đất cực mạnh
                        goku.playSound(hniht203.dragonball.dragonballmod.Dragonballmod.GOKU_PUNCH.get(), 2.0F, 0.5F); // Tiếng đấm trầm, lực mạnh

                        // CỘNG DỒN SÁT THƯƠNG RƠI: Ép game hiểu là mục tiêu rơi từ độ cao 40 block
                        target.fallDistance += 40.0F;

                        currentState = State.IDLE;
                    } else if (stateTicks > 50) { // Phòng hờ lỗi kẹt state
                        currentState = State.IDLE;
                    }
                    break;
                // =========================================================================

                case MELEE:
                    if (isAirCombat) {
                        Vec3 dir = new Vec3(target.getX() - goku.getX(), target.getY() + target.getEyeHeight() - goku.getY(), target.getZ() - goku.getZ());
                        if (dir.lengthSqr() > 1.0) goku.setDeltaMovement(dir.normalize().scale(0.8D));
                    } else {
                        if (stateTicks % 5 == 1) goku.getNavigation().moveTo(target, 1.6D);
                    }

                    if (distSq <= 7.0D || goku.getBoundingBox().inflate(0.5D).intersects(target.getBoundingBox())) {
                        goku.doHurtTarget(target);
                        goku.playSound(hniht203.dragonball.dragonballmod.Dragonballmod.GOKU_PUNCH.get(), 1.0F, 1.0F);
                        currentState = State.IDLE;
                    }
                    if (stateTicks > 40) currentState = State.IDLE;
                    break;

                case KI_BLAST:
                    if (isAirCombat) goku.setDeltaMovement(0, 0, 0);
                    else if (stateTicks == 1) goku.getNavigation().stop();

                    if (stateTicks == 5) { shootKi(target, false); currentState = State.IDLE; }
                    break;

                case BARRAGE:
                    if (isAirCombat) goku.setDeltaMovement(0, 0, 0);
                    else if (stateTicks == 1) goku.getNavigation().stop();

                    if (stateTicks % 2 == 0 && stateTicks <= 12) shootKi(target, true);
                    if (stateTicks > 15) currentState = State.IDLE;
                    break;

                case KAME:
                    if (stateTicks == 1) {
                        goku.getNavigation().stop();
                        goku.playSound(hniht203.dragonball.dragonballmod.Dragonballmod.KAMEHAMEHA.get(), 2.0F, 1.0F);
                    }

                    if (isAirCombat && stateTicks == 1) goku.setDeltaMovement(0, 0.8, 0);
                    if (isAirCombat && stateTicks > 5) goku.setDeltaMovement(0, -0.02, 0);

                    goku.entityData.set(IS_CASTING_KAME, true);
                    if (stateTicks == 25) { shootKame(target); goku.entityData.set(IS_CASTING_KAME, false); currentState = State.IDLE; }
                    break;

                case SOLAR:
                    if (isAirCombat) goku.setDeltaMovement(0, 0, 0);
                    else if (stateTicks == 1) goku.getNavigation().stop();

                    goku.entityData.set(IS_CASTING_SOLAR, true);
                    if (stateTicks == 20) {
                        performSolarFlare(target);
                        goku.entityData.set(IS_CASTING_SOLAR, false);
                        currentState = State.IDLE;
                    }
                    break;

                case GENKI_DAMA:
                    if (stateTicks == 1) {
                        goku.getNavigation().stop();
                        goku.entityData.set(IS_CASTING_GENKI_DAMA, true);
                        goku.entityData.set(GENKI_DAMA_TICKS, 0);
                        goku.playSound(hniht203.dragonball.dragonballmod.Dragonballmod.GENKIDAMA.get(), 3.0F, 1.0F);
                    }
                    goku.entityData.set(GENKI_DAMA_TICKS, stateTicks);

                    if (stateTicks < 30) goku.setDeltaMovement(0, 0.6, 0);
                    else if (stateTicks == 30) { goku.setDeltaMovement(0, 0, 0); goku.setNoGravity(true); }

                    if (stateTicks >= 80) {
                        shootGenkiDama(target);
                        goku.setNoGravity(false);
                        goku.entityData.set(IS_CASTING_GENKI_DAMA, false);
                        goku.entityData.set(GENKI_DAMA_TICKS, 0);
                        currentState = State.IDLE;
                    }
                    break;
                default: currentState = State.IDLE; break;
            }
        }

        private void performInstantTransmission(LivingEntity target, double distSq) {
            BlockPos targetSurf = goku.level().getHeightmapPos(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, target.blockPosition());
            double yOffset = isAirCombat ? targetSurf.getY() + 5.0D : targetSurf.getY();

            Vec3 pos;
            if (distSq > 400.0D || goku.getRandom().nextFloat() < 0.5f) {
                pos = new Vec3(targetSurf.getX() + (goku.random.nextDouble()-0.5)*4, yOffset, targetSurf.getZ() + (goku.random.nextDouble()-0.5)*4);
            } else {
                BlockPos gokuSurf = goku.level().getHeightmapPos(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, goku.blockPosition());
                double gokuYOffset = isAirCombat ? gokuSurf.getY() + 5.0D : gokuSurf.getY();
                pos = new Vec3(gokuSurf.getX() + (goku.random.nextDouble()-0.5)*30, gokuYOffset, gokuSurf.getZ() + (goku.random.nextDouble()-0.5)*30);
            }
            goku.teleportTo(pos.x, pos.y, pos.z);
            goku.playSound(hniht203.dragonball.dragonballmod.Dragonballmod.TELEPORT.get(), 1.0F, 1.0F);
        }

        private void shootKi(LivingEntity target, boolean isBarrage) {
            KiBlastEntity blast = new KiBlastEntity(goku.level(), goku);
            blast.setDamageMultiplier(goku.getPowerMultiplier());
            if (isBarrage) {
                blast.setBarrage(true);
                blast.shoot(target.getX() - goku.getX() + (goku.random.nextDouble() - 0.5) * 2.0, target.getY(0.5D) - goku.getY(0.5D) + (goku.random.nextDouble() - 0.5) * 1.5, target.getZ() - goku.getZ() + (goku.random.nextDouble() - 0.5) * 2.0, 3.5F, 0.0F);
                goku.playSound(SoundEvents.FIRECHARGE_USE, 0.8F, 1.5F);
            } else {
                blast.shoot(target.getX() - goku.getX(), target.getY(0.5D) - goku.getY(0.5D), target.getZ() - goku.getZ(), 2.5F, 0.0F);
                goku.playSound(SoundEvents.FIRECHARGE_USE, 1.0F, 1.0F);
            }
            goku.level().addFreshEntity(blast);
        }

        private void shootKame(LivingEntity target) {
            KamehamehaEntity beam = new KamehamehaEntity(goku.level(), goku);
            beam.setDamageMultiplier(goku.getPowerMultiplier());
            beam.shoot(target.getX() - goku.getX(), target.getY(0.5D) - goku.getY(0.5D), target.getZ() - goku.getZ(), 4.0F, 0.0F);
            goku.level().addFreshEntity(beam);
        }

        private void shootGenkiDama(LivingEntity target) {
            GenkiDamaEntity ball = new GenkiDamaEntity(goku.level(), goku);
            ball.setDamageMultiplier(goku.getPowerMultiplier());
            ball.setPos(goku.getX(), goku.getY() + 8.0, goku.getZ());
            ball.shoot(target.getX() - goku.getX(), target.getY() - (goku.getY() + 8.0), target.getZ() - goku.getZ(), 1.0F, 0.0F);
            goku.level().addFreshEntity(ball);
        }

        private void performSolarFlare(LivingEntity target) {
            List<LivingEntity> list = goku.level().getEntitiesOfClass(LivingEntity.class, goku.getBoundingBox().inflate(10.0D));
            for (LivingEntity e : list) {
                if (e != goku) {
                    e.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 100, 0));
                    e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 100, 2));
                }
            }
            goku.playSound(SoundEvents.BEACON_ACTIVATE, 2.0F, 2.0F);
        }
    }

    class ChargeKiGoal extends Goal {
        private final GokuEntity goku;
        private int timer;
        public ChargeKiGoal(GokuEntity goku) { this.goku = goku; this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK)); }

        @Override
        public boolean canUse() {
            if (goku.getTarget() == null || goku.entityData.get(IS_POWERED_UP)) return false;
            float healthPct = goku.getHealth() / goku.getMaxHealth();
            return goku.combatTimer > 1200 || healthPct <= 0.75f;
        }

        @Override public void start() { this.timer = 20; goku.entityData.set(IS_CHARGING_KI, true); goku.getNavigation().stop(); goku.playSound(hniht203.dragonball.dragonballmod.Dragonballmod.GOKU_AURA.get(), 2.0F, 1.0F); }
        @Override public void tick() { this.timer--; }
        @Override public boolean canContinueToUse() { return this.timer > 0; }
        @Override public void stop() { goku.entityData.set(IS_CHARGING_KI, false); goku.entityData.set(IS_POWERED_UP, true); goku.getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(300.0D); goku.playSound(SoundEvents.GENERIC_EXPLODE, 2.0F, 1.0F); }
    }
}