package hniht203.dragonball.dragonballmod.entity;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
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

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;

public class GokuEntity extends Monster implements IDragonBallCharacter {
    public static final EntityDataAccessor<Integer> FORM_LEVEL = SynchedEntityData.defineId(GokuEntity.class, EntityDataSerializers.INT);
    public static final EntityDataAccessor<Boolean> IS_AURA_RED = SynchedEntityData.defineId(GokuEntity.class, EntityDataSerializers.BOOLEAN);

    private static final EntityDataAccessor<Boolean> IS_CHARGING_KI = SynchedEntityData.defineId(GokuEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> IS_TRANSFORMING = SynchedEntityData.defineId(GokuEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> IS_CASTING_KAME = SynchedEntityData.defineId(GokuEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> IS_CASTING_SOLAR = SynchedEntityData.defineId(GokuEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> IS_CASTING_DRAGON_FIST = SynchedEntityData.defineId(GokuEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> HAS_AURA = SynchedEntityData.defineId(GokuEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Integer> KAIOKEN_LEVEL = SynchedEntityData.defineId(GokuEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> IS_CHARGING_KAIOKEN = SynchedEntityData.defineId(GokuEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> IS_CASTING_GENKI_DAMA = SynchedEntityData.defineId(GokuEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Integer> GENKI_DAMA_TICKS = SynchedEntityData.defineId(GokuEntity.class, EntityDataSerializers.INT);

    private final ServerBossEvent bossEvent = (ServerBossEvent) (new ServerBossEvent(
            Component.literal("Son Goku").withStyle(Style.EMPTY.withColor(ChatFormatting.WHITE)),
            BossEvent.BossBarColor.WHITE,
            BossEvent.BossBarOverlay.PROGRESS)).setDarkenScreen(true);

    public int combatTimer = 0;
    public int kiChargeCooldown = 0;
    public int auraDuration = 0;
    public int auraSoundTimer = 0;

    public int crashTick = 0;
    public Vec3 crashDir = Vec3.ZERO;

    private int kaiokenTicks = 0;
    public int pendingKaiokenLevel = 0;

    public boolean used75Charge = false;
    public boolean usedKaioken50 = false;
    public boolean usedKaioken25 = false;

    private int stuckCheckTimer = 0;
    private Vec3 lastPos = Vec3.ZERO;
    private int debuffTimer = 0;
    private boolean isFirstTick = true;

    public GokuEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level);
        this.setMaxUpStep(1.2F);
        this.setCustomNameVisible(false);
        this.setPersistenceRequired();
    }

    @Override
    public int getTierLevel() {
        return this.entityData.get(FORM_LEVEL);
    }

    @Override
    public int getMaxTierLevel() {
        return 5;
    }

    public void createCrater(Level level, BlockPos center, int radius) {
        if (level.isClientSide) return;
        for (int x = -radius; x <= radius; x++) {
            for (int y = -radius; y <= 2; y++) {
                for (int z = -radius; z <= radius; z++) {
                    if (x * x + y * y + z * z <= radius * radius) {
                        BlockPos p = center.offset(x, y, z);
                        BlockState state = level.getBlockState(p);
                        if (!state.isAir() && state.getFluidState().isEmpty() && state.getDestroySpeed(level, p) >= 0.0F) {
                            level.destroyBlock(p, false);
                        }
                    }
                }
            }
        }
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("FormLevel", this.entityData.get(FORM_LEVEL));
        tag.putBoolean("HasAura", this.entityData.get(HAS_AURA));
        tag.putBoolean("IsAuraRed", this.entityData.get(IS_AURA_RED));
        tag.putInt("KaiokenLevel", this.entityData.get(KAIOKEN_LEVEL));
        tag.putBoolean("Used75Charge", this.used75Charge);
        tag.putBoolean("UsedKaioken50", this.usedKaioken50);
        tag.putBoolean("UsedKaioken25", this.usedKaioken25);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);

        int savedForm = tag.getInt("FormLevel");
        if (savedForm == 0) savedForm = 1;
        this.entityData.set(FORM_LEVEL, savedForm);

        this.entityData.set(HAS_AURA, tag.getBoolean("HasAura"));
        this.entityData.set(IS_AURA_RED, tag.getBoolean("IsAuraRed"));
        this.entityData.set(KAIOKEN_LEVEL, tag.getInt("KaiokenLevel"));
        this.used75Charge = tag.getBoolean("Used75Charge");
        this.usedKaioken50 = tag.getBoolean("UsedKaioken50");
        this.usedKaioken25 = tag.getBoolean("UsedKaioken25");

        this.updateStatsByForm(this.entityData.get(FORM_LEVEL), false);

        if (tag.contains("Health", 99)) {
            this.setHealth(tag.getFloat("Health"));
        }
    }

    @Override public boolean removeWhenFarAway(double pDistanceToClosestPlayer) { return false; }
    @Override public boolean causeFallDamage(float pFallDistance, float pMultiplier, DamageSource pSource) { return false; }
    @Override protected void checkFallDamage(double pY, boolean pOnGround, BlockState pState, BlockPos pPos) { }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(FORM_LEVEL, 1);
        this.entityData.define(IS_AURA_RED, false);
        this.entityData.define(IS_CHARGING_KI, false);
        this.entityData.define(IS_TRANSFORMING, false);
        this.entityData.define(IS_CASTING_KAME, false);
        this.entityData.define(IS_CASTING_SOLAR, false);
        this.entityData.define(IS_CASTING_DRAGON_FIST, false);
        this.entityData.define(HAS_AURA, false);
        this.entityData.define(KAIOKEN_LEVEL, 0);
        this.entityData.define(IS_CHARGING_KAIOKEN, false);
        this.entityData.define(IS_CASTING_GENKI_DAMA, false);
        this.entityData.define(GENKI_DAMA_TICKS, 0);
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> pKey) {
        super.onSyncedDataUpdated(pKey);
        if (FORM_LEVEL.equals(pKey)) {
            this.updateStatsByForm(this.entityData.get(FORM_LEVEL), false);
        }
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 50.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.40D)
                .add(Attributes.ATTACK_DAMAGE, 10.0D)
                .add(Attributes.FOLLOW_RANGE, 120.0D)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.8D)
                .add(Attributes.ATTACK_KNOCKBACK, 4.0D)
                .add(Attributes.ARMOR, 10.0D)
                .add(Attributes.ARMOR_TOUGHNESS, 5.0D);
    }

    public void updateStatsByForm(int formLevel, boolean fullHeal) {
        double hp = 50.0D; double damage = 10000.0D; double speed = 0.40D; double armor = 1000.0D; double toughness = 500.0D;

        if (formLevel == 2) {
            hp = 250.0D; damage = 50000.0D; speed = 0.60D; armor = 5000.0D; toughness = 2500.0D;
        } else if (formLevel == 3) {
            hp = 500.0D; damage = 100000.0D; speed = 0.80D; armor = 10000.0D; toughness = 5000.0D;
        } else if (formLevel == 4) {
            hp = 1000.0D; damage = 400000.0D; speed = 1.10D; armor = 40000.0D; toughness = 20000.0D;
        } else if (formLevel == 5) {
            hp = 1000.0D; damage = 2000000.0D; speed = 1.50D; armor = 40000.0D; toughness = 20000.0D;
        }

        if (this.getTarget() == null || !this.getTarget().isAlive()) {
            speed = 0.40D;
        } else {
            int kaiokenLvl = this.entityData.get(KAIOKEN_LEVEL);
            if (kaiokenLvl > 0) {
                speed += (kaiokenLvl == 40 ? 0.80D : (kaiokenLvl == 30 ? 0.60D : (kaiokenLvl == 20 ? 0.45D : 0.30D)));
            }
        }

        int kaiokenLvl = this.entityData.get(KAIOKEN_LEVEL);
        if (kaiokenLvl > 0) {
            damage *= (kaiokenLvl == 40 ? 3.0D : (kaiokenLvl == 30 ? 2.5D : (kaiokenLvl == 20 ? 1.8D : 1.3D)));
            armor *= 0.5D;
        }

        this.getAttribute(Attributes.MAX_HEALTH).setBaseValue(hp);
        this.getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(damage);
        this.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(speed);
        this.getAttribute(Attributes.ARMOR).setBaseValue(armor);
        this.getAttribute(Attributes.ARMOR_TOUGHNESS).setBaseValue(toughness);

        if (fullHeal) {
            this.setHealth((float) hp);
        }
    }

    public long getHpMultiplier(int form) {
        switch(form) {
            case 1: return 1000L;
            case 2: return 10000L;
            case 3: return 10000L;
            case 4: return 20000L;
            case 5: return 100000L;
            default: return 1000L;
        }
    }

    public float getPowerMultiplier() {
        float healthPct = this.getHealth() / this.getMaxHealth();
        float saiyanBuff = 1.0f + (1.0f - healthPct) * 2.0f;
        int level = this.entityData.get(KAIOKEN_LEVEL);
        float kaiokenMul = (level == 40) ? 40.0F : (level == 30 ? 30.0F : (level == 20 ? 20.0F : (level == 10 ? 10.0F : 1.0F)));

        int form = this.entityData.get(FORM_LEVEL);
        if (form == 2) saiyanBuff *= 2.0f;
        if (form == 3) saiyanBuff *= 4.0f;
        if (form == 4) saiyanBuff *= 8.0f;
        if (form == 5) saiyanBuff *= 10.0f;

        return kaiokenMul * saiyanBuff;
    }

    @Override
    public boolean doHurtTarget(Entity target) {
        boolean flag = super.doHurtTarget(target);
        if (flag && !this.level().isClientSide) {
            if (!(target instanceof IDragonBallCharacter)) {
                if (this.random.nextFloat() < 0.05F) {
                    double dX = target.getX() - this.getX();
                    double dZ = target.getZ() - this.getZ();

                    boolean smashDown = this.random.nextBoolean();
                    Vec3 knockbackDir = new Vec3(dX, smashDown ? -0.8D : 0.5D, dZ).normalize().scale(3.0D);

                    target.setDeltaMovement(knockbackDir);

                    this.playSound(hniht203.dragonball.dragonballmod.Dragonballmod.HEAVY_PUNCH.get(), 2.0F, 1.0F);
                    this.playSound(SoundEvents.GENERIC_EXPLODE, 1.0F, 1.0F);
                    this.playSound(SoundEvents.ANVIL_PLACE, 1.0F, 1.0F);

                    if (smashDown) {
                        this.createCrater(this.level(), target.blockPosition(), 5);
                        this.level().explode(this, target.getX(), target.getY(), target.getZ(), 2.0F, Level.ExplosionInteraction.MOB);
                    }
                }
            }
        }
        return flag;
    }

    @Override
    protected net.minecraft.world.InteractionResult mobInteract(net.minecraft.world.entity.player.Player pPlayer, net.minecraft.world.InteractionHand pHand) {
        net.minecraft.world.item.ItemStack itemstack = pPlayer.getItemInHand(pHand);

        if (itemstack.is(net.minecraft.world.item.Items.BLAZE_ROD)) {
            if (!this.level().isClientSide) {
                int myTier = this.getTierLevel();

                if (myTier < this.getMaxTierLevel()) {
                    this.entityData.set(FORM_LEVEL, myTier + 1);
                    this.entityData.set(IS_TRANSFORMING, true);

                    this.updateStatsByForm(myTier + 1, false);
                    this.setHealth(this.getMaxHealth());

                    this.entityData.set(HAS_AURA, false);
                    this.used75Charge = false;
                    this.usedKaioken50 = false;
                    this.usedKaioken25 = false;
                    this.pendingKaiokenLevel = 0;

                    pPlayer.sendSystemMessage(Component.literal("§e[Dev Hack] §fĐã ép Goku lên Form " + (myTier + 1) + "!").withStyle(ChatFormatting.GREEN));
                } else {
                    pPlayer.sendSystemMessage(Component.literal("§c[Dev Hack] §fGoku đã max Form cmnr!").withStyle(ChatFormatting.RED));
                }
            }
            return net.minecraft.world.InteractionResult.sidedSuccess(this.level().isClientSide);
        }
        return super.mobInteract(pPlayer, pHand);
    }

    // ==========================================================
    // [CẬP NHẬT KI SENSE] CẤP QUYỀN XUYÊN TƯỜNG (mustSee = false)
    // ==========================================================
    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new ChargeKiGoal(this));
        this.goalSelector.addGoal(0, new ChargeKaiokenGoal(this));
        this.goalSelector.addGoal(1, new GokuCombatGoal(this));
        this.goalSelector.addGoal(2, new WaterAvoidingRandomStrollGoal(this, 0.7D));
        this.goalSelector.addGoal(3, new RandomLookAroundGoal(this));

        // Đổi true thành false: Cảm nhận Ki, mất tầm nhìn (rớt xuống hố/chui vô hang) vẫn dí theo tới cùng!
        this.targetSelector.addGoal(1, new NearestAttackableTargetGoal<>(this, GokuEntity.class, false));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, IronGolem.class, false));
        this.targetSelector.addGoal(3, new HurtByTargetGoal(this).setAlertOthers());
    }

    @Override
    public void tick() {
        if (this.isFirstTick) {
            this.updateStatsByForm(this.entityData.get(FORM_LEVEL), false);
            if (this.getHealth() > this.getMaxHealth() || this.getHealth() <= 1.0f) {
                this.setHealth(this.getMaxHealth());
            }
            this.isFirstTick = false;
        }

        super.tick();

        if (this.crashTick > 0 && !this.level().isClientSide) {
            this.crashTick--;

            this.setDeltaMovement(this.crashDir);

            int minX = (int) Math.floor(this.getX() - 1.5);
            int maxX = (int) Math.floor(this.getX() + 1.5);
            int minY = (int) Math.floor(this.getY());
            int maxY = (int) Math.floor(this.getY() + 2.5);
            int minZ = (int) Math.floor(this.getZ() - 1.5);
            int maxZ = (int) Math.floor(this.getZ() + 1.5);

            for (int x = minX; x <= maxX; x++) {
                for (int y = minY; y <= maxY; y++) {
                    for (int z = minZ; z <= maxZ; z++) {
                        BlockPos p = BlockPos.containing(x, y, z);
                        BlockState state = this.level().getBlockState(p);

                        if (!state.isAir() && state.getFluidState().isEmpty() && state.getDestroySpeed(this.level(), p) >= 0.0F) {
                            this.level().destroyBlock(p, false);
                        }
                    }
                }
            }

            if (this.tickCount % 3 == 0) {
                this.playSound(SoundEvents.GENERIC_EXPLODE, 2.0F, 1.0F);
                ((ServerLevel)this.level()).sendParticles(ParticleTypes.EXPLOSION, this.getX(), this.getY() + 1.0, this.getZ(), 3, 1.0, 1.0, 1.0, 0.1);
            }

            if (this.crashTick == 0 && this.crashDir.y < 0) {
                this.createCrater(this.level(), this.blockPosition(), 5);
                this.level().explode(this, this.getX(), this.getY(), this.getZ(), 2.0F, Level.ExplosionInteraction.MOB);
            }
        }

        if (!this.level().isClientSide) {
            int form = this.entityData.get(FORM_LEVEL);
            long multiplier = getHpMultiplier(form);

            long currentHpDisplay = (long) Math.ceil(this.getHealth()) * multiplier;
            long maxHpDisplay = (long) this.getMaxHealth() * multiplier;
            String hpText = String.format(" - %,d / %,d HP", currentHpDisplay, maxHpDisplay);

            if (form == 5) {
                this.bossEvent.setName(Component.literal("Super Saiyan 4 Goku" + hpText).withStyle(ChatFormatting.DARK_RED));
                this.bossEvent.setColor(BossEvent.BossBarColor.RED);
            } else if (form == 4) {
                this.bossEvent.setName(Component.literal("Super Saiyan 3 Goku" + hpText).withStyle(ChatFormatting.GOLD));
                this.bossEvent.setColor(BossEvent.BossBarColor.YELLOW);
            } else if (form == 3) {
                this.bossEvent.setName(Component.literal("Super Saiyan 2 Goku" + hpText).withStyle(ChatFormatting.YELLOW));
                this.bossEvent.setColor(BossEvent.BossBarColor.WHITE);
            } else if (form == 2) {
                this.bossEvent.setName(Component.literal("Super Saiyan Goku" + hpText).withStyle(ChatFormatting.GOLD));
                this.bossEvent.setColor(BossEvent.BossBarColor.YELLOW);
            } else {
                this.bossEvent.setName(Component.literal("Son Goku" + hpText).withStyle(ChatFormatting.WHITE));
                this.bossEvent.setColor(BossEvent.BossBarColor.WHITE);
            }
            this.bossEvent.setProgress(this.getHealth() / this.getMaxHealth());

            if (form >= 2 && (this.entityData.get(HAS_AURA) || this.entityData.get(IS_CHARGING_KI))) {
                if (this.auraSoundTimer <= 0) {
                    if (form == 2) {
                        this.playSound(hniht203.dragonball.dragonballmod.Dragonballmod.SSJ1_REPEAT.get(), 1.0F, 1.0F);
                    } else if (form == 3 || form == 4) {
                        this.playSound(hniht203.dragonball.dragonballmod.Dragonballmod.SSJ2_REPEAT.get(), 1.0F, 1.0F);
                    } else if (form == 5) {
                        this.playSound(hniht203.dragonball.dragonballmod.Dragonballmod.SSJ1_REPEAT.get(), 1.0F, 1.0F);
                    }
                    this.auraSoundTimer = 40;
                }
                this.auraSoundTimer--;
            } else {
                this.auraSoundTimer = 0;
            }

            float healthPct = this.getHealth() / this.getMaxHealth();
            int currentKaioken = this.entityData.get(KAIOKEN_LEVEL);

            if (!this.entityData.get(IS_TRANSFORMING)) {
                if (form >= 3) {
                    if (healthPct <= 0.25f && !this.usedKaioken25) {
                        this.pendingKaiokenLevel = 40;
                        this.usedKaioken25 = true;
                    } else if (healthPct <= 0.50f && !this.usedKaioken50 && this.pendingKaiokenLevel == 0) {
                        this.pendingKaiokenLevel = 30;
                        this.usedKaioken50 = true;
                    }
                } else if (form == 2) {
                    if (healthPct <= 0.25f && !this.usedKaioken25) {
                        this.pendingKaiokenLevel = 30;
                        this.usedKaioken25 = true;
                    } else if (healthPct <= 0.50f && !this.usedKaioken50 && this.pendingKaiokenLevel == 0) {
                        this.pendingKaiokenLevel = 20;
                        this.usedKaioken50 = true;
                    }
                } else {
                    if (healthPct <= 0.25f && !this.usedKaioken25) {
                        this.pendingKaiokenLevel = 20;
                        this.usedKaioken25 = true;
                    } else if (healthPct <= 0.50f && !this.usedKaioken50 && this.pendingKaiokenLevel == 0) {
                        this.pendingKaiokenLevel = 10;
                        this.usedKaioken50 = true;
                    }
                }
            }

            if (this.kiChargeCooldown > 0) this.kiChargeCooldown--;

            if (this.entityData.get(HAS_AURA)) {
                this.auraDuration++;
                if (this.auraDuration > 1200) {
                    this.entityData.set(HAS_AURA, false);
                    this.auraDuration = 0;
                }
            }

            if (currentKaioken > 0) {
                this.kaiokenTicks++;
                int maxTicks = (currentKaioken == 10) ? 1200 : ((currentKaioken == 20) ? 1000 : 800);
                if (this.kaiokenTicks > maxTicks) deactivateKaioken();
            }

            if (form >= 2) {
                this.setAirSupply(this.getMaxAirSupply());
                if (this.horizontalCollision || this.isInWater()) {
                    this.setDeltaMovement(this.getDeltaMovement().add(0, 0.3, 0));
                }
            }

            if (this.getTarget() != null && this.getTarget().isAlive()) {
                this.combatTimer++;
                if (this.tickCount % 20 == 0) {
                    this.updateStatsByForm(this.entityData.get(FORM_LEVEL), false);
                }
            } else {
                this.combatTimer = 0;
                if (this.getHealth() < this.getMaxHealth() && this.tickCount % 20 == 0) {
                    this.heal(this.getMaxHealth() * 0.01F);
                }
                if (this.tickCount % 20 == 0) {
                    this.updateStatsByForm(this.entityData.get(FORM_LEVEL), false);
                }
            }

            // ==========================================================
            // [CẬP NHẬT] GOKU GHÉT BỊ KẸT: PHÁ NÚI CHỨ KHÔNG BỎ CHẠY LÊN TRỜI
            // ==========================================================
            if (this.crashTick <= 0) {
                if (this.getY() < this.level().getMinBuildHeight() - 10) {
                    this.setNoGravity(true);
                    this.setDeltaMovement(this.getDeltaMovement().multiply(0.8, 0, 0.8).add(0, 0.1, 0));
                    if (this.tickCount % 20 == 0) {
                        BlockPos surfacePos = this.level().getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, this.blockPosition());
                        if (surfacePos.getY() > this.level().getMinBuildHeight()) {
                            this.teleportTo(surfacePos.getX(), surfacePos.getY() + 1, surfacePos.getZ());
                            this.playSound(SoundEvents.ENDERMAN_TELEPORT, 1.0F, 1.0F);
                        }
                    }
                } else if (!this.entityData.get(IS_CASTING_GENKI_DAMA) && !this.entityData.get(IS_CHARGING_KI) && !this.entityData.get(IS_CHARGING_KAIOKEN) && !this.entityData.get(IS_CASTING_DRAGON_FIST)) {
                    this.setNoGravity(false);
                }

                if (this.tickCount % 10 == 0) {
                    BlockPos headPos = BlockPos.containing(this.getX(), this.getEyeY(), this.getZ());
                    if (this.level().getBlockState(headPos).isSolidRender(this.level(), headPos)) {
                        // Kẹt đầu thì hủy diệt luôn đất đá đè mình, không dịch chuyển lên mặt đất nữa
                        this.level().destroyBlock(headPos, false);
                        this.level().destroyBlock(headPos.above(), false);
                        this.level().destroyBlock(headPos.below(), false);
                        this.playSound(SoundEvents.GENERIC_EXPLODE, 1.0F, 1.5F);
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

                if (this.getTarget() != null) {
                    boolean isCasting = this.entityData.get(IS_CASTING_GENKI_DAMA) || this.entityData.get(IS_CASTING_KAME) || this.entityData.get(IS_CASTING_SOLAR) || this.entityData.get(IS_CASTING_DRAGON_FIST);
                    if (!isCasting && !this.entityData.get(IS_TRANSFORMING) && !this.entityData.get(IS_CHARGING_KI)) {
                        this.stuckCheckTimer++;
                        if (this.stuckCheckTimer >= 40) {
                            boolean isImmobile = this.getDeltaMovement().lengthSqr() < 0.001 || this.hasEffect(MobEffects.MOVEMENT_SLOWDOWN);
                            if (isImmobile && this.position().distanceToSqr(lastPos) < 0.25) {
                                List<LivingEntity> near = this.level().getEntitiesOfClass(LivingEntity.class, this.getBoundingBox().inflate(6.0D));
                                for (LivingEntity e : near) {
                                    if (e != this) e.knockback(3.0D, this.getX() - e.getX(), this.getZ() - e.getZ());
                                }
                                LivingEntity target = this.getTarget();
                                this.teleportTo(target.getX() + (this.random.nextDouble() - 0.5) * 8, target.getY() + 1, target.getZ() + (this.random.nextDouble() - 0.5) * 8);
                                this.playSound(SoundEvents.GENERIC_EXPLODE, 2.0F, 1.0F);
                            }
                            this.lastPos = this.position();
                            this.stuckCheckTimer = 0;
                        }
                    }
                }
            }
        } else { renderParticles(); }
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (this.entityData.get(IS_TRANSFORMING)) {
            return false;
        }

        if (this.entityData.get(IS_CHARGING_KI) || this.entityData.get(IS_CHARGING_KAIOKEN) || this.entityData.get(IS_CASTING_DRAGON_FIST)) {
            return false;
        }
        if (source.is(net.minecraft.tags.DamageTypeTags.IS_EXPLOSION)) return false;

        if (source.is(net.minecraft.tags.DamageTypeTags.IS_FIRE) || source.is(net.minecraft.tags.DamageTypeTags.IS_DROWNING)) {
            amount *= 0.2F;
        }
        if (source.is(net.minecraft.tags.DamageTypeTags.BYPASSES_ARMOR)) {
            amount *= 0.5F;
        }

        int myTier = this.getTierLevel();

        if (source.getEntity() instanceof IDragonBallCharacter) {
            IDragonBallCharacter attacker = (IDragonBallCharacter) source.getEntity();
            int attackerTier = attacker.getTierLevel();
            int diff = attackerTier - myTier;

            float exactDamage = 0;

            if (diff == 1) {
                exactDamage = this.getMaxHealth() * 0.05F;
            } else if (diff == 2) {
                exactDamage = this.getMaxHealth() * 0.067F;
            } else if (diff == 3) {
                exactDamage = this.getMaxHealth() * 0.10F;
            } else if (diff == 4) {
                exactDamage = this.getMaxHealth() * 0.125F;
            } else if (diff >= 5) {
                exactDamage = this.getMaxHealth() * 0.20F;
            } else if (diff == 0) {
                exactDamage = this.getMaxHealth() * 0.02F;
            } else if (diff == -1) {
                exactDamage = this.getMaxHealth() * 0.0125F;
            } else if (diff == -2) {
                exactDamage = this.getMaxHealth() * 0.0133F;
            } else if (diff == -3) {
                exactDamage = this.getMaxHealth() * 0.015F;
            } else if (diff == -4) {
                exactDamage = this.getMaxHealth() * 0.0125F;
            } else {
                if (!this.level().isClientSide) {
                    this.playSound(SoundEvents.ANVIL_PLACE, 1.0F, 1.0F);
                    LivingEntity atkEntity = (LivingEntity) source.getEntity();
                    atkEntity.knockback(1.5D, this.getX() - atkEntity.getX(), this.getZ() - atkEntity.getZ());
                }
                return false;
            }

            amount = exactDamage;

            if (!this.level().isClientSide) {
                float crashChance = 0.0F;

                if (diff >= 5) crashChance = 0.80F;
                else if (diff == 4) crashChance = 0.50F;
                else if (diff == 3) crashChance = 0.30F;
                else if (diff == 2) crashChance = 0.15F;
                else if (diff == 1) crashChance = 0.10F;
                else if (diff == 0) crashChance = 0.05F;

                if (crashChance > 0.0F && this.random.nextFloat() < crashChance) {
                    Entity attackerEntity = source.getEntity();

                    double dX = this.getX() - attackerEntity.getX();
                    double dZ = this.getZ() - attackerEntity.getZ();

                    Vec3 knockbackDir;
                    if (this.random.nextBoolean()) {
                        knockbackDir = new Vec3(dX, 0.5D, dZ).normalize().scale(3.0D);
                    } else {
                        knockbackDir = new Vec3(dX, -0.8D, dZ).normalize().scale(3.0D);
                    }

                    this.crashTick = 12;
                    this.crashDir = knockbackDir;

                    this.playSound(hniht203.dragonball.dragonballmod.Dragonballmod.HEAVY_PUNCH.get(), 2.0F, 1.0F);
                    this.playSound(SoundEvents.GENERIC_EXPLODE, 1.0F, 1.0F);
                    this.playSound(SoundEvents.ANVIL_PLACE, 1.0F, 1.0F);
                } else {
                    Entity attackerEntity = source.getEntity();
                    this.knockback(1.0D, attackerEntity.getX() - this.getX(), attackerEntity.getZ() - this.getZ());
                }
            }

        } else {
            amount *= 0.01F;
            float maxBossDmg = this.getMaxHealth() * 0.01F;
            if (amount > maxBossDmg) amount = maxBossDmg;
        }

        if (myTier < this.getMaxTierLevel() && this.getHealth() - amount <= 0) {
            if (!this.level().isClientSide) {
                this.entityData.set(FORM_LEVEL, myTier + 1);
                this.entityData.set(IS_TRANSFORMING, true);

                this.entityData.set(IS_CASTING_KAME, false);
                this.entityData.set(IS_CASTING_GENKI_DAMA, false);
                this.entityData.set(IS_CASTING_SOLAR, false);
                this.entityData.set(IS_CASTING_DRAGON_FIST, false);
                this.entityData.set(GENKI_DAMA_TICKS, 0);

                this.updateStatsByForm(myTier + 1, false);
                this.setHealth(this.getMaxHealth());

                this.entityData.set(HAS_AURA, false);
                this.used75Charge = false;
                this.usedKaioken50 = false;
                this.usedKaioken25 = false;
                this.pendingKaiokenLevel = 0;
            }
            return false;
        }

        boolean flag = super.hurt(source, amount);
        if (flag) { this.hurtMarked = true; }
        return flag;
    }

    @Override public void startSeenByPlayer(ServerPlayer player) { super.startSeenByPlayer(player); this.bossEvent.addPlayer(player); }
    @Override public void stopSeenByPlayer(ServerPlayer player) { super.stopSeenByPlayer(player); this.bossEvent.removePlayer(player); }

    public void activateKaioken(int level) {
        this.entityData.set(KAIOKEN_LEVEL, level);
        this.kaiokenTicks = 0;
        this.updateStatsByForm(this.entityData.get(FORM_LEVEL), false);
        this.playSound(SoundEvents.GENERIC_EXPLODE, 3.0F, level >= 20 ? 0.8F : 1.2F);
    }

    private void deactivateKaioken() {
        this.entityData.set(KAIOKEN_LEVEL, 0);
        this.kaiokenTicks = 0;
        this.updateStatsByForm(this.entityData.get(FORM_LEVEL), false);
    }

    private void renderParticles() {
        int form = this.entityData.get(FORM_LEVEL);
        boolean isSSJ1 = form == 2;
        boolean isSSJ2 = form == 3;
        boolean isSSJ3 = form == 4;
        boolean isSSJ4 = form == 5;
        int kaiokenLvl = this.entityData.get(KAIOKEN_LEVEL);

        if (isSSJ2 || isSSJ3) {
            float lightningChance = isSSJ3 ? 1.0f : 0.8f;
            if (this.random.nextFloat() < lightningChance) {
                int sparkCount = this.random.nextInt(isSSJ3 ? 8 : 5) + 3;
                for (int s = 0; s < sparkCount; s++) {
                    this.level().addParticle(ParticleTypes.ELECTRIC_SPARK,
                            this.getRandomX(isSSJ3 ? 1.6 : 1.3), this.getRandomY() + 0.5, this.getRandomZ(isSSJ3 ? 1.6 : 1.3), 0, 0, 0);
                }
            }
        }

        if (this.entityData.get(IS_CASTING_DRAGON_FIST)) {
            double time = this.tickCount * 0.8;
            for (int j = 0; j < 2; j++) {
                double offsetAngle = j * Math.PI;
                double radius = 1.0 + (this.tickCount % 30) * 0.05;
                double x = Math.cos(time + offsetAngle) * radius;
                double z = Math.sin(time + offsetAngle) * radius;
                double y = (this.tickCount % 30) * 0.1;

                this.level().addParticle(new net.minecraft.core.particles.DustParticleOptions(new org.joml.Vector3f(1.0f, 0.8f, 0.0f), 2.5f),
                        this.getX() + x, this.getY() + y, this.getZ() + z, 0, 0.2, 0);
            }
            this.level().addParticle(ParticleTypes.END_ROD, this.getRandomX(1.5), this.getRandomY(), this.getRandomZ(1.5), 0, 0.3, 0);
            this.level().addParticle(ParticleTypes.FLAME, this.getRandomX(1.0), this.getRandomY(), this.getRandomZ(1.0), 0, 0.1, 0);
        }

        if (this.entityData.get(IS_CHARGING_KI)) {
            for (int i = 0; i < 40; i++) {
                double angle = this.random.nextDouble() * Math.PI * 2;
                double radius = 0.5 + this.random.nextDouble() * 0.8;
                double offsetX = Math.cos(angle) * radius;
                double offsetZ = Math.sin(angle) * radius;

                if (isSSJ1 || isSSJ2 || isSSJ3 || isSSJ4) {
                    double maxChargeHeight = (isSSJ3 || isSSJ4) ? 8.5 : (isSSJ2 ? 6.5 : 3.5);
                    double heightOffset = this.random.nextDouble() * maxChargeHeight;

                    org.joml.Vector3f colorCharge;
                    if (isSSJ4) {
                        boolean isRedAura = this.entityData.get(IS_AURA_RED);
                        colorCharge = isRedAura ? new org.joml.Vector3f(0.7f, 0.0f, 0.05f) : new org.joml.Vector3f(1.0f, 0.5f, 0.0f);
                    } else {
                        colorCharge = new org.joml.Vector3f(1.0f, 0.95f, 0.1f);
                    }

                    if (isSSJ4 && this.entityData.get(IS_AURA_RED) && this.random.nextFloat() < 0.2f) {
                        this.level().addParticle(new net.minecraft.core.particles.DustParticleOptions(new org.joml.Vector3f(0.1f, 0.1f, 0.1f), 2.5f),
                                this.getX() + offsetX, this.getY() + 0.2 + heightOffset, this.getZ() + offsetZ, 0, 0, 0);
                    } else {
                        this.level().addParticle(new net.minecraft.core.particles.DustParticleOptions(colorCharge, 2.5f),
                                this.getX() + offsetX, this.getY() + 0.2 + heightOffset, this.getZ() + offsetZ, 0, 0, 0);
                    }
                } else {
                    double heightOffset = this.random.nextDouble() * 3.5;
                    this.level().addParticle(ParticleTypes.END_ROD, this.getX() + offsetX, this.getY() + 0.2 + heightOffset, this.getZ() + offsetZ, 0, 0, 0);
                }
            }
        }

        if (this.entityData.get(HAS_AURA) && !this.entityData.get(IS_CHARGING_KI) && !this.entityData.get(IS_CHARGING_KAIOKEN) && !this.entityData.get(IS_CASTING_DRAGON_FIST)) {
            if (isSSJ1 || isSSJ2 || isSSJ3 || isSSJ4) {
                double auraRadius = (isSSJ3 || isSSJ4) ? 0.9 : (isSSJ2 ? 0.7 : 0.6);
                for (int i = 0; i < 8; i++) {
                    double angle = this.random.nextDouble() * Math.PI * 2;
                    double radius = 0.5 + this.random.nextDouble() * auraRadius;
                    double offsetX = Math.cos(angle) * radius;
                    double offsetZ = Math.sin(angle) * radius;
                    double bodyHeight = this.random.nextDouble() * 2.8;

                    org.joml.Vector3f colorAura;
                    if (isSSJ4) {
                        boolean isRedAura = this.entityData.get(IS_AURA_RED);
                        colorAura = isRedAura ? new org.joml.Vector3f(0.7f, 0.0f, 0.05f) : new org.joml.Vector3f(1.0f, 0.5f, 0.0f);
                    } else {
                        colorAura = new org.joml.Vector3f(1.0f, 0.95f, 0.0f);
                    }

                    if (isSSJ4 && this.entityData.get(IS_AURA_RED) && this.random.nextFloat() < 0.2f) {
                        this.level().addParticle(new net.minecraft.core.particles.DustParticleOptions(new org.joml.Vector3f(0.1f, 0.1f, 0.1f), 1.8f),
                                this.getX() + offsetX, this.getY() + 0.2 + bodyHeight, this.getZ() + offsetZ, 0, 0, 0);
                    } else {
                        this.level().addParticle(new net.minecraft.core.particles.DustParticleOptions(colorAura, 1.8f),
                                this.getX() + offsetX, this.getY() + 0.2 + bodyHeight, this.getZ() + offsetZ, 0, 0, 0);
                    }
                }

                if (isSSJ1 && this.random.nextFloat() < 0.1f) {
                    this.level().addParticle(ParticleTypes.ELECTRIC_SPARK, this.getRandomX(1.0), this.getRandomY(), this.getRandomZ(1.0), 0, 0, 0);
                }

            } else {
                for (int i = 0; i < 4; i++) {
                    double angle = this.random.nextDouble() * Math.PI * 2;
                    double radius = 0.5 + this.random.nextDouble() * 0.5;
                    double offsetX = Math.cos(angle) * radius;
                    double offsetZ = Math.sin(angle) * radius;
                    double velocityY = 0.2 + this.random.nextDouble() * 0.5;
                    this.level().addParticle(ParticleTypes.END_ROD, this.getX() + offsetX, this.getY() + 0.2, this.getZ() + offsetZ, 0, velocityY, 0);
                }
            }
        }

        if (kaiokenLvl > 0 && !this.entityData.get(IS_CHARGING_KI) && !this.entityData.get(IS_CHARGING_KAIOKEN) && !this.entityData.get(IS_CASTING_DRAGON_FIST)) {
            float scale = (kaiokenLvl >= 20) ? 1.8F : 1.2F;
            int count = (kaiokenLvl >= 20) ? 15 : 8;
            for (int i = 0; i < count; i++) {
                double r = 1.0 * scale;
                double a = this.random.nextDouble() * Math.PI * 2;
                double ax = Math.cos(a) * r;
                double az = Math.sin(a) * r;
                double ay = this.random.nextDouble() * 2.5;
                this.level().addParticle(new net.minecraft.core.particles.DustParticleOptions(new org.joml.Vector3f(1.0f, 0.0f, 0.0f), 2.0f * scale),
                        this.getX() + ax, this.getY() + ay, this.getZ() + az, 0, 0.15, 0);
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

        if (this.entityData.get(IS_CASTING_SOLAR)) {
            for (int i = 0; i < 10; i++) this.level().addParticle(ParticleTypes.FLASH, this.getRandomX(1.0), this.getRandomY() + 1.0, this.getRandomZ(1.0), 0, 0, 0);
        }
        if (this.entityData.get(IS_CASTING_KAME)) {
            for (int i = 0; i < 5; i++) this.level().addParticle(ParticleTypes.SOUL_FIRE_FLAME, this.getX(), this.getEyeY() - 0.5, this.getZ(), 0, 0, 0);
        }
    }

    class ChargeKaiokenGoal extends Goal {
        private final GokuEntity goku;
        private int timer;

        public ChargeKaiokenGoal(GokuEntity goku) { this.goku = goku; this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK)); }

        @Override
        public boolean canUse() {
            boolean isCasting = goku.entityData.get(IS_CASTING_KAME) ||
                    goku.entityData.get(IS_CASTING_GENKI_DAMA) ||
                    goku.entityData.get(IS_CASTING_SOLAR) ||
                    goku.entityData.get(IS_CASTING_DRAGON_FIST);
            if (isCasting) return false;

            return goku.pendingKaiokenLevel > 0 && goku.entityData.get(KAIOKEN_LEVEL) < goku.pendingKaiokenLevel;
        }

        @Override
        public void start() {
            this.timer = 20;
            goku.entityData.set(IS_CHARGING_KAIOKEN, true);
            goku.getNavigation().stop();
            goku.playSound(hniht203.dragonball.dragonballmod.Dragonballmod.KAIOKEN.get(), 10.0F, 1.0F);
        }

        @Override public void tick() {
            this.timer--;
            goku.setDeltaMovement(0, 0, 0);
            goku.setNoGravity(true);
        }

        @Override public boolean canContinueToUse() { return this.timer > 0; }

        @Override
        public void stop() {
            goku.entityData.set(IS_CHARGING_KAIOKEN, false);
            goku.activateKaioken(goku.pendingKaiokenLevel);
            goku.pendingKaiokenLevel = 0;
            goku.heal(goku.getMaxHealth() * 0.05F);
        }
    }

    class GokuCombatGoal extends Goal {
        private final GokuEntity goku;
        private int stateTicks = 0;
        private int comboTicks = 0;

        private enum State { IDLE, MELEE, KI_BLAST, BARRAGE, KAME, SOLAR, GENKI_DAMA, METEOR_SMASH, DRAGON_FIST }
        private State currentState = State.IDLE;

        private boolean isAirCombat = false;
        private boolean isHighAltitudeAttack = false;

        public GokuCombatGoal(GokuEntity goku) { this.goku = goku; this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK)); }

        @Override
        public boolean canUse() {
            if (goku.getEntityData().get(GokuEntity.IS_TRANSFORMING) || goku.getEntityData().get(GokuEntity.IS_CHARGING_KI)) {
                return false;
            }
            return goku.getTarget() != null && goku.getTarget().isAlive();
        }

        @Override
        public boolean canContinueToUse() {
            if (goku.getEntityData().get(GokuEntity.IS_TRANSFORMING) || goku.getEntityData().get(GokuEntity.IS_CHARGING_KI)) {
                return false;
            }
            return super.canContinueToUse();
        }

        @Override
        public void stop() {
            goku.setNoGravity(false);
            if (currentState == State.GENKI_DAMA) {
                goku.entityData.set(IS_CASTING_GENKI_DAMA, false);
                goku.entityData.set(GENKI_DAMA_TICKS, 0);
            }
            goku.entityData.set(IS_CASTING_DRAGON_FIST, false);
            goku.entityData.set(IS_CASTING_KAME, false);
            goku.entityData.set(IS_CASTING_SOLAR, false);
            currentState = State.IDLE;
        }

        @Override
        public void tick() {
            LivingEntity target = goku.getTarget();
            if (target == null) return;
            goku.getLookControl().setLookAt(target, 60.0F, 60.0F);
            double distSq = goku.distanceToSqr(target);

            int form = goku.entityData.get(FORM_LEVEL);
            float tpChance = form >= 2 ? 0.20f : 0.12f;
            if (currentState != State.GENKI_DAMA && currentState != State.DRAGON_FIST && !isHighAltitudeAttack && goku.getRandom().nextFloat() < tpChance) {
                performInstantTransmission(target, distSq);
            }

            if (currentState == State.IDLE) { chooseNextAction(distSq); }
            else { executeState(target, distSq); }
        }

        private void chooseNextAction(double distSq) {
            float chance = goku.getRandom().nextFloat();
            LivingEntity target = goku.getTarget();
            int form = goku.entityData.get(FORM_LEVEL);
            boolean isSuper = form >= 2 || goku.entityData.get(KAIOKEN_LEVEL) > 0;
            this.isAirCombat = goku.getRandom().nextFloat() < 0.5f || target.getY() > goku.getY() + 2;
            this.isHighAltitudeAttack = false;

            if (isSuper) {
                if (chance < 0.01f) { currentState = (distSq < 25.0D) ? State.SOLAR : State.MELEE; }
                else if (form >= 4 && chance < 0.05f) { currentState = State.DRAGON_FIST; }
                else if (chance < 0.10f) { currentState = goku.onGround() ? State.GENKI_DAMA : State.MELEE; }
                else if (chance < 0.20f) { currentState = State.KAME; }
                else if (chance < 0.40f) { currentState = State.BARRAGE; }
                else if (chance < 0.50f) { currentState = State.METEOR_SMASH; }
                else if (chance < 0.70f) { currentState = State.KI_BLAST; }
                else { currentState = State.MELEE; }
            } else {
                if (chance < 0.01f) { currentState = (distSq < 25.0D) ? State.SOLAR : State.MELEE; }
                else if (chance < 0.05f) { currentState = goku.onGround() ? State.GENKI_DAMA : State.MELEE; }
                else if (chance < 0.15f) { currentState = State.METEOR_SMASH; }
                else if (chance < 0.25f) { currentState = State.KAME; }
                else if (chance < 0.45f) { currentState = State.BARRAGE; }
                else if (chance < 0.65f) { currentState = State.KI_BLAST; }
                else { currentState = State.MELEE; }
            }

            if ((currentState == State.KAME || currentState == State.BARRAGE || currentState == State.KI_BLAST)
                    && goku.getRandom().nextFloat() < 0.30f) {
                this.isHighAltitudeAttack = true;
                this.isAirCombat = true;
            }

            stateTicks = 0;
            comboTicks = 0;
        }

        private void teleportHigh(LivingEntity target) {
            double radius = 5.0 + goku.getRandom().nextDouble() * 15.0;
            double angle = goku.getRandom().nextDouble() * Math.PI * 2;
            double dx = target.getX() + Math.cos(angle) * radius;
            double dz = target.getZ() + Math.sin(angle) * radius;
            double dy = target.getY() + 15.0 + goku.getRandom().nextDouble() * 10.0;

            goku.teleportTo(dx, dy, dz);
            goku.playSound(hniht203.dragonball.dragonballmod.Dragonballmod.TELEPORT.get(), 1.0F, 1.0F);
        }

        private void executeState(LivingEntity target, double distSq) {
            stateTicks++;

            if (isAirCombat && currentState != State.GENKI_DAMA && currentState != State.DRAGON_FIST && currentState != State.IDLE) {
                goku.setNoGravity(true);
            } else if (currentState != State.GENKI_DAMA && currentState != State.DRAGON_FIST) {
                goku.setNoGravity(false);
            }

            switch (currentState) {
                case DRAGON_FIST:
                    if (stateTicks == 1) {
                        goku.getNavigation().stop();
                        goku.entityData.set(IS_CASTING_DRAGON_FIST, true);
                        goku.playSound(SoundEvents.ENDER_DRAGON_GROWL, 15.0F, 1.2F);
                        goku.playSound(hniht203.dragonball.dragonballmod.Dragonballmod.GOKU_AURA.get(), 5.0F, 0.8F);
                    }

                    if (stateTicks < 30) {
                        goku.setDeltaMovement(0, 0, 0);
                        goku.setNoGravity(true);
                    }

                    if (stateTicks == 35) {
                        goku.playSound(SoundEvents.GENERIC_EXPLODE, 10.0F, 1.0F);
                        goku.playSound(SoundEvents.PLAYER_ATTACK_CRIT, 5.0F, 0.5F);

                        float dfDamage = 40000.0F * goku.getPowerMultiplier();
                        target.hurt(goku.level().damageSources().generic(), dfDamage);

                        Vec3 dir = new Vec3(target.getX() - goku.getX(), 0, target.getZ() - goku.getZ()).normalize();
                        for (int i = 0; i < 20; i++) {
                            goku.level().addParticle(ParticleTypes.EXPLOSION, target.getX() + (goku.random.nextDouble()-0.5)*2, target.getY() + 1.0, target.getZ() + (goku.random.nextDouble()-0.5)*2, 0, 0, 0);
                        }

                        goku.teleportTo(target.getX() + dir.x * 5.0, target.getY(), target.getZ() + dir.z * 5.0);

                        goku.level().explode(goku, target.getX(), target.getY() + 1.0, target.getZ(), 4.0F, Level.ExplosionInteraction.NONE);

                        goku.entityData.set(IS_CASTING_DRAGON_FIST, false);
                        goku.setNoGravity(false);
                        currentState = State.IDLE;
                    }
                    break;

                case METEOR_SMASH:
                    if (stateTicks < 20) {
                        goku.getNavigation().moveTo(target, 1.8D);
                        if (distSq <= 9.0D) {
                            target.setDeltaMovement(target.getDeltaMovement().x, 1.5, target.getDeltaMovement().z);
                            goku.playSound(hniht203.dragonball.dragonballmod.Dragonballmod.GOKU_PUNCH.get(), 1.5F, 1.0F);
                            goku.doHurtTarget(target);
                            stateTicks = 20;
                        }
                    } else if (stateTicks == 30) {
                        goku.teleportTo(target.getX(), target.getY() + 2.5, target.getZ());
                        goku.playSound(hniht203.dragonball.dragonballmod.Dragonballmod.TELEPORT.get(), 1.0F, 1.0F);
                    } else if (stateTicks == 35) {
                        target.setDeltaMovement(0, -3.0, 0);
                        goku.playSound(hniht203.dragonball.dragonballmod.Dragonballmod.GOKU_PUNCH.get(), 2.0F, 0.5F);
                        target.fallDistance += 40.0F;
                    } else if (stateTicks > 35 && stateTicks < 80) {
                        if (target.onGround() || target.isInWater() || target.verticalCollision) {
                            if (!goku.level().isClientSide) {
                                goku.createCrater(goku.level(), target.blockPosition(), 5);
                                goku.level().explode(goku, target.getX(), target.getY(), target.getZ(), 2.0F, Level.ExplosionInteraction.MOB);
                            }
                            currentState = State.IDLE;
                        }
                    } else if (stateTicks >= 80) {
                        currentState = State.IDLE;
                    }
                    break;

                case MELEE:
                    if (isAirCombat) {
                        Vec3 dir = new Vec3(target.getX() - goku.getX(), target.getY() + target.getEyeHeight() - goku.getY(), target.getZ() - goku.getZ());
                        if (dir.lengthSqr() > 1.0) goku.setDeltaMovement(dir.normalize().scale(0.8D));
                    } else {
                        if (stateTicks % 5 == 1) goku.getNavigation().moveTo(target, 1.6D);
                    }

                    if (comboTicks > 0 || distSq <= 7.0D || goku.getBoundingBox().inflate(0.5D).intersects(target.getBoundingBox())) {
                        comboTicks++;

                        if (comboTicks % 2 == 1) {
                            target.invulnerableTime = 0;
                            goku.doHurtTarget(target);

                            if (comboTicks >= 7) {
                                goku.playSound(hniht203.dragonball.dragonballmod.Dragonballmod.GOKU_PUNCH.get(), 1.0F, 0.9F);
                            } else {
                                goku.playSound(SoundEvents.PLAYER_ATTACK_SWEEP, 0.8F, 1.2F + goku.random.nextFloat() * 0.3F);
                            }
                        }

                        if (comboTicks >= 8) {
                            comboTicks = 0;
                            currentState = State.IDLE;
                        }
                    }
                    if (stateTicks > 40) { currentState = State.IDLE; comboTicks = 0; }
                    break;

                case KI_BLAST:
                    if (stateTicks == 1) {
                        if (isHighAltitudeAttack) { teleportHigh(target); goku.setDeltaMovement(0, 0, 0); }
                        else if (!isAirCombat) { goku.getNavigation().stop(); }
                    }
                    if (stateTicks == 5) { shootKi(target, false); currentState = State.IDLE; }
                    break;

                case BARRAGE:
                    if (stateTicks == 1) {
                        if (isHighAltitudeAttack) { teleportHigh(target); goku.setDeltaMovement(0, 0, 0); }
                        else if (!isAirCombat) { goku.getNavigation().stop(); }
                    }
                    if (stateTicks % 2 == 0 && stateTicks <= 12) shootKi(target, true);
                    if (stateTicks > 15) currentState = State.IDLE;
                    break;

                case KAME:
                    if (stateTicks == 1) {
                        if (isHighAltitudeAttack) { teleportHigh(target); goku.setDeltaMovement(0, 0, 0); }
                        else { goku.getNavigation().stop(); }
                        goku.playSound(hniht203.dragonball.dragonballmod.Dragonballmod.KAMEHAMEHA.get(), 5.0F, 1.0F);
                    }

                    if (isAirCombat && !isHighAltitudeAttack && stateTicks == 1) goku.setDeltaMovement(0, 0.8, 0);
                    if (isAirCombat && stateTicks > 5) goku.setDeltaMovement(0, -0.02, 0);

                    goku.entityData.set(IS_CASTING_KAME, true);
                    int castTime = 25;
                    if (stateTicks == castTime) { shootKame(target); goku.entityData.set(IS_CASTING_KAME, false); currentState = State.IDLE; }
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
                        goku.playSound(hniht203.dragonball.dragonballmod.Dragonballmod.GENKIDAMA.get(), 100.0F, 1.0F);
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
            double yOffset;
            Vec3 targetPos = target.position();

            if (isAirCombat || Math.abs(goku.getY() - target.getY()) > 4.0) {
                yOffset = targetPos.y + (goku.random.nextDouble() * 4.0);
            } else {
                yOffset = targetPos.y;
            }

            Vec3 pos;
            if (distSq > 400.0D || goku.getRandom().nextFloat() < 0.5f) {
                pos = new Vec3(targetPos.x + (goku.random.nextDouble() - 0.5) * 5, yOffset, targetPos.z + (goku.random.nextDouble() - 0.5) * 5);
            } else {
                pos = new Vec3(targetPos.x + (goku.random.nextDouble() - 0.5) * 25, yOffset + 2.0, targetPos.z + (goku.random.nextDouble() - 0.5) * 25);
            }

            goku.teleportTo(pos.x, pos.y, pos.z);
            goku.playSound(hniht203.dragonball.dragonballmod.Dragonballmod.TELEPORT.get(), 1.0F, 1.0F);
        }

        private void shootKi(LivingEntity target, boolean isBarrage) {
            KiBlastEntity blast = new KiBlastEntity(goku.level(), goku);
            int form = goku.entityData.get(FORM_LEVEL);
            float speedMulti = form >= 3 ? 2.0F : 1.0F;

            blast.setDamageMultiplier(goku.getPowerMultiplier());
            if (isBarrage) {
                blast.setBarrage(true);
                blast.shoot(target.getX() - goku.getX() + (goku.random.nextDouble() - 0.5) * 2.0, target.getY(0.5D) - goku.getY(0.5D) + (goku.random.nextDouble() - 0.5) * 1.5, target.getZ() - goku.getZ() + (goku.random.nextDouble() - 0.5) * 2.0, 3.5F * speedMulti, 0.0F);
                goku.playSound(SoundEvents.FIRECHARGE_USE, 0.8F, 1.5F);
            } else {
                blast.shoot(target.getX() - goku.getX(), target.getY(0.5D) - goku.getY(0.5D), target.getZ() - goku.getZ(), 2.5F * speedMulti, 0.0F);
                goku.playSound(SoundEvents.FIRECHARGE_USE, 1.0F, 1.0F);
            }
            goku.level().addFreshEntity(blast);
        }

        private void shootKame(LivingEntity target) {
            KamehamehaEntity beam = new KamehamehaEntity(goku.level(), goku);
            int form = goku.entityData.get(FORM_LEVEL);
            float speedMulti = form >= 3 ? 2.5F : 1.0F;
            beam.setDamageMultiplier(goku.getPowerMultiplier());
            beam.shoot(target.getX() - goku.getX(), target.getY(0.5D) - goku.getY(0.5D), target.getZ() - goku.getZ(), 4.0F * speedMulti, 0.0F);
            goku.level().addFreshEntity(beam);
        }

        private void shootGenkiDama(LivingEntity target) {
            GenkiDamaEntity ball = new GenkiDamaEntity(goku.level(), goku);
            int form = goku.entityData.get(FORM_LEVEL);
            float speedMulti = form >= 2 ? 1.5F : 1.0F;
            ball.setDamageMultiplier(goku.getPowerMultiplier());

            Vec3 dir = target.position().subtract(goku.position()).normalize();
            double startX = goku.getX() + dir.x * 2.0;
            double startY = goku.getY() + 15.0;
            double startZ = goku.getZ() + dir.z * 2.0;

            ball.setPos(startX, startY, startZ);

            double dX = target.getX() - startX;
            double dY = target.getY(0.5D) - startY;
            double dZ = target.getZ() - startZ;

            ball.shoot(dX, dY, dZ, 1.0F * speedMulti, 0.0F);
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
        private boolean isInitialTransformation;
        private List<net.minecraft.world.entity.item.FallingBlockEntity> floatingBlocks = new ArrayList<>();

        public ChargeKiGoal(GokuEntity goku) { this.goku = goku; this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK)); }

        @Override
        public boolean canUse() {
            if (goku.entityData.get(IS_CHARGING_KI)) return false;
            if (goku.entityData.get(IS_TRANSFORMING)) return true;

            boolean isCasting = goku.entityData.get(IS_CASTING_KAME) ||
                    goku.entityData.get(IS_CASTING_GENKI_DAMA) ||
                    goku.entityData.get(IS_CASTING_SOLAR) ||
                    goku.entityData.get(IS_CASTING_DRAGON_FIST);
            if (isCasting) return false;

            if (goku.entityData.get(HAS_AURA)) return false;
            if (goku.kiChargeCooldown > 0) return false;

            float healthPct = goku.getHealth() / goku.getMaxHealth();

            if (healthPct <= 0.75f && !goku.used75Charge) {
                return true;
            }

            if (goku.getTarget() != null && goku.combatTimer >= 1200) {
                return true;
            }

            return false;
        }

        @Override
        public void start() {
            this.isInitialTransformation = goku.entityData.get(IS_TRANSFORMING);
            int form = goku.entityData.get(FORM_LEVEL);

            if (this.isInitialTransformation && form == 5) {
                goku.getEntityData().set(GokuEntity.IS_AURA_RED, goku.getRandom().nextBoolean());
            }

            if (this.isInitialTransformation) {
                this.timer = (form == 4 || form == 5) ? 100 : 60;
            } else {
                this.timer = 40;
            }

            this.floatingBlocks.clear();

            if (!this.isInitialTransformation && goku.getHealth() / goku.getMaxHealth() <= 0.75f) {
                goku.used75Charge = true;
            }

            goku.entityData.set(IS_CHARGING_KI, true);

            if (this.isInitialTransformation) {
                if (form == 5 || form == 4) {
                    goku.playSound(hniht203.dragonball.dragonballmod.Dragonballmod.SSJ3.get(), 100.0F, 1.0F);
                } else if (form == 3) {
                    goku.playSound(hniht203.dragonball.dragonballmod.Dragonballmod.SSJ2.get(), 100.0F, 1.0F);
                } else {
                    goku.playSound(hniht203.dragonball.dragonballmod.Dragonballmod.SSJ1.get(), 100.0F, 1.0F);
                }
                goku.playSound(hniht203.dragonball.dragonballmod.Dragonballmod.GOKU_SCREAM_SSJ1.get(), 100.0F, 1.0F);
            } else {
                goku.playSound(hniht203.dragonball.dragonballmod.Dragonballmod.GOKU_AURA.get(), 10.0F, 1.0F);
            }
            goku.getNavigation().stop();
        }

        @Override
        public void tick() {
            this.timer--;

            goku.setDeltaMovement(0, 0, 0);
            goku.setNoGravity(true);

            int form = goku.entityData.get(FORM_LEVEL);

            if (this.isInitialTransformation) {

                int lightningChance = Math.max(1, 10 - form);
                int lightningRadius = form * 8;
                if (timer % lightningChance == 0 && goku.random.nextBoolean()) {
                    net.minecraft.world.entity.LightningBolt lightning = EntityType.LIGHTNING_BOLT.create(goku.level());
                    if (lightning != null) {
                        lightning.moveTo(Vec3.atBottomCenterOf(goku.blockPosition().offset(goku.random.nextInt(lightningRadius)-(lightningRadius/2), 0, goku.random.nextInt(lightningRadius)-(lightningRadius/2))));
                        lightning.setVisualOnly(true);
                        goku.level().addFreshEntity(lightning);
                    }
                }

                int chunkCount = form - 1;
                int blockRadius = chunkCount * 16;
                int blocksPerTick = chunkCount * 3;

                if (timer > 5) {
                    for (int i = 0; i < blocksPerTick; i++) {
                        double angle = goku.random.nextDouble() * 2 * Math.PI;
                        double r = Math.sqrt(goku.random.nextDouble()) * blockRadius;

                        int offsetX = (int) (r * Math.cos(angle));
                        int offsetZ = (int) (r * Math.sin(angle));

                        BlockPos topPos = goku.level().getHeightmapPos(Heightmap.Types.OCEAN_FLOOR, goku.blockPosition().offset(offsetX, 0, offsetZ)).below();
                        BlockState state = goku.level().getBlockState(topPos);

                        if (!state.isAir() && state.getFluidState().isEmpty() && state.getDestroySpeed(goku.level(), topPos) >= 0.0F) {
                            net.minecraft.world.entity.item.FallingBlockEntity fakeBlock = net.minecraft.world.entity.item.FallingBlockEntity.fall(goku.level(), topPos, state);
                            fakeBlock.time = 1;
                            fakeBlock.dropItem = false;
                            fakeBlock.setNoGravity(true);

                            fakeBlock.setDeltaMovement(0, 0.1 + goku.random.nextDouble() * 0.2, 0);
                            floatingBlocks.add(fakeBlock);
                        }
                    }
                }

                if (timer % 2 == 0) {
                    BlockPos pos = goku.blockPosition().below();
                    BlockState ground = goku.level().getBlockState(pos);
                    for (int i = 0; i < 5; i++) {
                        double dx = (goku.random.nextDouble() - 0.5) * 12.0;
                        double dz = (goku.random.nextDouble() - 0.5) * 12.0;
                        goku.level().addParticle(new net.minecraft.core.particles.BlockParticleOption(ParticleTypes.BLOCK, ground),
                                goku.getX() + dx, goku.getY(), goku.getZ() + dz, 0, 0.4 + goku.random.nextDouble(), 0);
                    }
                }

                if (form == 4 || form == 5) {
                    for (int i = 0; i < 30; i++) {
                        double phi = Math.acos(1.0 - 2.0 * goku.random.nextDouble());
                        double theta = 2.0 * Math.PI * goku.random.nextDouble();
                        double r = 4.5;
                        double dx = r * Math.sin(phi) * Math.cos(theta);
                        double dy = r * Math.sin(phi) * Math.sin(theta);
                        double dz = r * Math.cos(phi);

                        org.joml.Vector3f domeColor;
                        if (form == 5) {
                            boolean isRedAura = goku.entityData.get(IS_AURA_RED);
                            domeColor = isRedAura ? new org.joml.Vector3f(0.7f, 0.0f, 0.05f) : new org.joml.Vector3f(1.0f, 0.5f, 0.0f);
                        } else {
                            domeColor = new org.joml.Vector3f(1.0f, 0.9f, 0.1f);
                        }

                        goku.level().addParticle(new net.minecraft.core.particles.DustParticleOptions(domeColor, 1.5f),
                                goku.getX() + dx, goku.getY() + 1.0 + dy, goku.getZ() + dz, 0, 0, 0);
                    }
                }
            }
        }

        @Override
        public boolean canContinueToUse() { return this.timer > 0; }

        @Override
        public void stop() {
            goku.entityData.set(IS_CHARGING_KI, false);
            goku.entityData.set(HAS_AURA, true);
            goku.auraDuration = 0;

            int currentForm = goku.entityData.get(FORM_LEVEL);
            goku.updateStatsByForm(currentForm, false);

            goku.combatTimer = 0;
            goku.kiChargeCooldown = 20;

            if (this.isInitialTransformation) {
                goku.entityData.set(IS_TRANSFORMING, false);
                goku.updateStatsByForm(currentForm, true);

                goku.playSound(SoundEvents.GENERIC_EXPLODE, 10.0F, 0.8F);

                for (net.minecraft.world.entity.item.FallingBlockEntity b : floatingBlocks) {
                    if (b != null && b.isAlive()) {
                        b.setNoGravity(false);
                        Vec3 dir = new Vec3(b.getX() - goku.getX(), 0.5 + goku.random.nextDouble(), b.getZ() - goku.getZ()).normalize().scale(1.5 + goku.random.nextDouble() * 2.0);
                        b.setDeltaMovement(dir);
                    }
                }
                floatingBlocks.clear();

                List<LivingEntity> near = goku.level().getEntitiesOfClass(LivingEntity.class, goku.getBoundingBox().inflate(16.0D));
                for (LivingEntity e : near) {
                    if (e != goku) {
                        e.hurt(goku.damageSources().mobAttack(goku), 50000.0F);
                        e.setDeltaMovement(e.getDeltaMovement().add((e.getX() - goku.getX()) * 0.5, 1.5, (e.getZ() - goku.getZ()) * 0.5));
                    }
                }

                for (int i = 0; i < 360; i += 4) {
                    double angle = Math.toRadians(i);
                    goku.level().addParticle(new net.minecraft.core.particles.DustParticleOptions(new org.joml.Vector3f(1.0f, 0.9f, 0.1f), 4.0f),
                            goku.getX(), goku.getY() + 1.0, goku.getZ(),
                            Math.cos(angle) * 1.5, 0, Math.sin(angle) * 1.5);
                }
            } else {
                goku.heal(goku.getMaxHealth() * 0.03F);
            }
        }
    }
}