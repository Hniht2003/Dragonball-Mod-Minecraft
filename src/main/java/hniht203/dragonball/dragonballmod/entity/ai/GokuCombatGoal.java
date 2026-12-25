package hniht203.dragonball.dragonballmod.entity.ai;

import hniht203.dragonball.dragonballmod.fx.FxBudget;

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
import hniht203.dragonball.dragonballmod.entity.*;
import hniht203.dragonball.dragonballmod.skill.KiSkills;
import hniht203.dragonball.dragonballmod.skill.MovementSkills;

import static hniht203.dragonball.dragonballmod.entity.GokuEntity.*;

public class GokuCombatGoal extends Goal {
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
            goku.getEntityData().set(IS_CASTING_GENKI_DAMA, false);
            goku.getEntityData().set(GENKI_DAMA_TICKS, 0);
        }
        goku.getEntityData().set(IS_CASTING_DRAGON_FIST, false);
        goku.getEntityData().set(IS_CASTING_KAME, false);
        goku.getEntityData().set(IS_CASTING_SOLAR, false);
        goku.getEntityData().set(IS_CASTING_KI_SPHERE, false);
        goku.getEntityData().set(IS_CASTING_GOD_BIND, false);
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
        int form = goku.getEntityData().get(FORM_LEVEL);
        if (tpCooldown > 0) tpCooldown--;
        // Dịch chuyển: chủ yếu khi ở xa (>8 block), gần thì rất hiếm - trong phim chủ yếu là đấm nhau tại chỗ
        float tpChance = distSq > 64.0D ? (form >= 2 ? 0.10f : 0.06f) : (form >= 2 ? 0.02f : 0.012f);

        // [ĐÃ CẬP NHẬT] Thêm State.COMBO_RUSH vào để Goku không bị nhảy lung tung khi đang đấm
        if (currentState != State.GENKI_DAMA && currentState != State.DRAGON_FIST && currentState != State.GOD_BIND && currentState != State.INVISIBLE_STRIKE && currentState != State.TIME_STOP && currentState != State.SUSANOO && currentState != State.OMNISLASH && currentState != State.INVISIBLE_FLURRY && currentState != State.COMBO_RUSH && !isHighAltitudeAttack && tpCooldown <= 0 && goku.getRandom().nextFloat() < tpChance) {
            performInstantTransmission(target, distSq);
            tpCooldown = 50; // tối thiểu 2.5 giây giữa hai lần dịch chuyển
        }

        if (currentState == State.IDLE) { chooseNextAction(distSq); }
        else { executeState(target, distSq); }
    }

    private void chooseNextAction(double distSq) {
        float chance = goku.getRandom().nextFloat();
        LivingEntity target = goku.getTarget();
        int form = goku.getEntityData().get(FORM_LEVEL);

        this.isAirCombat = goku.getRandom().nextFloat() < 0.5f || target.getY() > goku.getY() + 2;
        this.isHighAltitudeAttack = false;

        // TỈ LỆ: 45% Đánh thường - 25% Combo (70% đấm chay) - 18% Bắn Ki - 12% Đặc biệt
        if (chance < 0.45f) {
            // 1. ĐÁNH THƯỜNG (MELEE) - 25%
            if (form >= 8 && distSq > 100.0D && goku.getRandom().nextBoolean()) {
                currentState = State.INVISIBLE_STRIKE; // UI/MUI ở xa thì thỉnh thoảng xài lướt tàng hình tới đấm
            } else {
                currentState = State.MELEE;
            }
        }
        else if (chance < 0.70f) {
            // 2. COMBO (25%) - Đã thêm COMBO_RUSH
            float comboChance = goku.getRandom().nextFloat();
            if (comboChance < 0.25f) currentState = State.COMBO_AERIAL;
            else if (comboChance < 0.50f) currentState = State.COMBO_PINBALL;
            else if (comboChance < 0.75f) currentState = State.COMBO_EXECUTION;
            else currentState = State.COMBO_RUSH;
        }
        else if (chance < 0.88f) {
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
                if (specialChance < 0.25f) currentState = State.GOD_BIND;
                else if (specialChance < 0.50f) currentState = State.KAME;
                else if (goku.onGround() && specialChance < 0.70f) currentState = State.GENKI_DAMA;
                else if (specialChance < 0.85f) currentState = State.DRAGON_FIST;
                else currentState = State.METEOR_SMASH;
            } else { // Base, SSJ1 -> SSJ4
                if (specialChance < 0.30f) currentState = State.KAME;
                else if (goku.onGround() && specialChance < 0.50f) currentState = State.GENKI_DAMA;
                else if (specialChance < 0.62f) currentState = State.SOLAR;
                else if (specialChance < 0.80f) currentState = State.DRAGON_FIST;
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

    /**
     * Tìm đường tốn CPU (mỗi lần tính tới ~1.900 ô vì tầm theo dõi 120 block),
     * nên chỉ tính lại mỗi 10 tick thay vì mỗi tick.
     */
    private void navTo(LivingEntity target, double speed) {
        if (stateTicks % 10 == 1) goku.getNavigation().moveTo(target, speed);
    }

    private int tpCooldown = 0;

    private void teleportHigh(LivingEntity target) {
        MovementSkills.teleportHigh(goku, target);
    }

    // HÀM TẠO HIỆU ỨNG KHI ĐẤM TRÚNG ĐÍCH
    private void spawnPunchEffect(LivingEntity target, int form) {
        if (goku.level().isClientSide) return;
        ServerLevel sl = (ServerLevel) goku.level();
        String[] punches = {"punch_r", "punch_l", "punch_r", "punch_l", "flurry", "kick", "kick_high", "spin_kick", "sweep_kick", "uppercut", "kick_flying"};
        goku.playAction(punches[goku.getRandom().nextInt(punches.length)]);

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

        sl.sendParticles(FxBudget.dust(punchColor, 2.0f),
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
                    navTo(target, 0.3D);
                    ((ServerLevel)goku.level()).sendParticles(FxBudget.dust(new org.joml.Vector3f(0.1f, 0.1f, 0.1f), 2.0f), goku.getX(), goku.getY(), goku.getZ(), 5, 0.5, 0, 0.5, 0);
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
                        goku.getEntityData().set(IS_KAME_RED, false);
                        goku.getEntityData().set(IS_CASTING_KAME, true);
                    } else if (stateTicks == 45) {
                        shootKame(target);
                        goku.getEntityData().set(IS_CASTING_KAME, false);
                    }
                }
                if (stateTicks >= 60) {
                    goku.getEntityData().set(IS_CASTING_GOD_BIND, false);
                    goku.getEntityData().set(IS_CASTING_KAME, false);
                    currentState = State.IDLE;
                }
                break;

            case DRAGON_FIST:
                if (stateTicks == 1) {
                    goku.getNavigation().stop();
                    goku.getEntityData().set(IS_CASTING_DRAGON_FIST, true);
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
                        ((ServerLevel)goku.level()).sendParticles(ParticleTypes.EXPLOSION, target.getX() + (goku.getRandom().nextDouble()-0.5)*2, target.getY() + 1.0, target.getZ() + (goku.getRandom().nextDouble()-0.5)*2, 1, 0, 0, 0, 0);
                    }
                    goku.teleportTo(target.getX() + dir.x * 5.0, target.getY(), target.getZ() + dir.z * 5.0);
                    goku.level().explode(goku, target.getX(), target.getY() + 1.0, target.getZ(), (form >= 8 ? 6.0F : 4.0F), Level.ExplosionInteraction.NONE);

                    goku.getEntityData().set(IS_CASTING_DRAGON_FIST, false);
                    goku.setNoGravity(false);
                    currentState = State.IDLE;
                }
                break;

            case METEOR_SMASH:
                if (stateTicks < 20) {
                    navTo(target, 1.8D);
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
                            goku.level().explode(goku, target.getX(), target.getY(), target.getZ(), form >= 8 ? 4.0F : 2.0F, Level.ExplosionInteraction.NONE);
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
                            goku.playSound(SoundEvents.PLAYER_ATTACK_SWEEP, 0.8F, 1.2F + goku.getRandom().nextFloat() * 0.3F);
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
                if(form < 8) navTo(target, 1.0D + (form * 0.1D));
                if (stateTicks == 5) { shootKi(target, false); currentState = State.IDLE; }
                break;

            case BARRAGE:
                if (stateTicks == 1) {
                    if (isHighAltitudeAttack) { teleportHigh(target); goku.setDeltaMovement(0, 0, 0); }
                }
                if(form < 8) navTo(target, 1.0D + (form * 0.1D));
                if (stateTicks % 2 == 0 && stateTicks <= 12) shootKi(target, true);
                if (stateTicks > 15) currentState = State.IDLE;
                break;

            case KI_SPHERE:
                if (stateTicks == 1) {
                    if (isHighAltitudeAttack) { teleportHigh(target); goku.setDeltaMovement(0, 0, 0); }
                    goku.getEntityData().set(IS_CASTING_KI_SPHERE, true);
                }
                if(form < 8) navTo(target, 1.0D + (form * 0.1D));
                if (stateTicks == 15) {
                    shootKiSphere(target);
                    goku.getEntityData().set(IS_CASTING_KI_SPHERE, false);
                    currentState = State.IDLE;
                }
                break;

            case KAME:
                if (stateTicks == 1) {
                    if (isHighAltitudeAttack) { teleportHigh(target); goku.setDeltaMovement(0, 0, 0); }
                    goku.playSound(hniht203.dragonball.dragonballmod.Dragonballmod.KAMEHAMEHA.get(), 5.0F, 1.0F);
                    if (form == 5) {
                        goku.getEntityData().set(IS_KAME_RED, goku.getRandom().nextBoolean());
                    } else {
                        goku.getEntityData().set(IS_KAME_RED, false);
                    }
                }
                if(form < 8) navTo(target, 1.0D + (form * 0.1D));
                if (isAirCombat && !isHighAltitudeAttack && stateTicks == 1) goku.setDeltaMovement(0, 0.8, 0);
                if (isAirCombat && stateTicks > 5) goku.setDeltaMovement(0, -0.02, 0);

                if (form >= 6 && !goku.level().isClientSide) {
                    ((ServerLevel)goku.level()).sendParticles(ParticleTypes.REVERSE_PORTAL, goku.getX() + (goku.getRandom().nextDouble()-0.5)*2, goku.getY() + 1.0, goku.getZ() + (goku.getRandom().nextDouble()-0.5)*2, 10, 0.5, 0.5, 0.5, 0.1);
                }
                goku.getEntityData().set(IS_CASTING_KAME, true);
                int castTime = (form >= 8) ? 15 : 25;
                if (stateTicks == castTime) { shootKame(target); goku.getEntityData().set(IS_CASTING_KAME, false); currentState = State.IDLE; }
                break;

            case SOLAR:
                if (isAirCombat) goku.setDeltaMovement(0, 0, 0);
                else if (stateTicks == 1) goku.getNavigation().stop();
                goku.getEntityData().set(IS_CASTING_SOLAR, true);
                if (stateTicks == 20) {
                    performSolarFlare(target);
                    goku.getEntityData().set(IS_CASTING_SOLAR, false);
                    currentState = State.IDLE;
                }
                break;

            case GENKI_DAMA:
                if (stateTicks == 1) {
                    goku.getNavigation().stop();
                    genkiTargetY = goku.getY() + 20.0 + goku.getRandom().nextDouble() * 30.0;
                    goku.getEntityData().set(IS_CASTING_GENKI_DAMA, true);
                    goku.isGenkiInvulnerable = true;
                    goku.activeGenkiDamas.clear();
                    goku.playSound(hniht203.dragonball.dragonballmod.Dragonballmod.GENKIDAMA.get(), 100.0F, 1.0F);
                }
                goku.getEntityData().set(GENKI_DAMA_TICKS, stateTicks);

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
                    goku.getEntityData().set(IS_CASTING_GENKI_DAMA, false);
                    goku.getEntityData().set(GENKI_DAMA_TICKS, 0);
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
        MovementSkills.instantTransmission(goku, target, distSq, isAirCombat);
    }

    private void shootKi(LivingEntity target, boolean isBarrage) {
        int form = goku.getEntityData().get(FORM_LEVEL);
        float speedMulti = form >= 3 ? 2.0F : 1.0F;
        if (form >= 6) speedMulti = 3.0F;
        float damageMulti = goku.getPowerMultiplier() * (form == 8 ? 2.0F : 1.0F);
        goku.playAction(goku.getRandom().nextBoolean() ? "ki_shot_1h" : "ki_shot_2h");
        KiSkills.shootKi(goku, target, isBarrage, damageMulti, speedMulti);
    }

    private void shootKiSphere(LivingEntity target) {
        int form = goku.getEntityData().get(FORM_LEVEL);
        float speedMulti = form >= 3 ? 2.5F : 1.5F;
        if (form >= 6) speedMulti = 3.5F;
        float damageMulti = goku.getPowerMultiplier() * (form == 8 ? 4.0F : 2.0F);
        int count = goku.getRandom().nextBoolean() ? 1 : 2;
        goku.activeKiSpheres.addAll(KiSkills.shootKiSphere(goku, target, count, damageMulti, speedMulti));
    }

    private void shootKame(LivingEntity target) {
        int form = goku.getEntityData().get(FORM_LEVEL);
        float speedMulti = form >= 3 ? 2.5F : 1.0F;
        if (form >= 6) speedMulti = 4.0F;

        float powerMulti = (form == 8) ? 30.0F : goku.getPowerMultiplier();
        if (form == 8) ((ServerLevel)goku.level()).sendParticles(ParticleTypes.CLOUD, goku.getX(), goku.getY() + 1, goku.getZ(), 30, 0.5, 0.5, 0.5, 0.0);

        KiSkills.shootKame(goku, target, powerMulti, form == 8 ? 6.0F : speedMulti);
    }

    private void shootGenkiDama(LivingEntity target) {
        int form = goku.getEntityData().get(FORM_LEVEL);
        float speedMulti = form >= 2 ? 1.5F : 1.0F;
        if (form >= 6) speedMulti = 2.5F;
        float damageMulti = goku.getPowerMultiplier() * (form == 8 ? 3.0F : 1.0F);
        goku.activeGenkiDamas.add(KiSkills.shootGenkiDama(goku, target, damageMulti, speedMulti, 15.0));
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
