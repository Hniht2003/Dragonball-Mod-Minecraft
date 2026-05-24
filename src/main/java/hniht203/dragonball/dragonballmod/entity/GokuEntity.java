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
import java.util.Iterator;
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
    public static final EntityDataAccessor<Boolean> IS_KAME_RED = SynchedEntityData.defineId(GokuEntity.class, EntityDataSerializers.BOOLEAN);
    public static final EntityDataAccessor<Boolean> IS_CASTING_KI_SPHERE = SynchedEntityData.defineId(GokuEntity.class, EntityDataSerializers.BOOLEAN);
    public static final EntityDataAccessor<Boolean> IS_CASTING_GOD_BIND = SynchedEntityData.defineId(GokuEntity.class, EntityDataSerializers.BOOLEAN);

    // UI ACCESSORS
    public static final EntityDataAccessor<Boolean> IS_UI_SIDESTEPPING = SynchedEntityData.defineId(GokuEntity.class, EntityDataSerializers.BOOLEAN);
    public static final EntityDataAccessor<Integer> UI_DODGE_TICKS = SynchedEntityData.defineId(GokuEntity.class, EntityDataSerializers.INT);

    private final ServerBossEvent bossEvent = (ServerBossEvent) (new ServerBossEvent(
            Component.literal("Son Goku").withStyle(Style.EMPTY.withColor(ChatFormatting.WHITE)),
            BossEvent.BossBarColor.WHITE,
            BossEvent.BossBarOverlay.PROGRESS)).setDarkenScreen(true);

    public int uiSoundDelay = 0;
    public int combatTimer = 0;
    public int kiChargeCooldown = 0;
    public int auraDuration = 0;
    public int auraSoundTimer = 0;
    public int crashTick = 0;
    public Vec3 crashDir = Vec3.ZERO;

    private int kaiokenTicks = 0;
    public int pendingKaiokenLevel = 0;
    public int dodgeCooldown = 0;

    public boolean used75Charge = false;
    public boolean usedKaioken50 = false;
    public boolean usedKaioken25 = false;
    public boolean usedKaiokenBlue = false;

    private int stuckCheckTimer = 0;
    private Vec3 lastPos = Vec3.ZERO;
    private int debuffTimer = 0;
    private boolean isFirstTick = true;

    public List<KiBlastEntity> activeKiSpheres = new ArrayList<>();
    public List<GenkiDamaEntity> activeGenkiDamas = new ArrayList<>();
    public boolean isGenkiInvulnerable = false;

    public GokuEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level);
        this.setMaxUpStep(1.2F);
        this.setCustomNameVisible(false);
        this.setPersistenceRequired();
    }

    @Override
    public int getTierLevel() { return this.entityData.get(FORM_LEVEL); }

    @Override
    public int getMaxTierLevel() {
        return 9;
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
        tag.putBoolean("UsedKaiokenBlue", this.usedKaiokenBlue);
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
        this.usedKaiokenBlue = tag.getBoolean("UsedKaiokenBlue");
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
        this.entityData.define(IS_KAME_RED, false);
        this.entityData.define(IS_CASTING_KI_SPHERE, false);
        this.entityData.define(IS_CASTING_GOD_BIND, false);
        this.entityData.define(IS_UI_SIDESTEPPING, false);
        this.entityData.define(UI_DODGE_TICKS, 0);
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
                .add(Attributes.MAX_HEALTH, 75.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.40D)
                .add(Attributes.ATTACK_DAMAGE, 10.0D)
                .add(Attributes.FOLLOW_RANGE, 120.0D)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.8D)
                .add(Attributes.ATTACK_KNOCKBACK, 4.0D)
                .add(Attributes.ARMOR, 1.0D)
                .add(Attributes.ARMOR_TOUGHNESS, 5.0D);
    }

    public void updateStatsByForm(int formLevel, boolean fullHeal) {
        double hp = 75.0D; double damage = 10000.0D; double speed = 0.40D; double armor = 1000.0D; double toughness = 500.0D;

        // ÉP CHUẨN 100% THEO BẢNG CỦA ÔNG
        if (formLevel == 2) { // SSJ1
            hp = 375.0D; damage = 60000.0D; speed = 0.60D; armor = 5000.0D; toughness = 2500.0D;
        } else if (formLevel == 3) { // SSJ2
            hp = 750.0D; damage = 180000.0D; speed = 0.80D; armor = 10000.0D; toughness = 5000.0D;
        } else if (formLevel == 4) { // SSJ3
            hp = 1000.0D; damage = 600000.0D; speed = 1.10D; armor = 25000.0D; toughness = 12500.0D;
        } else if (formLevel == 5) { // SSJ4
            hp = 1000.0D; damage = 2500000.0D; speed = 1.50D; armor = 150000.0D; toughness = 50000.0D;
        } else if (formLevel == 6) { // SSJG
            hp = 1000.0D; damage = 4000000.0D; speed = 1.75D; armor = 400000.0D; toughness = 200000.0D;
        } else if (formLevel == 7) { // SSJB
            hp = 1000.0D; damage = 10000000.0D; speed = 2.00D; armor = 1000000.0D; toughness = 500000.0D;
        } else if (formLevel == 8) { // UI
            // Lưu ý: Speed UI trong bảng là 2.50, nhưng để giữ dáng tản bộ tĩnh lặng cực ngầu, tôi giữ Base Speed là 0.05. Khi Dash/Sidestep tốc độ sẽ x50 lên thành 2.50
            hp = 1000.0D; damage = 50000000.0D; speed = 0.05D; armor = 5000000.0D; toughness = 1200000.0D;
        } else if (formLevel >= 9) { // MUI
            // Speed tản bộ của MUI, khi né/dash sẽ phóng lên cực đại tương đương 3.00
            hp = 1000.0D; damage = 100000000.0D; speed = 0.03D; armor = 10000000.0D; toughness = 2500000.0D;
        }

        if (this.getTarget() == null || !this.getTarget().isAlive()) {
            if (formLevel < 8) speed = 0.40D;
        } else {
            int kaiokenLvl = this.entityData.get(KAIOKEN_LEVEL);
            if (kaiokenLvl > 0 && formLevel < 8) {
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
            case 4: return 30000L;
            case 5: return 100000L;
            case 6: return 200000L;
            case 7: return 500000L;
            case 8: return 1000000L;
            case 9: return 1500000L;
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
        if (form >= 6) saiyanBuff *= 15.0f;

        return kaiokenMul * saiyanBuff;
    }

    @Override
    public boolean doHurtTarget(Entity target) {
        boolean flag = super.doHurtTarget(target);
        if (flag && !this.level().isClientSide) {
            int form = this.getTierLevel();

            if (form >= 6) {
                // [ĐỒNG BỘ 1] Bán kính Đấm Huỷ Diệt: God(15), Blue(20), UI(25), MUI(30)
                double dynamicRadius = (form >= 9) ? 30.0D : (form == 8) ? 25.0D : (form == 7) ? 20.0D : 15.0D;

                this.level().playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.LIGHTNING_BOLT_THUNDER, this.getSoundSource(), 3.0F, 0.5F);

                double midX = (this.getX() + target.getX()) / 2.0;
                double midY = (this.getY() + target.getY()) / 2.0 + 1.0;
                double midZ = (this.getZ() + target.getZ()) / 2.0;

                ((ServerLevel)this.level()).sendParticles(ParticleTypes.FLASH, midX, midY, midZ, 5, 0.5, 0.5, 0.5, 0.0);

                // Vòng sóng bung ra khớp chính xác với bán kính đấm huỷ diệt
                for(int i = 0; i < 360; i += 10) {
                    double angle = Math.toRadians(i);
                    double px = Math.cos(angle);
                    double pz = Math.sin(angle);

                    ((ServerLevel)this.level()).sendParticles(ParticleTypes.CLOUD, midX, midY, midZ, 0, px * dynamicRadius, 0, pz * dynamicRadius, 1.0);
                    ((ServerLevel)this.level()).sendParticles(ParticleTypes.END_ROD, midX, midY, midZ, 0, px * dynamicRadius * 1.5, 0, pz * dynamicRadius * 1.5, 1.0);
                }

                // Sát thương lan giới hạn đúng trong vùng tròn vừa bung ra
                float splashDamage = (float)(this.getAttributeValue(Attributes.ATTACK_DAMAGE) * (form >= 8 ? 0.15F : 0.1F));
                List<LivingEntity> allEntities = this.level().getEntitiesOfClass(LivingEntity.class, this.getBoundingBox().inflate(dynamicRadius));
                for (LivingEntity e : allEntities) {
                    if (e != this && e != target) {
                        e.hurt(this.damageSources().mobAttack(this), splashDamage);
                        double kbForce = (form >= 8) ? 1.0D : 0.5D;
                        e.knockback(kbForce, this.getX() - e.getX(), this.getZ() - e.getZ());
                    }
                }
            }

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
                    this.usedKaiokenBlue = false;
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

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new ChargeKiGoal(this));
        this.goalSelector.addGoal(0, new ChargeKaiokenGoal(this));
        this.goalSelector.addGoal(1, new GokuCombatGoal(this));
        this.goalSelector.addGoal(2, new WaterAvoidingRandomStrollGoal(this, 0.7D));
        this.goalSelector.addGoal(3, new RandomLookAroundGoal(this));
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

        if (this.dodgeCooldown > 0) this.dodgeCooldown--;

        int form = this.entityData.get(FORM_LEVEL);
        if (form == 8 && this.entityData.get(UI_DODGE_TICKS) > 0) {
            this.entityData.set(UI_DODGE_TICKS, this.entityData.get(UI_DODGE_TICKS) - 1);
        }

        if (this.isGenkiInvulnerable) {
            boolean isCasting = this.entityData.get(IS_CASTING_GENKI_DAMA);
            this.activeGenkiDamas.removeIf(ball -> ball.isRemoved() || !ball.isAlive());
            if (!isCasting && this.activeGenkiDamas.isEmpty()) {
                this.isGenkiInvulnerable = false;
            }
        }

        if (!this.level().isClientSide && !this.activeKiSpheres.isEmpty()) {
            java.util.Iterator<KiBlastEntity> it = this.activeKiSpheres.iterator();
            while (it.hasNext()) {
                KiBlastEntity sphere = it.next();

                if (sphere.isRemoved() || !sphere.isAlive() || sphere.tickCount > 200) {
                    ((ServerLevel)this.level()).sendParticles(ParticleTypes.SOUL_FIRE_FLAME, sphere.getX(), sphere.getY(), sphere.getZ(), 300, 3.0D, 3.0D, 3.0D, 0.2D);
                    ((ServerLevel)this.level()).sendParticles(ParticleTypes.FLASH, sphere.getX(), sphere.getY(), sphere.getZ(), 15, 2.0D, 2.0D, 2.0D, 0.0D);
                    ((ServerLevel)this.level()).sendParticles(new net.minecraft.core.particles.DustParticleOptions(new org.joml.Vector3f(0.0f, 0.6f, 1.0f), 5.0f), sphere.getX(), sphere.getY(), sphere.getZ(), 100, 2.0D, 2.0D, 2.0D, 0.5D);

                    this.playSound(SoundEvents.GENERIC_EXPLODE, 4.0F, 0.6F);
                    it.remove();
                } else {
                    ((ServerLevel)this.level()).sendParticles(ParticleTypes.SOUL_FIRE_FLAME, sphere.getX(), sphere.getY() + 0.2, sphere.getZ(), 15, 0.8D, 0.8D, 0.8D, 0.05D);
                    ((ServerLevel)this.level()).sendParticles(new net.minecraft.core.particles.DustParticleOptions(new org.joml.Vector3f(0.2f, 0.8f, 1.0f), 3.5f), sphere.getX(), sphere.getY() + 0.2, sphere.getZ(), 10, 0.8D, 0.8D, 0.8D, 0.0D);
                }
            }
        }

        if (!this.level().isClientSide && form >= 6) {
            if (this.tickCount % 20 == 0 && this.getHealth() < this.getMaxHealth()) {
                this.heal(this.getMaxHealth() * 0.005F);
            }

            this.removeAllEffects();
            this.setAirSupply(this.getMaxAirSupply());
            if (this.isOnFire()) this.clearFire();

            if (this.entityData.get(HAS_AURA) && this.tickCount % 20 == 0) {
                // [ĐỒNG BỘ 2] Bán kính Toả nhiệt khi Gồng Ki: God(15), Blue(20), UI(25), MUI(30)
                double dynamicRadius = (form >= 9) ? 30.0D : (form == 8) ? 25.0D : (form == 7) ? 20.0D : 15.0D;
                float heatDamage = (form >= 9) ? 20000.0F : (form == 8) ? 15000.0F : (form == 7 ? 10000.0F : 5000.0F);

                List<LivingEntity> near = this.level().getEntitiesOfClass(LivingEntity.class, this.getBoundingBox().inflate(dynamicRadius));
                for (LivingEntity e : near) {
                    if (e != this) {
                        if (!(e instanceof IDragonBallCharacter)) {
                            e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, (form >= 8 ? 255 : 2), false, false));
                            e.hurt(this.damageSources().magic(), heatDamage);
                            double kbForce = (form >= 8) ? 1.5D : 0.8D;
                            e.knockback(kbForce, this.getX() - e.getX(), this.getZ() - e.getZ());
                        } else {
                            if (((IDragonBallCharacter) e).getTierLevel() < form) {
                                e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, 0, false, false));
                                e.hurt(this.damageSources().magic(), heatDamage);
                            }
                        }
                    }
                }
            }
        }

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
            long multiplier = getHpMultiplier(form);

            long currentHpDisplay = (long) Math.ceil(this.getHealth()) * multiplier;
            long maxHpDisplay = (long) this.getMaxHealth() * multiplier;
            String hpText = String.format(" - %,d / %,d HP", currentHpDisplay, maxHpDisplay);

            if (form >= 9) {
                this.bossEvent.setName(Component.literal("Mastered Ultra Instinct Goku" + hpText).withStyle(ChatFormatting.WHITE));
                this.bossEvent.setColor(BossEvent.BossBarColor.WHITE);
            } else if (form == 8) {
                this.bossEvent.setName(Component.literal("Ultra Instinct Goku" + hpText).withStyle(ChatFormatting.GRAY));
                this.bossEvent.setColor(BossEvent.BossBarColor.WHITE);
            } else if (form == 7) {
                this.bossEvent.setName(Component.literal("Super Saiyan Blue Goku" + hpText).withStyle(ChatFormatting.AQUA));
                this.bossEvent.setColor(BossEvent.BossBarColor.BLUE);
            } else if (form == 6) {
                this.bossEvent.setName(Component.literal("Super Saiyan God Goku" + hpText).withStyle(ChatFormatting.RED));
                this.bossEvent.setColor(BossEvent.BossBarColor.RED);
            } else if (form == 5) {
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
                if (form >= 8) {
                    if (this.uiSoundDelay > 0) {
                        this.uiSoundDelay--; // Đợi Delay (80 tick cho UI, 200 tick cho MUI)
                    } else if (this.auraSoundTimer <= 0) {
                        // Kích hoạt âm thanh dựa theo Form
                        if (form == 9) {
                            this.playSound(hniht203.dragonball.dragonballmod.Dragonballmod.AURA_MUI.get(), 1.0F, 1.0F);
                        } else {
                            this.playSound(hniht203.dragonball.dragonballmod.Dragonballmod.AURA_UI.get(), 1.0F, 1.0F);
                        }
                        this.auraSoundTimer = 100; // Thay 100 bằng độ dài file ogg của ông
                    }
                }
                else if (this.auraSoundTimer <= 0) {
                    if (form >= 6) {
                        this.playSound(hniht203.dragonball.dragonballmod.Dragonballmod.SSJG_REPEAT.get(), 1.0F, 1.0F);
                    } else if (form == 2) {
                        this.playSound(hniht203.dragonball.dragonballmod.Dragonballmod.SSJ1_REPEAT.get(), 1.0F, 1.0F);
                    } else if (form == 3 || form == 4) {
                        this.playSound(hniht203.dragonball.dragonballmod.Dragonballmod.SSJ2_REPEAT.get(), 1.0F, 1.0F);
                    } else if (form == 5) {
                        this.playSound(hniht203.dragonball.dragonballmod.Dragonballmod.SSJ1_REPEAT.get(), 1.0F, 1.0F);
                    }
                    this.auraSoundTimer = 40;
                }

                if (this.auraSoundTimer > 0) {
                    this.auraSoundTimer--;
                }
            } else {
                this.auraSoundTimer = 0;
            }

            float healthPct = this.getHealth() / this.getMaxHealth();
            int currentKaioken = this.entityData.get(KAIOKEN_LEVEL);

            if (!this.entityData.get(IS_TRANSFORMING)) {
                if (form == 7) {
                    if (healthPct <= 0.30f && !this.usedKaiokenBlue) {
                        this.pendingKaiokenLevel = 40;
                        this.usedKaiokenBlue = true;
                    }
                } else if (form >= 3 && form < 7) {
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
                } else if (form == 1) {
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
                if (form == 7) maxTicks = 1500;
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

                if (form >= 6 && this.combatTimer > 0 && this.combatTimer % 100 == 0) {
                    // [ĐỒNG BỘ 3] Bán kính Rung Chấn và Đào Hố 5 giây: God(15), Blue(20), UI(25), MUI(30)
                    double dynamicRadius = (form >= 9) ? 30.0D : (form == 8) ? 25.0D : (form == 7) ? 20.0D : 15.0D;

                    this.playSound(SoundEvents.GENERIC_EXPLODE, 10.0F, 0.5F);
                    this.playSound(SoundEvents.LIGHTNING_BOLT_THUNDER, 10.0F, 0.5F);

                    if (!this.level().isClientSide) {
                        double rippleSpeed = (form >= 9) ? 5.0D : (form == 8) ? 4.0D : (form == 7 ? 2.0D : 1.0D);

                        for(int i = 0; i < 360; i += 5) {
                            double angle = Math.toRadians(i);
                            double dx = Math.cos(angle);
                            double dz = Math.sin(angle);

                            ((ServerLevel)this.level()).sendParticles(ParticleTypes.CLOUD, this.getX(), this.getY() + 1.0, this.getZ(), 0, dx * rippleSpeed, 0, dz * rippleSpeed, 1.0);
                            ((ServerLevel)this.level()).sendParticles(ParticleTypes.EXPLOSION, this.getX() + (this.random.nextDouble()-0.5)*dynamicRadius, this.getY() + 1.0, this.getZ() + (this.random.nextDouble()-0.5)*dynamicRadius, 2, 0, 0, 0, 0);
                        }

                        // Đào hố rải rác giới hạn nghiêm ngặt bên trong vùng DynamicRadius
                        for(int i = 0; i < 5; i++) {
                            double rx = this.getX() + (this.random.nextDouble() - 0.5) * dynamicRadius * 2;
                            double rz = this.getZ() + (this.random.nextDouble() - 0.5) * dynamicRadius * 2;
                            BlockPos targetPos = this.level().getHeightmapPos(Heightmap.Types.MOTION_BLOCKING, BlockPos.containing(rx, this.getY(), rz));

                            if (targetPos.getY() > this.level().getMinBuildHeight() + 5) {
                                int craterSize = (form >= 8) ? 6 : (3 + (form - 6));
                                this.createCrater(this.level(), targetPos.below(), craterSize);
                                ((ServerLevel)this.level()).sendParticles(ParticleTypes.EXPLOSION_EMITTER, targetPos.getX(), targetPos.getY(), targetPos.getZ(), 2, 0, 0, 0, 0);
                            }
                        }
                    }
                }

                if (this.tickCount % 20 == 0) {
                    this.updateStatsByForm(this.entityData.get(FORM_LEVEL), false);
                }
            } else {
                this.combatTimer = 0;
                if (this.getHealth() < this.getMaxHealth() && this.tickCount % 20 == 0 && form < 6) {
                    this.heal(this.getMaxHealth() * 0.01F);
                }
                if (this.tickCount % 20 == 0) {
                    this.updateStatsByForm(this.entityData.get(FORM_LEVEL), false);
                }
            }

            if (this.crashTick <= 0) {
                if (this.getY() < this.level().getMinBuildHeight() - 5) {
                    this.setNoGravity(true);
                    this.setDeltaMovement(this.getDeltaMovement().multiply(0.8, 0, 0.8).add(0, 2.5, 0));

                    if (this.tickCount % 10 == 0) {
                        LivingEntity target = this.getTarget();
                        if (target != null && target.isAlive()) {
                            this.teleportTo(target.getX(), target.getY() + 1.0D, target.getZ());
                            this.playSound(SoundEvents.ENDERMAN_TELEPORT, 1.0F, 1.0F);
                        } else {
                            BlockPos surfacePos = this.level().getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, this.blockPosition());
                            if (surfacePos.getY() > this.level().getMinBuildHeight()) {
                                this.teleportTo(surfacePos.getX(), surfacePos.getY() + 1, surfacePos.getZ());
                            } else {
                                this.teleportTo(this.getX(), this.level().getMinBuildHeight() + 100, this.getZ());
                            }
                            this.playSound(SoundEvents.ENDERMAN_TELEPORT, 1.0F, 1.0F);
                        }
                    }
                } else if (!this.entityData.get(IS_CASTING_GENKI_DAMA) && !this.entityData.get(IS_CHARGING_KI) && !this.entityData.get(IS_CHARGING_KAIOKEN) && !this.entityData.get(IS_CASTING_DRAGON_FIST)) {
                    this.setNoGravity(false);
                }

                if (this.tickCount % 10 == 0) {
                    BlockPos headPos = BlockPos.containing(this.getX(), this.getEyeY(), this.getZ());
                    if (this.level().getBlockState(headPos).isSolidRender(this.level(), headPos)) {
                        this.level().destroyBlock(headPos, false);
                        this.level().destroyBlock(headPos.above(), false);
                        this.level().destroyBlock(headPos.below(), false);
                        this.playSound(SoundEvents.GENERIC_EXPLODE, 1.0F, 1.5F);
                    }
                }

                if (form < 6) {
                    if (this.isOnFire() || !this.getActiveEffects().isEmpty()) {
                        this.debuffTimer++;
                        if (this.debuffTimer > 60) {
                            this.clearFire();
                            this.removeAllEffects();
                            this.playSound(SoundEvents.GENERIC_EXPLODE, 1.0F, 1.5F);
                            this.debuffTimer = 0;
                        }
                    } else { this.debuffTimer = 0; }
                }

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
        if (this.getY() < this.level().getMinBuildHeight()) {
            return false;
        }

        // [MIỄN NHIỄM 100%] Khi rặn Genki Dama hoặc trói kẻ địch bằng God Bind
        if (this.isGenkiInvulnerable || this.entityData.get(IS_CASTING_GOD_BIND)) {
            if (!this.level().isClientSide && this.entityData.get(IS_CASTING_GOD_BIND)) {
                this.playSound(SoundEvents.SHIELD_BLOCK, 1.0F, 1.5F);
            }
            return false;
        }

        int myTier = this.getTierLevel();

        boolean isDodgeableAttack = source.is(net.minecraft.world.damagesource.DamageTypes.PLAYER_ATTACK) ||
                source.is(net.minecraft.world.damagesource.DamageTypes.MOB_ATTACK) ||
                source.is(net.minecraft.world.damagesource.DamageTypes.ARROW);

        float dodgeChance = myTier * 0.03F;
        if (myTier == 7) dodgeChance = 0.21F;
        if (myTier == 8) dodgeChance = 0.80F; // UI Né 80%
        if (myTier >= 9) dodgeChance = 0.90F; // [MUI] NÉ 90%

        if (this.dodgeCooldown <= 0 && source.getEntity() instanceof LivingEntity && !this.entityData.get(IS_TRANSFORMING) && isDodgeableAttack && this.random.nextFloat() < dodgeChance) {
            LivingEntity attacker = (LivingEntity) source.getEntity();

            this.dodgeCooldown = (myTier >= 8) ? 10 : 30; // UI né liên tục

            // [FIX 3 & 4] ÂM THANH TRẦM HƠN VÀ ÉP AGGRO KẺ THÙ
            this.playSound(SoundEvents.ENDERMAN_TELEPORT, 1.0F, 0.5F); // 0.5F là tiếng cực trầm

            // Ép Goku phải khóa mục tiêu thằng vừa đánh hụt mình (Tránh việc đứng ngó không đánh trả)
            if (this.getTarget() != attacker) {
                this.setTarget(attacker);
            }

            if (!this.level().isClientSide) {
                ((ServerLevel)this.level()).sendParticles(ParticleTypes.POOF, this.getX(), this.getY() + 1, this.getZ(), 15, 0.5, 0.5, 0.5, 0.05);

                if (myTier >= 8) {
                    ((ServerLevel)this.level()).sendParticles(ParticleTypes.CLOUD, this.getX(), this.getY() + 1, this.getZ(), 5, 0.2, 0.2, 0.2, 0.05);
                    ((ServerLevel)this.level()).sendParticles(ParticleTypes.FLASH, this.getX(), this.getY() + 1, this.getZ(), 1, 0, 0, 0, 0);
                    // Hiệu ứng chữ MISS (Màu đỏ)
                    ((ServerLevel)this.level()).sendParticles(new net.minecraft.core.particles.DustParticleOptions(new org.joml.Vector3f(1.0f, 0.0f, 0.05f), 2.5f),
                            this.getX(), this.getY() + 3.0, this.getZ(), 15, 0.3, 0.2, 0.3, 0.0);
                }
            }

            Vec3 lookVec = attacker.getLookAngle();
            double backX = attacker.getX() - lookVec.x * (myTier >= 8 ? 3.0 : 2.0);
            double backZ = attacker.getZ() - lookVec.z * (myTier >= 8 ? 3.0 : 2.0);
            this.teleportTo(backX, attacker.getY(), backZ);

            if (myTier < 8) { // UI xài Invisible Strike riêng nên không đánh phản công thường ở đây
                this.playSound(hniht203.dragonball.dragonballmod.Dragonballmod.HEAVY_PUNCH.get(), 2.0F, 1.0F);
                attacker.hurt(this.damageSources().mobAttack(this), (float)this.getAttributeValue(Attributes.ATTACK_DAMAGE));
                attacker.knockback(1.5D, attacker.getX() - this.getX(), attacker.getZ() - this.getZ());
            }

            return false; // Hủy toàn bộ sát thương gánh chịu
        }

        if (myTier >= 6) {
            if (source.is(net.minecraft.tags.DamageTypeTags.IS_DROWNING) ||
                    source.is(net.minecraft.tags.DamageTypeTags.IS_FIRE)) {
                return false;
            }
        }

        if (this.entityData.get(IS_TRANSFORMING)) return false;
        if (this.entityData.get(IS_CHARGING_KI) || this.entityData.get(IS_CHARGING_KAIOKEN) || this.entityData.get(IS_CASTING_DRAGON_FIST)) return false;
        if (source.is(net.minecraft.tags.DamageTypeTags.IS_EXPLOSION)) return false;

        // TÍNH TOÁN SÁT THƯƠNG GỐC CỦA MOD
        if (source.getEntity() instanceof IDragonBallCharacter) {
            IDragonBallCharacter attacker = (IDragonBallCharacter) source.getEntity();
            int attackerTier = attacker.getTierLevel();
            int diff = attackerTier - myTier;

            float baseHitChunk = 0;

            if (diff == 0) baseHitChunk = 0.0050F;
            else if (diff == 1) baseHitChunk = 0.0066F;
            else if (diff == 2) baseHitChunk = 0.0111F;
            else if (diff == 3) baseHitChunk = 0.0166F;
            else if (diff >= 4) baseHitChunk = 0.0333F;
            else if (diff == -1) baseHitChunk = 0.0033F;
            else if (diff == -2) baseHitChunk = 0.0027F;
            else if (diff == -3) baseHitChunk = 0.0025F;
            else if (diff == -4) baseHitChunk = 0.0016F;
            else {
                if (!this.level().isClientSide) {
                    this.playSound(SoundEvents.ANVIL_PLACE, 1.0F, 1.0F);
                    LivingEntity atkEntity = (LivingEntity) source.getEntity();
                    atkEntity.knockback(1.5D, this.getX() - atkEntity.getX(), this.getZ() - atkEntity.getZ());
                }
                return false;
            }

            float skillMultiplier = 1.0F;
            Entity directEntity = source.getDirectEntity();

            if (directEntity != null && directEntity != source.getEntity()) {
                String entityName = directEntity.getClass().getSimpleName().toLowerCase();
                if (entityName.contains("genki")) skillMultiplier = 25.0F;
                else if (entityName.contains("kame")) skillMultiplier = 10.0F;
                else if (entityName.contains("ki")) skillMultiplier = 1.2F;
            } else if (source.getEntity() instanceof GokuEntity && ((GokuEntity) source.getEntity()).getEntityData().get(IS_CASTING_DRAGON_FIST)) {
                skillMultiplier = 15.0F;
            }

            float trueDamageMultiplier = 1.0F;
            if (attacker instanceof GokuEntity) {
                int kLevel = ((GokuEntity) attacker).getEntityData().get(KAIOKEN_LEVEL);
                if (kLevel == 10) trueDamageMultiplier = 1.2F;
                else if (kLevel == 20) trueDamageMultiplier = 1.5F;
                else if (kLevel == 30) trueDamageMultiplier = 1.8F;
                else if (kLevel == 40) trueDamageMultiplier = 2.5F;
            }

            float regenPierce = (myTier >= 6 && skillMultiplier <= 1.2F) ? 0.005F : 0.0F;
            float exactDamage = (baseHitChunk * skillMultiplier * trueDamageMultiplier + regenPierce) * this.getMaxHealth();

            if (!this.level().isClientSide) {
                float crashChance = 0.0F;

                if (diff >= 4) crashChance = 0.80F;
                else if (diff == 3) crashChance = 0.50F;
                else if (diff == 2) crashChance = 0.30F;
                else if (diff == 1) crashChance = 0.15F;
                else if (diff == 0) crashChance = 0.05F;

                if (crashChance > 0.0F && this.random.nextFloat() < crashChance) {
                    Entity attackerEntity = source.getEntity();
                    double dX = this.getX() - attackerEntity.getX();
                    double dZ = this.getZ() - attackerEntity.getZ();

                    Vec3 knockbackDir;
                    if (this.random.nextBoolean()) knockbackDir = new Vec3(dX, 0.5D, dZ).normalize().scale(3.0D);
                    else knockbackDir = new Vec3(dX, -0.8D, dZ).normalize().scale(3.0D);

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

            float currentHealth = this.getHealth();
            float newHealth = currentHealth - exactDamage;

            if (myTier < this.getMaxTierLevel() && newHealth <= 0) {
                if (!this.level().isClientSide) {
                    this.entityData.set(FORM_LEVEL, myTier + 1);
                    this.entityData.set(IS_TRANSFORMING, true);
                    this.entityData.set(IS_CASTING_KAME, false);
                    this.entityData.set(IS_CASTING_GENKI_DAMA, false);
                    this.entityData.set(IS_CASTING_SOLAR, false);
                    this.entityData.set(IS_CASTING_DRAGON_FIST, false);
                    this.entityData.set(IS_CASTING_KI_SPHERE, false);
                    this.entityData.set(IS_CASTING_GOD_BIND, false);
                    this.entityData.set(GENKI_DAMA_TICKS, 0);
                    this.updateStatsByForm(myTier + 1, false);
                    this.setHealth(this.getMaxHealth());
                    this.entityData.set(HAS_AURA, false);
                    this.used75Charge = false;
                    this.usedKaioken50 = false;
                    this.usedKaioken25 = false;
                    this.usedKaiokenBlue = false;
                    this.pendingKaiokenLevel = 0;
                }
                return false;
            }

            this.setHealth(Math.max(0.0F, newHealth));
            this.hurtMarked = true;

            return super.hurt(source, 0.01F);

        } else {
            if (source.is(net.minecraft.tags.DamageTypeTags.IS_FIRE) || source.is(net.minecraft.tags.DamageTypeTags.IS_DROWNING)) {
                amount *= 0.2F;
            }
            if (source.is(net.minecraft.tags.DamageTypeTags.BYPASSES_ARMOR)) {
                amount *= 0.5F;
            }

            amount *= 0.01F;
            float maxBossDmg = this.getMaxHealth() * 0.01F;
            if (amount > maxBossDmg) amount = maxBossDmg;

            if (myTier < this.getMaxTierLevel() && this.getHealth() - amount <= 0) {
                if (!this.level().isClientSide) {
                    this.entityData.set(FORM_LEVEL, myTier + 1);
                    this.entityData.set(IS_TRANSFORMING, true);
                    this.entityData.set(IS_CASTING_KAME, false);
                    this.entityData.set(IS_CASTING_GENKI_DAMA, false);
                    this.entityData.set(IS_CASTING_SOLAR, false);
                    this.entityData.set(IS_CASTING_DRAGON_FIST, false);
                    this.entityData.set(IS_CASTING_KI_SPHERE, false);
                    this.entityData.set(IS_CASTING_GOD_BIND, false);
                    this.entityData.set(GENKI_DAMA_TICKS, 0);
                    this.updateStatsByForm(myTier + 1, false);
                    this.setHealth(this.getMaxHealth());
                    this.entityData.set(HAS_AURA, false);
                    this.used75Charge = false;
                    this.usedKaioken50 = false;
                    this.usedKaioken25 = false;
                    this.usedKaiokenBlue = false;
                    this.pendingKaiokenLevel = 0;
                }
                return false;
            }

            boolean flag = super.hurt(source, amount);
            if (flag) { this.hurtMarked = true; }
            return flag;
        }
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
        boolean isSSJG = form == 6;
        boolean isSSJB = form == 7;
        boolean isUI = form >= 8;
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

        // [FIX 1] AURA TĨNH LẶNG VĨNH VIỄN CHO UI (GIỐNG ẢNH 2 NHƯNG ÍT HƠN)
        if (isUI && !this.entityData.get(IS_CHARGING_KI)) {
            // Render hạt bạc xung quanh cơ thể liên tục (Chỉ Visual, không sát thương)
            for (int i = 0; i < 3; i++) { // Rất ít hạt để không bị rối mắt
                double angle = this.random.nextDouble() * Math.PI * 2;
                double radius = 0.4 + this.random.nextDouble() * 0.4; // Ôm sát cơ thể
                double offsetX = Math.cos(angle) * radius;
                double offsetZ = Math.sin(angle) * radius;
                double bodyHeight = this.random.nextDouble() * 2.2;

                org.joml.Vector3f uiColor = new org.joml.Vector3f(0.8f, 0.8f, 0.9f); // Màu Bạc/Trắng Xanh
                this.level().addParticle(new net.minecraft.core.particles.DustParticleOptions(uiColor, 1.0f),
                        this.getX() + offsetX, this.getY() + 0.2 + bodyHeight, this.getZ() + offsetZ, 0, 0.05, 0);

                if (this.random.nextFloat() < 0.05f) { // Chớp trắng nhỏ xíu bay lên
                    this.level().addParticle(ParticleTypes.END_ROD, this.getX() + offsetX, this.getY() + bodyHeight, this.getZ() + offsetZ, 0, 0.05, 0);
                }
            }
        }

        if (this.entityData.get(IS_UI_SIDESTEPPING)) {
            this.level().addParticle(ParticleTypes.CLOUD, this.getRandomX(1.0), this.getRandomY(), this.getRandomZ(1.0), 0, 0, 0);
            this.level().addParticle(new net.minecraft.core.particles.DustParticleOptions(new org.joml.Vector3f(0.8f, 0.8f, 0.8f), 1.0f), this.getRandomX(1.0), this.getRandomY(), this.getRandomZ(1.0), 0, 0, 0);
        }

        if (this.entityData.get(IS_CASTING_KI_SPHERE)) {
            for (int i = 0; i < 15; i++) {
                double angle1 = this.random.nextDouble() * Math.PI * 2;
                double angle2 = this.random.nextDouble() * Math.PI * 2;
                double radius = 1.0;
                double x = radius * Math.sin(angle1) * Math.cos(angle2);
                double y = radius * Math.sin(angle1) * Math.sin(angle2);
                double z = radius * Math.cos(angle1);

                this.level().addParticle(ParticleTypes.SOUL_FIRE_FLAME,
                        this.getX() + x, this.getY() + 1.2 + y, this.getZ() + z, 0, 0, 0);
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

                if (isSSJ1 || isSSJ2 || isSSJ3 || isSSJ4 || isSSJG || isSSJB || isUI) {
                    double maxChargeHeight = (isSSJ3 || isSSJ4 || isSSJG || isSSJB || isUI) ? 8.5 : (isSSJ2 ? 6.5 : 3.5);
                    double heightOffset = this.random.nextDouble() * maxChargeHeight;

                    org.joml.Vector3f colorCharge;
                    if (isSSJ4) {
                        boolean isRedAura = this.entityData.get(IS_AURA_RED);
                        colorCharge = isRedAura ? new org.joml.Vector3f(0.7f, 0.0f, 0.05f) : new org.joml.Vector3f(1.0f, 0.5f, 0.0f);
                    } else if (isSSJG) {
                        colorCharge = new org.joml.Vector3f(0.9f, 0.1f, 0.3f);
                    } else if (isSSJB) {
                        colorCharge = new org.joml.Vector3f(0.1f, 0.6f, 1.0f);
                    } else if (isUI) {
                        colorCharge = new org.joml.Vector3f(0.8f, 0.8f, 0.9f);
                    } else {
                        colorCharge = new org.joml.Vector3f(1.0f, 0.95f, 0.1f);
                    }

                    if (isSSJ4 && this.entityData.get(IS_AURA_RED) && this.random.nextFloat() < 0.2f) {
                        this.level().addParticle(new net.minecraft.core.particles.DustParticleOptions(new org.joml.Vector3f(0.1f, 0.1f, 0.1f), 2.5f),
                                this.getX() + offsetX, this.getY() + 0.2 + heightOffset, this.getZ() + offsetZ, 0, 0, 0);
                    } else if (isSSJG || isSSJB || isUI) {
                        this.level().addParticle(new net.minecraft.core.particles.DustParticleOptions(colorCharge, 2.5f),
                                this.getX() + offsetX, this.getY() + 0.2 + heightOffset, this.getZ() + offsetZ, 0, 0, 0);
                        if(this.random.nextFloat() < 0.2f) this.level().addParticle(ParticleTypes.END_ROD, this.getX() + offsetX, this.getY() + heightOffset, this.getZ() + offsetZ, 0, 0.1, 0);
                        if(this.random.nextFloat() < 0.1f && !isUI) this.level().addParticle(ParticleTypes.SOUL_FIRE_FLAME, this.getX() + offsetX, this.getY() + heightOffset, this.getZ() + offsetZ, 0, 0.1, 0);
                        if (isUI && this.random.nextFloat() < 0.05f) this.level().addParticle(ParticleTypes.FIREWORK, this.getX() + offsetX, this.getY() + heightOffset, this.getZ() + offsetZ, 0, 0, 0);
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
            if (isSSJ1 || isSSJ2 || isSSJ3 || isSSJ4 || isSSJG || isSSJB || isUI) {
                double auraRadius = (isSSJ3 || isSSJ4 || isSSJG || isSSJB || isUI) ? 0.9 : (isSSJ2 ? 0.7 : 0.6);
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
                    } else if (isSSJG) {
                        colorAura = new org.joml.Vector3f(0.9f, 0.1f, 0.3f);
                    } else if (isSSJB) {
                        colorAura = new org.joml.Vector3f(0.1f, 0.6f, 1.0f);
                    } else if (isUI) {
                        colorAura = new org.joml.Vector3f(0.8f, 0.8f, 0.9f);
                    } else {
                        colorAura = new org.joml.Vector3f(1.0f, 0.95f, 0.0f);
                    }

                    if (isSSJ4 && this.entityData.get(IS_AURA_RED) && this.random.nextFloat() < 0.2f) {
                        this.level().addParticle(new net.minecraft.core.particles.DustParticleOptions(new org.joml.Vector3f(0.1f, 0.1f, 0.1f), 1.8f),
                                this.getX() + offsetX, this.getY() + 0.2 + bodyHeight, this.getZ() + offsetZ, 0, 0, 0);
                    } else if (isSSJG || isSSJB) {
                        this.level().addParticle(new net.minecraft.core.particles.DustParticleOptions(colorAura, 1.8f),
                                this.getX() + offsetX, this.getY() + 0.2 + bodyHeight, this.getZ() + offsetZ, 0, 0, 0);
                        if(this.random.nextFloat() < 0.1f) this.level().addParticle(ParticleTypes.END_ROD, this.getX() + offsetX, this.getY() + bodyHeight, this.getZ() + offsetZ, 0, 0.1, 0);
                        if(this.random.nextFloat() < 0.05f) this.level().addParticle(ParticleTypes.REVERSE_PORTAL, this.getX() + offsetX*2, this.getY() + bodyHeight, this.getZ() + offsetZ*2, 0, 0, 0);
                    } else if (!isUI) { // UI có particle tĩnh lặng riêng biệt bên trên rồi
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

        // ... Các phần Kaioken và Genkidama giữ nguyên ...
        if (kaiokenLvl > 0 && !this.entityData.get(IS_CHARGING_KI) && !this.entityData.get(IS_CHARGING_KAIOKEN) && !this.entityData.get(IS_CASTING_DRAGON_FIST)) {
            float scale = (kaiokenLvl >= 20) ? 1.5F : 1.0F;
            int count = (kaiokenLvl >= 20) ? 15 : 8;

            if (isSSJB) {
                scale *= 1.4F;
                count += 12;
            }

            for (int i = 0; i < count; i++) {
                double angle = this.random.nextDouble() * Math.PI * 2;
                double auraRadius = (isSSJB ? 1.2 : 0.8) * scale;
                double radius = 0.5 + this.random.nextDouble() * auraRadius;

                double offsetX = Math.cos(angle) * radius;
                double offsetZ = Math.sin(angle) * radius;
                double bodyHeight = this.random.nextDouble() * 3.0;

                org.joml.Vector3f redAuraColor = new org.joml.Vector3f(1.0f, 0.05f, 0.05f);

                this.level().addParticle(new net.minecraft.core.particles.DustParticleOptions(redAuraColor, 2.5f * scale),
                        this.getX() + offsetX, this.getY() + 0.2 + bodyHeight, this.getZ() + offsetZ, 0, 0.05, 0);

                if (this.random.nextFloat() < 0.15f) {
                    this.level().addParticle(ParticleTypes.END_ROD, this.getX() + offsetX, this.getY() + bodyHeight, this.getZ() + offsetZ, 0, 0.2, 0);
                }
                if (this.random.nextFloat() < 0.1f) {
                    this.level().addParticle(ParticleTypes.FLAME, this.getX() + offsetX, this.getY() + bodyHeight, this.getZ() + offsetZ, 0, 0.1, 0);
                }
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
            boolean isRedKame = form == 5 && this.entityData.get(IS_KAME_RED);

            for (int i = 0; i < 5; i++) {
                if (isRedKame) {
                    this.level().addParticle(new net.minecraft.core.particles.DustParticleOptions(new org.joml.Vector3f(1.0f, 0.1f, 0.1f), 2.0f), this.getX(), this.getEyeY() - 0.5, this.getZ(), 0, 0, 0);
                    this.level().addParticle(ParticleTypes.FLAME, this.getX(), this.getEyeY() - 0.5, this.getZ(), 0, 0, 0);
                } else {
                    this.level().addParticle(ParticleTypes.SOUL_FIRE_FLAME, this.getX(), this.getEyeY() - 0.5, this.getZ(), 0, 0, 0);
                }
            }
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
                    goku.entityData.get(IS_CASTING_DRAGON_FIST) ||
                    goku.entityData.get(IS_CASTING_KI_SPHERE);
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
        private double genkiTargetY = 0;
        private boolean sidestepLeft = false;

        // Bổ sung thêm 4 Skill Tối Thượng cho MUI
        private enum State {
            IDLE, MELEE, KI_BLAST, BARRAGE, KI_SPHERE, KAME, SOLAR, GENKI_DAMA,
            METEOR_SMASH, DRAGON_FIST, GOD_BIND, INVISIBLE_STRIKE, TIME_STOP, SUSANOO,
            OMNISLASH, INVISIBLE_FLURRY, COMBO_AERIAL, COMBO_PINBALL, COMBO_EXECUTION, COMBO_RUSH
        }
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
            goku.entityData.set(IS_CASTING_KI_SPHERE, false);
            goku.entityData.set(IS_CASTING_GOD_BIND, false);
            currentState = State.IDLE;
        }

        @Override
        public void tick() {
            LivingEntity target = goku.getTarget();
            if (target == null) return;

            if (currentState != State.GENKI_DAMA && currentState != State.GOD_BIND && currentState != State.INVISIBLE_STRIKE && currentState != State.SUSANOO && currentState != State.OMNISLASH) {
                goku.getLookControl().setLookAt(target, 60.0F, 60.0F);
            }

            double distSq = goku.distanceToSqr(target);
            int form = goku.entityData.get(FORM_LEVEL);
            float tpChance = form >= 2 ? 0.20f : 0.12f;

            // [ĐÃ CẬP NHẬT] Thêm State.COMBO_RUSH vào để Goku không bị nhảy lung tung khi đang đấm
            if (currentState != State.GENKI_DAMA && currentState != State.DRAGON_FIST && currentState != State.GOD_BIND && currentState != State.INVISIBLE_STRIKE && currentState != State.TIME_STOP && currentState != State.SUSANOO && currentState != State.OMNISLASH && currentState != State.INVISIBLE_FLURRY && currentState != State.COMBO_RUSH && !isHighAltitudeAttack && goku.getRandom().nextFloat() < tpChance) {
                performInstantTransmission(target, distSq);
            }

            if (currentState == State.IDLE) { chooseNextAction(distSq); }
            else { executeState(target, distSq); }
        }

        private void chooseNextAction(double distSq) {
            float chance = goku.getRandom().nextFloat();
            LivingEntity target = goku.getTarget();
            int form = goku.entityData.get(FORM_LEVEL);

            this.isAirCombat = goku.getRandom().nextFloat() < 0.5f || target.getY() > goku.getY() + 2;
            this.isHighAltitudeAttack = false;

            // CHIA ĐỀU TỈ LỆ: 25% Đánh thường - 25% Combo - 25% Bắn Ki - 25% Đặc biệt
            if (chance < 0.25f) {
                // 1. ĐÁNH THƯỜNG (MELEE) - 25%
                if (form >= 8 && distSq > 100.0D && goku.getRandom().nextBoolean()) {
                    currentState = State.INVISIBLE_STRIKE; // UI/MUI ở xa thì thỉnh thoảng xài lướt tàng hình tới đấm
                } else {
                    currentState = State.MELEE;
                }
            }
            else if (chance < 0.50f) {
                // 2. COMBO (25%) - Đã thêm COMBO_RUSH
                float comboChance = goku.getRandom().nextFloat();
                if (comboChance < 0.25f) currentState = State.COMBO_AERIAL;
                else if (comboChance < 0.50f) currentState = State.COMBO_PINBALL;
                else if (comboChance < 0.75f) currentState = State.COMBO_EXECUTION;
                else currentState = State.COMBO_RUSH;
            }
            else if (chance < 0.75f) {
                // 3. SKILL BẮN KI (25%)
                float kiChance = goku.getRandom().nextFloat();
                if (kiChance < 0.40f) currentState = State.BARRAGE;
                else if (kiChance < 0.70f) currentState = State.KI_SPHERE;
                else currentState = State.KI_BLAST;
            }
            else {
                // 4. SKILL ĐẶC BIỆT (25%)
                float specialChance = goku.getRandom().nextFloat();
                if (form >= 9) { // MUI
                    if (specialChance < 0.25f) currentState = State.TIME_STOP;
                    else if (specialChance < 0.50f) currentState = State.SUSANOO;
                    else if (specialChance < 0.75f) currentState = State.OMNISLASH;
                    else currentState = State.INVISIBLE_FLURRY;
                } else if (form >= 7) { // God, Blue, UI
                    if (specialChance < 0.30f) currentState = State.GOD_BIND;
                    else if (specialChance < 0.60f) currentState = State.KAME;
                    else if (goku.onGround() && specialChance < 0.80f) currentState = State.GENKI_DAMA;
                    else currentState = State.METEOR_SMASH;
                } else { // Base, SSJ1 -> SSJ4
                    if (specialChance < 0.40f) currentState = State.KAME;
                    else if (goku.onGround() && specialChance < 0.65f) currentState = State.GENKI_DAMA;
                    else if (specialChance < 0.80f) currentState = State.SOLAR;
                    else currentState = State.METEOR_SMASH;
                }
            }

            // Gắn cờ để AI thỉnh thoảng bay vút lên cao khi dùng chiêu bắn Ki
            if ((currentState == State.KAME || currentState == State.BARRAGE || currentState == State.KI_BLAST || currentState == State.KI_SPHERE)
                    && goku.getRandom().nextFloat() < 0.40f) {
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

        // HÀM TẠO HIỆU ỨNG KHI ĐẤM TRÚNG ĐÍCH
        private void spawnPunchEffect(LivingEntity target, int form) {
            if (goku.level().isClientSide) return;
            ServerLevel sl = (ServerLevel) goku.level();

            double hitY = target.getY() + target.getBbHeight() / 2.0; // Đấm ngay giữa ngực mục tiêu

            // 1. Hiệu ứng chém xé gió
            sl.sendParticles(ParticleTypes.SWEEP_ATTACK, target.getX(), hitY, target.getZ(), 1, 0, 0, 0, 0);

            // 2. Tia lửa chí mạng bay tung tóe
            sl.sendParticles(ParticleTypes.CRIT, target.getX(), hitY, target.getZ(), 10, 0.5, 0.5, 0.5, 0.2);

            // 3. Bụi năng lượng nổ ra theo màu của Form
            org.joml.Vector3f punchColor;
            if (form >= 8) punchColor = new org.joml.Vector3f(1.0f, 1.0f, 1.0f); // Bạc/Trắng cho UI/MUI
            else if (form == 7) punchColor = new org.joml.Vector3f(0.1f, 0.6f, 1.0f); // Xanh Blue
            else if (form == 6) punchColor = new org.joml.Vector3f(0.9f, 0.1f, 0.3f); // Đỏ God
            else if (form == 5) punchColor = new org.joml.Vector3f(1.0f, 0.0f, 0.1f); // Đỏ SSJ4
            else punchColor = new org.joml.Vector3f(1.0f, 0.9f, 0.1f); // Vàng SSJ1,2,3

            sl.sendParticles(new net.minecraft.core.particles.DustParticleOptions(punchColor, 2.0f),
                    target.getX(), hitY, target.getZ(), 15, 0.5, 0.5, 0.5, 0.15);
        }

        private void executeState(LivingEntity target, double distSq) {
            stateTicks++;
            int form = goku.getTierLevel();

            // [ĐÃ CẬP NHẬT] Thêm COMBO_RUSH để MUI không xài lướt Sidestep lúc đang đấm liên hoàn
            if (form >= 8 && currentState != State.GENKI_DAMA && currentState != State.DRAGON_FIST && currentState != State.GOD_BIND && currentState != State.INVISIBLE_STRIKE && currentState != State.SUSANOO && currentState != State.TIME_STOP && currentState != State.OMNISLASH && currentState != State.INVISIBLE_FLURRY && currentState != State.COMBO_RUSH) {
                if (stateTicks % 5 == 1 && goku.getRandom().nextFloat() < 0.7f && distSq < 100.0D) {
                    double angle = Math.toRadians(sidestepLeft ? 90.0 : -90.0);
                    sidestepLeft = !sidestepLeft;
                    Vec3 dir = target.position().subtract(goku.position()).normalize();
                    goku.setDeltaMovement((dir.x * Math.cos(angle) - dir.z * Math.sin(angle)) * 0.8D, 0, (dir.x * Math.sin(angle) + dir.z * Math.cos(angle)) * 0.8D);
                    goku.getEntityData().set(IS_UI_SIDESTEPPING, true);
                } else if (stateTicks % 5 == 0) {
                    goku.getEntityData().set(IS_UI_SIDESTEPPING, false);
                }
            }

            switch (currentState) {
                // ==========================================================
                // 1. LIÊN HOÀN KIAI TỪ XA (INVISIBLE FLURRY)
                // ==========================================================
                case INVISIBLE_FLURRY:
                    if (stateTicks == 1) {
                        goku.getNavigation().stop();
                        goku.setDeltaMovement(0,0,0);
                        // Goku giơ tay lên vận khí tĩnh lặng
                        ((ServerLevel)goku.level()).sendParticles(ParticleTypes.CLOUD, goku.getX(), goku.getY() + 1, goku.getZ(), 10, 0.5, 0.5, 0.5, 0.05);
                    }

                    // Kéo dài 2 giây (40 ticks), đấm liên tục mỗi 4 ticks (Tổng cộng 10 hit)
                    if (stateTicks <= 40 && stateTicks % 4 == 0) {
                        // Tính sát thương x1.5 lần cú đấm thường
                        float flurryDmg = (float)goku.getAttributeValue(Attributes.ATTACK_DAMAGE) * 1.5F;
                        target.hurt(goku.level().damageSources().generic(), flurryDmg);

                        // Hất văng liên tục lùi ra sau
                        Vec3 pushDir = target.position().subtract(goku.position()).normalize();
                        target.setDeltaMovement(pushDir.x * 1.5D, 0.3D, pushDir.z * 1.5D); // Văng mạnh
                        target.hasImpulse = true;

                        goku.playSound(hniht203.dragonball.dragonballmod.Dragonballmod.MUI_PUNCH.get(), 2.0F, 1.0F);

                        // Tiếng đấm trầm đục và nổ khói trực tiếp trên cơ thể nạn nhân
                        goku.level().playSound(null, target.blockPosition(), SoundEvents.GENERIC_EXPLODE, net.minecraft.sounds.SoundSource.HOSTILE, 3.0F, 1.5F);
                        ((ServerLevel)goku.level()).sendParticles(ParticleTypes.EXPLOSION, target.getX(), target.getY() + 1.0, target.getZ(), 2, 0.5, 0.5, 0.5, 0);
                        ((ServerLevel)goku.level()).sendParticles(ParticleTypes.FLASH, target.getX(), target.getY() + 1.0, target.getZ(), 1, 0, 0, 0, 0);
                    }

                    if (stateTicks >= 40) {
                        currentState = State.IDLE;
                    }
                    break;

                // ==========================================================
                // 2. NGƯNG ĐỌNG THỜI GIAN (TIME STOP)
                // ==========================================================
                case TIME_STOP:
                    if (stateTicks == 1) {
                        goku.getNavigation().stop();
                        goku.playSound(SoundEvents.WARDEN_ROAR, 10.0F, 0.5F); // Tiếng rống u ám

                        // Tối sầm màn hình và đóng băng mọi thứ bán kính 50 blocks
                        List<LivingEntity> freezeList = goku.level().getEntitiesOfClass(LivingEntity.class, goku.getBoundingBox().inflate(50.0D));
                        for (LivingEntity e : freezeList) {
                            if (e != goku) {
                                e.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 60, 0, false, false)); // Mù lòa
                                e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 255, false, false)); // Đóng băng cứng
                                e.addEffect(new MobEffectInstance(MobEffects.JUMP, 60, 128, false, false)); // Cấm nhảy
                            }
                        }
                    }

                    if (stateTicks > 1 && stateTicks < 40) {
                        // Goku đi bộ từ từ tản bộ về phía mục tiêu cực ngầu
                        goku.getNavigation().moveTo(target, 0.3D);
                        ((ServerLevel)goku.level()).sendParticles(new net.minecraft.core.particles.DustParticleOptions(new org.joml.Vector3f(0.1f, 0.1f, 0.1f), 2.0f), goku.getX(), goku.getY(), goku.getZ(), 5, 0.5, 0, 0.5, 0);
                    }

                    if (stateTicks == 40) {
                        goku.playSound(SoundEvents.LIGHTNING_BOLT_THUNDER, 10.0F, 1.5F);
                        List<LivingEntity> killList = goku.level().getEntitiesOfClass(LivingEntity.class, goku.getBoundingBox().inflate(50.0D));
                        for (LivingEntity e : killList) {
                            if (e != goku && !(e instanceof IDragonBallCharacter)) {
                                // Sát thương cực lớn
                                e.hurt(goku.damageSources().magic(), (float)goku.getAttributeValue(Attributes.ATTACK_DAMAGE) * 10.0F);
                                e.setDeltaMovement(0, 1.5, 0); // Văng lên trời
                                ((ServerLevel)goku.level()).sendParticles(ParticleTypes.EXPLOSION_EMITTER, e.getX(), e.getY() + 1, e.getZ(), 2, 0, 0, 0, 0);
                            }
                        }
                        currentState = State.IDLE;
                    }
                    break;

                // ==========================================================
                // 3. BẢN THỂ THẦN LINH (SUSANOO) - Sát thương ngang Genkidama
                // ==========================================================
                case SUSANOO:
                    if (stateTicks == 1) {
                        goku.getNavigation().stop();
                        goku.setNoGravity(true);
                        goku.teleportTo(goku.getX(), goku.getY() + 10.0, goku.getZ()); // Bay lên trời
                        goku.playSound(SoundEvents.ENDER_DRAGON_GROWL, 20.0F, 0.5F);
                    }

                    if (stateTicks < 50) {
                        goku.setDeltaMovement(0, 0.05, 0); // Trôi nhẹ
                        // Vẽ Ảo ảnh khổng lồ (Susanoo Bạc)
                        for(int i = 0; i < 60; i++) {
                            double angle = goku.getRandom().nextDouble() * Math.PI * 2;
                            double radius = 4.0 + goku.getRandom().nextDouble() * 2.0; // Bọc ngoài 4-6 blocks
                            double hY = goku.getRandom().nextDouble() * 15.0; // Cao 15 blocks
                            ((ServerLevel)goku.level()).sendParticles(ParticleTypes.END_ROD,
                                    goku.getX() + Math.cos(angle)*radius, goku.getY() - 5.0 + hY, goku.getZ() + Math.sin(angle)*radius, 1, 0,0,0,0);
                        }
                    }

                    if (stateTicks == 50) {
                        // GIÁNG ĐÒN LONG QUYỀN KHỔNG LỒ XUỐNG ĐẤT
                        goku.setNoGravity(false);
                        goku.teleportTo(target.getX(), target.getY(), target.getZ()); // Nện trúng đích

                        goku.playSound(SoundEvents.GENERIC_EXPLODE, 20.0F, 0.5F);
                        goku.playSound(SoundEvents.LIGHTNING_BOLT_THUNDER, 20.0F, 0.5F);

                        // Sát thương chuẩn ngang ngửa Genki Dama (x25 power multiplier)
                        float susanooDamage = (float)goku.getAttributeValue(Attributes.ATTACK_DAMAGE) * 25.0F;

                        // Phá hủy 3 Chunks (Bán kính 48 blocks)
                        double smashRadius = 48.0D;
                        List<LivingEntity> smashed = goku.level().getEntitiesOfClass(LivingEntity.class, goku.getBoundingBox().inflate(smashRadius));
                        for (LivingEntity e : smashed) {
                            if (e != goku) {
                                e.hurt(goku.level().damageSources().generic(), susanooDamage);
                                e.setDeltaMovement((e.getX()-goku.getX())*0.2, 2.0, (e.getZ()-goku.getZ())*0.2);
                            }
                        }

                        // Vẽ sóng hủy diệt khổng lồ
                        for(int i = 0; i < 360; i += 2) {
                            double angle = Math.toRadians(i);
                            ((ServerLevel)goku.level()).sendParticles(ParticleTypes.EXPLOSION, goku.getX(), goku.getY()+1, goku.getZ(), 0, Math.cos(angle)*5.0, 0, Math.sin(angle)*5.0, 1.0);
                            ((ServerLevel)goku.level()).sendParticles(ParticleTypes.CLOUD, goku.getX(), goku.getY()+1, goku.getZ(), 0, Math.cos(angle)*6.0, 0, Math.sin(angle)*6.0, 1.0);
                        }

                        // Đào hố rải rác
                        for(int i = 0; i < 15; i++) {
                            double rx = goku.getX() + (goku.getRandom().nextDouble() - 0.5) * smashRadius * 1.5;
                            double rz = goku.getZ() + (goku.getRandom().nextDouble() - 0.5) * smashRadius * 1.5;
                            BlockPos smashPos = goku.level().getHeightmapPos(Heightmap.Types.MOTION_BLOCKING, BlockPos.containing(rx, goku.getY(), rz));
                            goku.createCrater(goku.level(), smashPos.below(), 5);
                        }

                        currentState = State.IDLE;
                    }
                    break;

                // ==========================================================
                // 4. VÔ ẢNH SÁT (OMNISLASH) - Chém toàn màn hình
                // ==========================================================
                case OMNISLASH:
                    if (stateTicks == 1) {
                        goku.getNavigation().stop();
                        // Tàng hình mất hút
                        ((ServerLevel)goku.level()).sendParticles(ParticleTypes.FLASH, goku.getX(), goku.getY() + 1, goku.getZ(), 15, 1, 1, 1, 0);
                        goku.playSound(SoundEvents.ENDERMAN_TELEPORT, 2.0F, 1.5F);
                        goku.teleportTo(goku.getX(), goku.getY() + 150.0, goku.getZ()); // Trốn tít trên trời
                        goku.setNoGravity(true);
                    }

                    if (stateTicks == 20) { // 1 giây sau
                        goku.setNoGravity(false);
                        goku.teleportTo(target.getX(), target.getY() + 5.0, target.getZ()); // Xuất hiện trên đầu
                        goku.playSound(SoundEvents.PLAYER_ATTACK_SWEEP, 10.0F, 0.5F); // Tiếng chém gió

                        // Chém vỡ mồm toàn bộ trong bán kính 40 blocks
                        List<LivingEntity> sliced = goku.level().getEntitiesOfClass(LivingEntity.class, target.getBoundingBox().inflate(40.0D));
                        for (LivingEntity e : sliced) {
                            if (e != goku) {
                                e.hurt(goku.damageSources().mobAttack(goku), (float)goku.getAttributeValue(Attributes.ATTACK_DAMAGE) * 5.0F);
                                // Hiệu ứng nhát chém trên từng mục tiêu
                                ((ServerLevel)goku.level()).sendParticles(ParticleTypes.SWEEP_ATTACK, e.getX(), e.getY() + 1.0, e.getZ(), 3, 0.5, 0.5, 0.5, 0);
                                ((ServerLevel)goku.level()).sendParticles(ParticleTypes.CRIT, e.getX(), e.getY() + 1.0, e.getZ(), 20, 0.5, 0.5, 0.5, 0.2);
                            }
                        }
                        currentState = State.IDLE;
                    }
                    break;

                // ==========================================================
                // 5. COMBO MỚI: ÁP SÁT ĐẤM LIÊN HOÀN (ĐỨNG YÊN TẠI CHỖ ĐẤM)
                // ==========================================================
                case COMBO_RUSH:
                    if (stateTicks == 1) {
                        goku.playSound(hniht203.dragonball.dragonballmod.Dragonballmod.GOKU_PUNCHES.get(), 3.0F, 1.0F);
                        // Dịch chuyển 1 lần duy nhất đến sát mặt mục tiêu (cách 1 block)
                        Vec3 dir = target.position().subtract(goku.position()).normalize();
                        goku.teleportTo(target.getX() - dir.x, target.getY(), target.getZ() - dir.z);
                    }

                    if (stateTicks < 60) {
                        int rushSpeed = (form >= 8) ? 3 : 6;

                        if (stateTicks % rushSpeed == 0) {
                            target.invulnerableTime = 0;
                            goku.doHurtTarget(target);
                            spawnPunchEffect(target, form); // [ĐÃ THÊM]

                            // Đẩy lùi địch 1 xíu, Goku dấn bước tiến lên 1 xíu -> Dính như sam!
                            Vec3 push = target.position().subtract(goku.position()).normalize();
                            target.setDeltaMovement(push.x * 0.2D, 0.05D, push.z * 0.2D);
                            goku.setDeltaMovement(push.x * 0.2D, 0, push.z * 0.2D);
                            target.hasImpulse = true;
                        }
                    }

                    if (stateTicks >= 60) {
                        // Cú chốt đẩy văng xa
                        Vec3 finalPush = target.position().subtract(goku.position()).normalize();
                        target.setDeltaMovement(finalPush.x * 1.5D, 0.5D, finalPush.z * 1.5D);
                        currentState = State.IDLE;
                    }
                    break;

                case INVISIBLE_STRIKE:
                    if (stateTicks == 1) {
                        goku.getNavigation().stop();
                        ((ServerLevel)goku.level()).sendParticles(ParticleTypes.FLASH, goku.getX(), goku.getY() + 1, goku.getZ(), 10, 0.5, 0.5, 0.5, 0.1);
                        goku.playSound(SoundEvents.ENDERMAN_TELEPORT, 1.0F, 1.5F);
                        Vec3 lookVec = goku.getLookAngle();
                        double frontX = target.getX() + lookVec.x * 1.5;
                        double frontZ = target.getZ() + lookVec.z * 1.5;
                        goku.teleportTo(frontX, target.getY(), frontZ);
                    }
                    if (stateTicks == 10) {
                        goku.playSound(SoundEvents.GENERIC_EXPLODE, 15.0F, 1.5F);
                        goku.doHurtTarget(target);
                        spawnPunchEffect(target, form); // [ĐÃ THÊM]

                        double dX = target.getX() - goku.getX();
                        double dZ = target.getZ() - goku.getZ();
                        target.setDeltaMovement(dX * 1.5D, 0.8D, dZ * 1.5D);
                        ((ServerLevel)goku.level()).sendParticles(ParticleTypes.CLOUD, goku.getX(), goku.getY() + 1, goku.getZ(), 30, 0.2, 0.2, 0.2, 0.05);
                        ((ServerLevel)goku.level()).sendParticles(ParticleTypes.FLASH, goku.getX(), goku.getY() + 1, goku.getZ(), 5, 0.5, 0.5, 0.5, 0.1);
                    }
                    if (stateTicks == 15) {
                        goku.teleportTo(target.getX() - goku.getLookAngle().x * 10.0, target.getY(), target.getZ() - goku.getLookAngle().z * 10.0);
                        currentState = State.IDLE;
                    }
                    break;

                case GOD_BIND:
                    if (stateTicks == 1) {
                        goku.getNavigation().stop();
                        goku.setDeltaMovement(0, 0, 0);
                        goku.playSound(SoundEvents.ELDER_GUARDIAN_CURSE, 1.0F, 1.0F);
                        goku.getEntityData().set(IS_CASTING_GOD_BIND, true);
                        target.setDeltaMovement(0, 2.5, 0);
                        target.hasImpulse = true;
                    }
                    if (stateTicks < 60) {
                        goku.getNavigation().stop();
                        goku.setDeltaMovement(0, 0, 0);
                        if (stateTicks >= 10) {
                            target.setDeltaMovement(0, 0, 0);
                            target.hasImpulse = true;
                            target.resetFallDistance();
                        }
                        target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 10, 255, false, false));
                        target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 10, 255, false, false));
                        target.addEffect(new MobEffectInstance(MobEffects.DIG_SLOWDOWN, 10, 255, false, false));
                        ((ServerLevel)goku.level()).sendParticles(ParticleTypes.ENCHANT, target.getX(), target.getY() + 1, target.getZ(), 5, 0.5, 0.5, 0.5, 0.1);

                        if (stateTicks == 15) { shootKiSphere(target); }
                        else if (stateTicks == 30) {
                            shootKi(target, true);
                            goku.playSound(hniht203.dragonball.dragonballmod.Dragonballmod.KAMEHAMEHA.get(), 5.0F, 1.0F);
                            goku.entityData.set(IS_KAME_RED, false);
                            goku.entityData.set(IS_CASTING_KAME, true);
                        } else if (stateTicks == 45) {
                            shootKame(target);
                            goku.entityData.set(IS_CASTING_KAME, false);
                        }
                    }
                    if (stateTicks >= 60) {
                        goku.getEntityData().set(IS_CASTING_GOD_BIND, false);
                        goku.entityData.set(IS_CASTING_KAME, false);
                        currentState = State.IDLE;
                    }
                    break;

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

                        float dfDamage = (float)goku.getAttributeValue(Attributes.ATTACK_DAMAGE) * (form >= 8 ? 15.0F : 8.0F);
                        target.hurt(goku.level().damageSources().generic(), dfDamage);

                        Vec3 dir = new Vec3(target.getX() - goku.getX(), 0, target.getZ() - goku.getZ()).normalize();
                        for (int i = 0; i < (form >= 8 ? 40 : 20); i++) {
                            goku.level().addParticle(ParticleTypes.EXPLOSION, target.getX() + (goku.random.nextDouble()-0.5)*2, target.getY() + 1.0, target.getZ() + (goku.random.nextDouble()-0.5)*2, 0, 0, 0);
                        }
                        goku.teleportTo(target.getX() + dir.x * 5.0, target.getY(), target.getZ() + dir.z * 5.0);
                        goku.level().explode(goku, target.getX(), target.getY() + 1.0, target.getZ(), (form >= 8 ? 6.0F : 4.0F), Level.ExplosionInteraction.NONE);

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
                            spawnPunchEffect(target, form); // [ĐÃ THÊM]
                            stateTicks = 20;
                        }
                    } else if (stateTicks == 30) {
                        goku.teleportTo(target.getX(), target.getY() + 2.5, target.getZ());
                        goku.playSound(hniht203.dragonball.dragonballmod.Dragonballmod.TELEPORT.get(), 1.0F, 1.0F);
                    } else if (stateTicks == 35) {
                        double dropSpeed = -2.0 - (goku.getTierLevel() * 0.5);
                        target.setDeltaMovement(0, dropSpeed, 0);
                        goku.playSound(hniht203.dragonball.dragonballmod.Dragonballmod.GOKU_PUNCH.get(), 2.0F, 0.5F);
                        target.fallDistance += 40.0F;
                    } else if (stateTicks > 35) {
                        double dropSpeed = -2.0 - (goku.getTierLevel() * 0.5);
                        target.setDeltaMovement(0, dropSpeed, 0);
                        if (target.onGround() || target.isInWater() || target.verticalCollision || stateTicks > 200) {
                            if (!goku.level().isClientSide && stateTicks <= 200) {
                                goku.createCrater(goku.level(), target.blockPosition(), form >= 8 ? 8 : 5);
                                goku.level().explode(goku, target.getX(), target.getY(), target.getZ(), form >= 8 ? 4.0F : 2.0F, Level.ExplosionInteraction.MOB);
                            }
                            currentState = State.IDLE;
                        }
                    }
                    break;

                case MELEE:
                    if (isAirCombat) {
                        Vec3 dir = new Vec3(target.getX() - goku.getX(), target.getY() + target.getEyeHeight() - goku.getY(), target.getZ() - goku.getZ());
                        if (dir.lengthSqr() > 1.0) goku.setDeltaMovement(dir.normalize().scale(0.8D));
                    } else {
                        if (stateTicks % 5 == 1 && form < 8) goku.getNavigation().moveTo(target, 1.6D);
                    }

                    if (comboTicks > 0 || distSq <= 7.0D || goku.getBoundingBox().inflate(0.5D).intersects(target.getBoundingBox())) {
                        comboTicks++;
                        if (comboTicks % 2 == 1) {
                            target.invulnerableTime = 0;
                            goku.doHurtTarget(target);
                            spawnPunchEffect(target, form); // [ĐÃ THÊM]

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
                    }
                    if(form < 8) goku.getNavigation().moveTo(target, 1.0D + (form * 0.1D));
                    if (stateTicks == 5) { shootKi(target, false); currentState = State.IDLE; }
                    break;

                case BARRAGE:
                    if (stateTicks == 1) {
                        if (isHighAltitudeAttack) { teleportHigh(target); goku.setDeltaMovement(0, 0, 0); }
                    }
                    if(form < 8) goku.getNavigation().moveTo(target, 1.0D + (form * 0.1D));
                    if (stateTicks % 2 == 0 && stateTicks <= 12) shootKi(target, true);
                    if (stateTicks > 15) currentState = State.IDLE;
                    break;

                case KI_SPHERE:
                    if (stateTicks == 1) {
                        if (isHighAltitudeAttack) { teleportHigh(target); goku.setDeltaMovement(0, 0, 0); }
                        goku.entityData.set(IS_CASTING_KI_SPHERE, true);
                    }
                    if(form < 8) goku.getNavigation().moveTo(target, 1.0D + (form * 0.1D));
                    if (stateTicks == 15) {
                        shootKiSphere(target);
                        goku.entityData.set(IS_CASTING_KI_SPHERE, false);
                        currentState = State.IDLE;
                    }
                    break;

                case KAME:
                    if (stateTicks == 1) {
                        if (isHighAltitudeAttack) { teleportHigh(target); goku.setDeltaMovement(0, 0, 0); }
                        goku.playSound(hniht203.dragonball.dragonballmod.Dragonballmod.KAMEHAMEHA.get(), 5.0F, 1.0F);
                        if (form == 5) {
                            goku.entityData.set(IS_KAME_RED, goku.random.nextBoolean());
                        } else {
                            goku.entityData.set(IS_KAME_RED, false);
                        }
                    }
                    if(form < 8) goku.getNavigation().moveTo(target, 1.0D + (form * 0.1D));
                    if (isAirCombat && !isHighAltitudeAttack && stateTicks == 1) goku.setDeltaMovement(0, 0.8, 0);
                    if (isAirCombat && stateTicks > 5) goku.setDeltaMovement(0, -0.02, 0);

                    if (form >= 6 && !goku.level().isClientSide) {
                        ((ServerLevel)goku.level()).sendParticles(ParticleTypes.REVERSE_PORTAL, goku.getX() + (goku.random.nextDouble()-0.5)*2, goku.getY() + 1.0, goku.getZ() + (goku.random.nextDouble()-0.5)*2, 10, 0.5, 0.5, 0.5, 0.1);
                    }
                    goku.entityData.set(IS_CASTING_KAME, true);
                    int castTime = (form >= 8) ? 15 : 25;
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
                        genkiTargetY = goku.getY() + 20.0 + goku.random.nextDouble() * 30.0;
                        goku.entityData.set(IS_CASTING_GENKI_DAMA, true);
                        goku.isGenkiInvulnerable = true;
                        goku.activeGenkiDamas.clear();
                        goku.playSound(hniht203.dragonball.dragonballmod.Dragonballmod.GENKIDAMA.get(), 100.0F, 1.0F);
                    }
                    goku.entityData.set(GENKI_DAMA_TICKS, stateTicks);

                    if (stateTicks < 80) {
                        if (goku.getY() < genkiTargetY) {
                            goku.setDeltaMovement(0, 0.8, 0);
                        } else {
                            goku.setDeltaMovement(0, 0, 0);
                            goku.setNoGravity(true);
                        }
                    } else if (stateTicks == 80) {
                        shootGenkiDama(target);
                        goku.setNoGravity(false);
                        goku.entityData.set(IS_CASTING_GENKI_DAMA, false);
                        goku.entityData.set(GENKI_DAMA_TICKS, 0);
                        currentState = State.IDLE;
                    }
                    break;

                // COMBO 1: KHÔNG TRUNG TRẢM
                case COMBO_AERIAL:
                    if (stateTicks == 1) { target.setDeltaMovement(0, 1.5, 0); target.hasImpulse = true; }
                    // Form cao đấm nhanh hơn (Form 9 = mỗi 5 tick, Form 1 = mỗi 10 tick)
                    int hitSpeed = (form >= 8) ? 5 : 10;
                    if (stateTicks % hitSpeed == 0 && stateTicks < 40) {
                        goku.teleportTo(target.getX(), target.getY()+1, target.getZ());
                        target.invulnerableTime = 0; // [FIX 1] Đảm bảo dính combo
                        goku.doHurtTarget(target);
                        spawnPunchEffect(target, form); // [ĐÃ THÊM]
                    }
                    if (stateTicks == 40) { target.setDeltaMovement(0, -3.0, 0); currentState = State.IDLE; }
                    break;

                // COMBO 2: ĐẤM BÓNG BÀN
                case COMBO_PINBALL:
                    int pSpeed = (form >= 8) ? 3 : 5;
                    if (stateTicks % pSpeed == 0 && stateTicks < 20) {
                        double angle = (stateTicks / pSpeed) * Math.PI / 2;
                        goku.teleportTo(target.getX() + Math.cos(angle)*2, target.getY(), target.getZ() + Math.sin(angle)*2);
                        target.invulnerableTime = 0; // [FIX 1]
                        goku.doHurtTarget(target);
                        spawnPunchEffect(target, form); // [ĐÃ THÊM]
                        target.setDeltaMovement(-Math.cos(angle)*1.5, 0.2, -Math.sin(angle)*1.5);
                    }
                    if (stateTicks > 25) currentState = State.IDLE;
                    break;

                case COMBO_EXECUTION:
                    if (stateTicks == 1) goku.getEntityData().set(IS_CASTING_GOD_BIND, true);
                    if (stateTicks == 20) { for(int i=0; i<3; i++) shootKi(target, true); }
                    if (stateTicks == 40) {
                        target.invulnerableTime = 0; // [FIX 1]
                        goku.doHurtTarget(target);
                        spawnPunchEffect(target, form); // [ĐÃ THÊM]
                        shootKame(target);
                        currentState = State.IDLE;
                    }
                    break;

                default: currentState = State.IDLE; break;
            }
        }

// CÁC HÀM CŨ BÊN DƯỚI TỰ ĐỘNG GIỮ NGUYÊN (performInstantTransmission, shootKi,...)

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
            if (form >= 6) speedMulti = 3.0F;

            blast.setDamageMultiplier(goku.getPowerMultiplier() * (form == 8 ? 2.0F : 1.0F));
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

        private void shootKiSphere(LivingEntity target) {
            int numSpheres = goku.random.nextBoolean() ? 1 : 2;
            int form = goku.entityData.get(FORM_LEVEL);
            float speedMulti = form >= 3 ? 2.5F : 1.5F;
            if (form >= 6) speedMulti = 3.5F;

            for (int i = 0; i < numSpheres; i++) {
                KiBlastEntity blast = new KiBlastEntity(goku.level(), goku);

                blast.setDamageMultiplier(goku.getPowerMultiplier() * (form == 8 ? 4.0F : 2.0F));

                double offsetX = (numSpheres == 2 && i == 1) ? 1.5 : 0.0;

                blast.shoot(target.getX() - goku.getX() + offsetX, target.getY(0.5D) - goku.getY(0.5D), target.getZ() - goku.getZ(), 3.5F * speedMulti, 0.0F);
                goku.level().addFreshEntity(blast);

                goku.activeKiSpheres.add(blast);
            }

            goku.playSound(SoundEvents.GENERIC_EXPLODE, 1.5F, 1.2F);
        }

        private void shootKame(LivingEntity target) {
            KamehamehaEntity beam = new KamehamehaEntity(goku.level(), goku);
            int form = goku.entityData.get(FORM_LEVEL);
            float speedMulti = form >= 3 ? 2.5F : 1.0F;
            if (form >= 6) speedMulti = 4.0F;

            float powerMulti = (form == 8) ? 30.0F : goku.getPowerMultiplier();
            if (form == 8) ((ServerLevel)goku.level()).sendParticles(ParticleTypes.CLOUD, goku.getX(), goku.getY() + 1, goku.getZ(), 30, 0.5, 0.5, 0.5, 0.0);

            beam.setDamageMultiplier(powerMulti);
            beam.shoot(target.getX() - goku.getX(), target.getY(0.5D) - goku.getY(0.5D), target.getZ() - goku.getZ(), 4.0F * (form == 8 ? 6.0F : speedMulti), 0.0F);
            goku.level().addFreshEntity(beam);
        }

        private void shootGenkiDama(LivingEntity target) {
            GenkiDamaEntity ball = new GenkiDamaEntity(goku.level(), goku);
            int form = goku.entityData.get(FORM_LEVEL);
            float speedMulti = form >= 2 ? 1.5F : 1.0F;
            if (form >= 6) speedMulti = 2.5F;

            ball.setDamageMultiplier(goku.getPowerMultiplier() * (form == 8 ? 3.0F : 1.0F));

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

            goku.activeGenkiDamas.add(ball);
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
                    goku.entityData.get(IS_CASTING_DRAGON_FIST) ||
                    goku.entityData.get(IS_CASTING_KI_SPHERE);
            if (isCasting) return false;

            if (goku.entityData.get(HAS_AURA)) return false;
            if (goku.kiChargeCooldown > 0) return false;

            float healthPct = goku.getHealth() / goku.getMaxHealth();
            if (healthPct <= 0.75f && !goku.used75Charge) return true;
            if (goku.getTarget() != null && goku.combatTimer >= 1200) return true;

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
                this.timer = (form >= 9) ? 140 : (form >= 4) ? 100 : 60;
            } else {
                this.timer = 40;
            }

            this.floatingBlocks.clear();

            if (!this.isInitialTransformation && goku.getHealth() / goku.getMaxHealth() <= 0.75f) {
                goku.used75Charge = true;
            }

            goku.entityData.set(IS_CHARGING_KI, true);

            if (this.isInitialTransformation) {
                if (form >= 9) {
                    goku.playSound(hniht203.dragonball.dragonballmod.Dragonballmod.OPENING_MUI.get(), 10.0F, 1.0F);
                    goku.playSound(hniht203.dragonball.dragonballmod.Dragonballmod.OPENING_MUI_2.get(), 10.0F, 1.0F);
                    goku.playSound(hniht203.dragonball.dragonballmod.Dragonballmod.sound_MUI_roar.get(), 10.0F, 1.0F);
                    goku.uiSoundDelay = 200;
                } else if (form == 8) {
                    goku.playSound(hniht203.dragonball.dragonballmod.Dragonballmod.OPENING_UI.get(), 10.0F, 1.0F);
                    goku.playSound(hniht203.dragonball.dragonballmod.Dragonballmod.OPENING_UI_2.get(), 10.0F, 1.0F);
                    goku.uiSoundDelay = 80;
                } else if (form >= 6) {
                    goku.playSound(hniht203.dragonball.dragonballmod.Dragonballmod.SSJ3.get(), 100.0F, 1.0F);
                    goku.playSound(hniht203.dragonball.dragonballmod.Dragonballmod.SSJG_REPEAT.get(), 10.0F, 1.0F);
                } else if (form == 5 || form == 4) {
                    goku.playSound(hniht203.dragonball.dragonballmod.Dragonballmod.SSJ3.get(), 100.0F, 1.0F);
                } else if (form == 3) {
                    goku.playSound(hniht203.dragonball.dragonballmod.Dragonballmod.SSJ2.get(), 100.0F, 1.0F);
                } else {
                    goku.playSound(hniht203.dragonball.dragonballmod.Dragonballmod.SSJ1.get(), 100.0F, 1.0F);
                }

                if (form < 8) {
                    goku.playSound(hniht203.dragonball.dragonballmod.Dragonballmod.GOKU_SCREAM_SSJ1.get(), 100.0F, 1.0F);
                }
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

                if (!goku.level().isClientSide) {
                    List<net.minecraft.world.entity.player.Player> players = goku.level().getEntitiesOfClass(net.minecraft.world.entity.player.Player.class, goku.getBoundingBox().inflate(64.0D));
                    for (net.minecraft.world.entity.player.Player p : players) {
                        // [ĐỘNG ĐẤT RUNG MÀN HÌNH] - Giữ nguyên lực giật cho phê
                        p.setDeltaMovement(p.getDeltaMovement().add(
                                (goku.random.nextDouble() - 0.5) * 0.2,
                                0.08,
                                (goku.random.nextDouble() - 0.5) * 0.2));
                        p.hasImpulse = true;
                        p.hurtMarked = true;
                    }
                    if (this.timer % 5 == 0) {
                        goku.playSound(SoundEvents.MINECART_RIDING, 3.0F, 0.5F);
                    }
                }

                // ==========================================================
                // [TINH CHỈNH LẠI SẤM SÉT - GIẢM TIẾNG ỒN CHẮN SOUND]
                // ==========================================================
                // Giảm tần suất đánh sét xuống giống như ban đầu để không bị spam tiếng nổ
                int lightningChance = Math.max(2, 10 - form);

                if (timer % lightningChance == 0 && goku.random.nextBoolean()) {
                    // Cho sét đánh xa ra một chút (bán kính nhân 12) để tiếng nổ vang vọng từ xa, không đập thẳng vào tai
                    int lightningRadius = form * 12;
                    net.minecraft.world.entity.LightningBolt lightning = EntityType.LIGHTNING_BOLT.create(goku.level());
                    if (lightning != null) {
                        lightning.moveTo(Vec3.atBottomCenterOf(goku.blockPosition().offset(
                                goku.random.nextInt(lightningRadius) - (lightningRadius / 2),
                                0,
                                goku.random.nextInt(lightningRadius) - (lightningRadius / 2))));
                        lightning.setVisualOnly(true); // Sét ảo ảnh, không phá block
                        goku.level().addFreshEntity(lightning);
                    }
                }

                // ... [ĐÁ BAY LƠ LỬNG + CỘT SÁNG MUI CŨ GIỮ NGUYÊN HOÀN HẢO] ...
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

                        if (topPos.equals(goku.blockPosition().below())) continue;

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

                if (form >= 9) {
                    for (int i = 0; i < 80; i++) {
                        double angle = goku.random.nextDouble() * 2 * Math.PI;
                        double radius = goku.random.nextDouble() * 2.5;
                        double offsetX = Math.cos(angle) * radius;
                        double offsetZ = Math.sin(angle) * radius;
                        double offsetY = goku.random.nextDouble() * 30.0;

                        org.joml.Vector3f beamColor = goku.random.nextBoolean() ?
                                new org.joml.Vector3f(1.0f, 1.0f, 1.0f) :
                                new org.joml.Vector3f(0.8f, 0.9f, 1.0f);

                        ((ServerLevel)goku.level()).sendParticles(new net.minecraft.core.particles.DustParticleOptions(beamColor, 4.0f),
                                goku.getX() + offsetX, goku.getY() + offsetY, goku.getZ() + offsetZ, 1, 0, 0, 0, 0);

                        if (goku.random.nextFloat() < 0.1f) {
                            ((ServerLevel)goku.level()).sendParticles(ParticleTypes.FLASH, goku.getX() + offsetX, goku.getY() + offsetY, goku.getZ() + offsetZ, 1, 0, 0, 0, 0);
                        }
                    }
                }
                else if (form >= 4) {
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
                        } else if (form == 6) {
                            domeColor = new org.joml.Vector3f(0.9f, 0.1f, 0.3f);
                        } else if (form == 7) {
                            domeColor = new org.joml.Vector3f(0.1f, 0.6f, 1.0f);
                        } else if (form == 8) {
                            domeColor = new org.joml.Vector3f(0.8f, 0.8f, 0.9f);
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
                goku.playSound(SoundEvents.LIGHTNING_BOLT_THUNDER, 10.0F, 0.5F);

                if (!goku.level().isClientSide) {
                    double swRadius = 1.5 + (currentForm * 0.2);

                    net.minecraft.core.particles.ParticleOptions p1;
                    net.minecraft.core.particles.ParticleOptions p2;

                    if (currentForm >= 8) {
                        p1 = ParticleTypes.CLOUD;
                        p2 = ParticleTypes.END_ROD;
                    } else if (currentForm == 7) {
                        p1 = ParticleTypes.SOUL_FIRE_FLAME;
                        p2 = ParticleTypes.SOUL;
                    } else if (currentForm == 6) {
                        p1 = ParticleTypes.FLAME;
                        p2 = ParticleTypes.DRAGON_BREATH;
                    } else if (currentForm == 5) {
                        if (goku.entityData.get(IS_AURA_RED)) {
                            p1 = ParticleTypes.FLAME;
                            p2 = ParticleTypes.SQUID_INK;
                        } else {
                            p1 = ParticleTypes.FLAME;
                            p2 = ParticleTypes.CAMPFIRE_COSY_SMOKE;
                        }
                    } else {
                        // SSJ1, 2, 3: Bắn ra sóng Lửa kết hợp sóng Khói bùng nổ (bay xa vút và đẹp hơn rất nhiều)
                        p1 = ParticleTypes.FLAME;
                        p2 = ParticleTypes.CLOUD;
                    }

                    for(int i = 0; i < 360; i += 4) {
                        double angle = Math.toRadians(i);
                        double px = Math.cos(angle);
                        double pz = Math.sin(angle);

                        ((ServerLevel)goku.level()).sendParticles(p1, goku.getX(), goku.getY() + 1, goku.getZ(), 0, px * swRadius, 0.1, pz * swRadius, 1.0);
                        ((ServerLevel)goku.level()).sendParticles(p2, goku.getX(), goku.getY() + 1, goku.getZ(), 0, px * (swRadius * 0.8), 0.2, pz * (swRadius * 0.8), 1.0);
                    }

                    ((ServerLevel)goku.level()).sendParticles(ParticleTypes.FLASH, goku.getX(), goku.getY() + 2, goku.getZ(), 10 * currentForm, 2.0, 2.0, 2.0, 0);
                    ((ServerLevel)goku.level()).sendParticles(ParticleTypes.EXPLOSION_EMITTER, goku.getX(), goku.getY() + 1, goku.getZ(), currentForm, 2.0, 2.0, 2.0, 0);
                }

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
            } else {
                goku.heal(goku.getMaxHealth() * 0.03F);
            }
        }
    }
}