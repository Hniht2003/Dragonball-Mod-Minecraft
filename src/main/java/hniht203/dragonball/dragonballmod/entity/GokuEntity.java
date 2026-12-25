package hniht203.dragonball.dragonballmod.entity;

import hniht203.dragonball.dragonballmod.fx.FxBudget;

import hniht203.dragonball.dragonballmod.entity.ai.ChargeKaiokenGoal;
import hniht203.dragonball.dragonballmod.skill.BlockBreaker;
import hniht203.dragonball.dragonballmod.entity.ai.ChargeKiGoal;
import hniht203.dragonball.dragonballmod.entity.ai.GokuCombatGoal;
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

public class GokuEntity extends BaseFighterEntity {
    public static final EntityDataAccessor<Integer> FORM_LEVEL = SynchedEntityData.defineId(GokuEntity.class, EntityDataSerializers.INT);
    public static final EntityDataAccessor<Boolean> IS_AURA_RED = SynchedEntityData.defineId(GokuEntity.class, EntityDataSerializers.BOOLEAN);
    public static final EntityDataAccessor<Boolean> IS_CHARGING_KI = SynchedEntityData.defineId(GokuEntity.class, EntityDataSerializers.BOOLEAN);
    public static final EntityDataAccessor<Boolean> IS_TRANSFORMING = SynchedEntityData.defineId(GokuEntity.class, EntityDataSerializers.BOOLEAN);
    public static final EntityDataAccessor<Boolean> IS_CASTING_KAME = SynchedEntityData.defineId(GokuEntity.class, EntityDataSerializers.BOOLEAN);
    public static final EntityDataAccessor<Boolean> IS_CASTING_SOLAR = SynchedEntityData.defineId(GokuEntity.class, EntityDataSerializers.BOOLEAN);
    public static final EntityDataAccessor<Boolean> IS_CASTING_DRAGON_FIST = SynchedEntityData.defineId(GokuEntity.class, EntityDataSerializers.BOOLEAN);
    public static final EntityDataAccessor<Boolean> HAS_AURA = SynchedEntityData.defineId(GokuEntity.class, EntityDataSerializers.BOOLEAN);
    public static final EntityDataAccessor<Integer> KAIOKEN_LEVEL = SynchedEntityData.defineId(GokuEntity.class, EntityDataSerializers.INT);
    public static final EntityDataAccessor<Boolean> IS_CHARGING_KAIOKEN = SynchedEntityData.defineId(GokuEntity.class, EntityDataSerializers.BOOLEAN);
    public static final EntityDataAccessor<Boolean> IS_CASTING_GENKI_DAMA = SynchedEntityData.defineId(GokuEntity.class, EntityDataSerializers.BOOLEAN);
    public static final EntityDataAccessor<Integer> GENKI_DAMA_TICKS = SynchedEntityData.defineId(GokuEntity.class, EntityDataSerializers.INT);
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
    private static final org.slf4j.Logger COMBAT_LOG = com.mojang.logging.LogUtils.getLogger();
    private int lastHitAnimTick = -100;
    private int lastCounterTick = -100;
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

    // ---------------- Hoạt ảnh (GeckoLib) ----------------
    @Override
    protected String getAnimId() { return "goku"; }

    /** Tư thế theo chiêu đang thi triển. Các cờ này đã được đồng bộ sang máy người chơi. */
    @Override
    protected String getPoseAnimation() {
        if (this.entityData.get(IS_TRANSFORMING) || this.entityData.get(IS_CHARGING_KI) || this.entityData.get(IS_CHARGING_KAIOKEN)) return "charge_ki";
        if (this.entityData.get(IS_CASTING_GENKI_DAMA)) return "genki_dama";
        if (this.entityData.get(IS_CASTING_KAME)) return "kamehameha";
        if (this.entityData.get(IS_CASTING_KI_SPHERE)) return "ki_sphere";
        if (this.entityData.get(IS_CASTING_DRAGON_FIST)) return "dragon_fist";
        if (this.entityData.get(IS_CASTING_GOD_BIND)) return "god_bind";
        if (this.entityData.get(IS_CASTING_SOLAR)) return "solar_flare";
        return null;
    }

    @Override
    protected boolean holdsLastFrame(String pose) { return !pose.equals("charge_ki"); }

    @Override
    public int getTierLevel() { return this.entityData.get(FORM_LEVEL); }

    @Override
    public int getMaxTierLevel() {
        return 9;
    }

    public void createCrater(Level level, BlockPos center, int radius) {
        if (level.isClientSide) return;
        // phá dần qua hàng đợi (không gây lag), chỉ lấy từ đáy hố lên cao 2 block
        BlockBreaker.queueSphere((ServerLevel) level, center, radius, 2, BlockBreaker.Mode.NORMAL);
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
        // Chỉ số lấy từ bảng FormStats.java (muốn chỉnh sức mạnh thì sửa bên đó)
        FormStats stats = FormStats.get(formLevel);
        double hp = stats.hp(); double damage = stats.damage(); double speed = stats.speed();
        double armor = stats.armor(); double toughness = stats.toughness();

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

        // Minecraft cắt cứng các chỉ số này, nên ta tự cắt trước cho rõ ràng
        this.getAttribute(Attributes.MAX_HEALTH).setBaseValue(Math.min(hp, FormStats.CAP_HP));
        this.getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(Math.min(damage, FormStats.CAP_DAMAGE));
        this.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(speed);
        this.getAttribute(Attributes.ARMOR).setBaseValue(Math.min(armor, FormStats.CAP_ARMOR));
        this.getAttribute(Attributes.ARMOR_TOUGHNESS).setBaseValue(Math.min(toughness, FormStats.CAP_TOUGHNESS));

        if (fullHeal) {
            this.setHealth((float) hp);
        }
    }

    public long getHpMultiplier(int form) {
        return FormStats.get(form).hpDisplayMultiplier();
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
                        this.level().explode(this, target.getX(), target.getY(), target.getZ(), 2.0F, Level.ExplosionInteraction.NONE);
                    }
                }
            }
        }
        return flag;
    }

    @Override
    protected net.minecraft.world.InteractionResult mobInteract(net.minecraft.world.entity.player.Player pPlayer, net.minecraft.world.InteractionHand pHand) {
        net.minecraft.world.item.ItemStack itemstack = pPlayer.getItemInHand(pHand);
        if (itemstack.is(net.minecraft.world.item.Items.BLAZE_ROD) && pPlayer.isCreative()) {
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
        this.targetSelector.addGoal(1, new HurtByTargetGoal(this).setAlertOthers()); // ai đánh Goku thì Goku đánh lại ngay
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, GokuEntity.class, false));
        this.targetSelector.addGoal(3, new NearestAttackableTargetGoal<>(this, IronGolem.class, false));
    }

    @Override
    public void tick() {
        if (!this.level().isClientSide && this.tickCount % 5 == 0) {
            // đồng bộ cho client biết đang chiến đấu -> bật thế boxing
            this.setAggressive(this.getTarget() != null && this.getTarget().isAlive());
        }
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
                    ((ServerLevel)this.level()).sendParticles(FxBudget.dust(new org.joml.Vector3f(0.0f, 0.6f, 1.0f), 5.0f), sphere.getX(), sphere.getY(), sphere.getZ(), 100, 2.0D, 2.0D, 2.0D, 0.5D);

                    this.playSound(SoundEvents.GENERIC_EXPLODE, 4.0F, 0.6F);
                    it.remove();
                } else {
                    ((ServerLevel)this.level()).sendParticles(ParticleTypes.SOUL_FIRE_FLAME, sphere.getX(), sphere.getY() + 0.2, sphere.getZ(), 15, 0.8D, 0.8D, 0.8D, 0.05D);
                    ((ServerLevel)this.level()).sendParticles(FxBudget.dust(new org.joml.Vector3f(0.2f, 0.8f, 1.0f), 3.5f), sphere.getX(), sphere.getY() + 0.2, sphere.getZ(), 10, 0.8D, 0.8D, 0.8D, 0.0D);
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
                            BlockBreaker.clearNow(this.level(), p);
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
                this.level().explode(this, this.getX(), this.getY(), this.getZ(), 2.0F, Level.ExplosionInteraction.NONE);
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
                        BlockBreaker.clearNow(this.level(), headPos);
                        BlockBreaker.clearNow(this.level(), headPos.above());
                        BlockBreaker.clearNow(this.level(), headPos.below());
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
        } else { GokuParticles.render(this); }
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (this.getY() < this.level().getMinBuildHeight()) {
            return false;
        }
        // PHẢN ĐÒN: bị ai đánh (tay, mũi tên, chiêu thức) thì khoá mục tiêu kẻ đó và đấm trả ngay
        if (!this.level().isClientSide && source.getEntity() instanceof LivingEntity retaliateTarget
                && retaliateTarget != this && retaliateTarget.isAlive()) {
            LivingEntity cur = this.getTarget();
            if (cur == null || !cur.isAlive() || (cur != retaliateTarget && this.distanceToSqr(retaliateTarget) < this.distanceToSqr(cur))) {
                this.setTarget(retaliateTarget);
            }
            if (this.getTarget() == retaliateTarget && this.tickCount - this.lastCounterTick > 15
                    && this.distanceToSqr(retaliateTarget) < 36.0D
                    && !this.entityData.get(IS_TRANSFORMING) && !this.entityData.get(IS_CHARGING_KI)) {
                this.lastCounterTick = this.tickCount;
                String[] counters = {"punch_r", "punch_l", "kick", "flurry"};
                this.playAction(counters[this.random.nextInt(counters.length)]);
                this.playSound(hniht203.dragonball.dragonballmod.Dragonballmod.HEAVY_PUNCH.get(), 1.0F, 1.0F);
                retaliateTarget.hurt(this.damageSources().mobAttack(this), (float) this.getAttributeValue(Attributes.ATTACK_DAMAGE));
                retaliateTarget.knockback(1.0D, retaliateTarget.getX() - this.getX(), retaliateTarget.getZ() - this.getZ());
            }
        }
        if (!this.level().isClientSide && this.tickCount - this.lastHitAnimTick > 8) {
            this.lastHitAnimTick = this.tickCount;
            this.playAction("hit"); // giật người khi bị đánh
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
                    ((ServerLevel)this.level()).sendParticles(FxBudget.dust(new org.joml.Vector3f(1.0f, 0.0f, 0.05f), 2.5f),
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

            if (skillMultiplier <= 1.2F) {
                // đòn đánh thường / combo: nhân theo cấu hình (mặc định 2.5) để thật sự vào máu
                skillMultiplier *= (float) (double) hniht203.dragonball.dragonballmod.config.DbConfig.MELEE_DAMAGE_SCALE.get();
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
                    this.playAction("fall");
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

            if (hniht203.dragonball.dragonballmod.config.DbConfig.DEBUG_COMBAT.get() && !this.level().isClientSide) {
                COMBAT_LOG.info("[COMBAT] {} -> {} : -{} HP ({} -> {}) skillMul={} diff={}",
                        source.getEntity().getName().getString(), this.getName().getString(), exactDamage, currentHealth, newHealth, skillMultiplier, diff);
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

}