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

public class ChargeKiGoal extends Goal {
    private final GokuEntity goku;
    private int timer;
    private boolean isInitialTransformation;
    private List<net.minecraft.world.entity.item.FallingBlockEntity> floatingBlocks = new ArrayList<>();

    public ChargeKiGoal(GokuEntity goku) { this.goku = goku; this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK)); }

    @Override
    public boolean canUse() {
        if (goku.getEntityData().get(IS_CHARGING_KI)) return false;
        if (goku.getEntityData().get(IS_TRANSFORMING)) return true;

        boolean isCasting = goku.getEntityData().get(IS_CASTING_KAME) ||
                goku.getEntityData().get(IS_CASTING_GENKI_DAMA) ||
                goku.getEntityData().get(IS_CASTING_SOLAR) ||
                goku.getEntityData().get(IS_CASTING_DRAGON_FIST) ||
                goku.getEntityData().get(IS_CASTING_KI_SPHERE);
        if (isCasting) return false;

        if (goku.getEntityData().get(HAS_AURA)) return false;
        if (goku.kiChargeCooldown > 0) return false;

        float healthPct = goku.getHealth() / goku.getMaxHealth();
        if (healthPct <= 0.75f && !goku.used75Charge) return true;
        if (goku.getTarget() != null && goku.combatTimer >= 1200) return true;

        return false;
    }

    @Override
    public void start() {
        this.isInitialTransformation = goku.getEntityData().get(IS_TRANSFORMING);
        int form = goku.getEntityData().get(FORM_LEVEL);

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

        goku.getEntityData().set(IS_CHARGING_KI, true);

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

        int form = goku.getEntityData().get(FORM_LEVEL);

        if (this.isInitialTransformation) {

            if (!goku.level().isClientSide) {
                List<net.minecraft.world.entity.player.Player> players = goku.level().getEntitiesOfClass(net.minecraft.world.entity.player.Player.class, goku.getBoundingBox().inflate(64.0D));
                for (net.minecraft.world.entity.player.Player p : players) {
                    // [ĐỘNG ĐẤT RUNG MÀN HÌNH] - Giữ nguyên lực giật cho phê
                    p.setDeltaMovement(p.getDeltaMovement().add(
                            (goku.getRandom().nextDouble() - 0.5) * 0.2,
                            0.08,
                            (goku.getRandom().nextDouble() - 0.5) * 0.2));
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

            if (timer % lightningChance == 0 && goku.getRandom().nextBoolean()) {
                // Cho sét đánh xa ra một chút (bán kính nhân 12) để tiếng nổ vang vọng từ xa, không đập thẳng vào tai
                int lightningRadius = form * 12;
                net.minecraft.world.entity.LightningBolt lightning = EntityType.LIGHTNING_BOLT.create(goku.level());
                if (lightning != null) {
                    lightning.moveTo(Vec3.atBottomCenterOf(goku.blockPosition().offset(
                            goku.getRandom().nextInt(lightningRadius) - (lightningRadius / 2),
                            0,
                            goku.getRandom().nextInt(lightningRadius) - (lightningRadius / 2))));
                    lightning.setVisualOnly(true); // Sét ảo ảnh, không phá block
                    goku.level().addFreshEntity(lightning);
                }
            }

            // ... [ĐÁ BAY LƠ LỬNG + CỘT SÁNG MUI CŨ GIỮ NGUYÊN HOÀN HẢO] ...
            int chunkCount = form - 1;
            int blockRadius = Math.min(chunkCount * 16, 40);   // giới hạn để không lật cả bản đồ
            int blocksPerTick = chunkCount * 3;

            if (timer > 5) {
                for (int i = 0; i < blocksPerTick && floatingBlocks.size() < 150; i++) {   // tối đa 150 khối bay
                    double angle = goku.getRandom().nextDouble() * 2 * Math.PI;
                    double r = Math.sqrt(goku.getRandom().nextDouble()) * blockRadius;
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
                        fakeBlock.setDeltaMovement(0, 0.1 + goku.getRandom().nextDouble() * 0.2, 0);
                        floatingBlocks.add(fakeBlock);
                    }
                }
            }

            if (timer % 2 == 0) {
                BlockPos pos = goku.blockPosition().below();
                BlockState ground = goku.level().getBlockState(pos);
                for (int i = 0; i < 5; i++) {
                    double dx = (goku.getRandom().nextDouble() - 0.5) * 12.0;
                    double dz = (goku.getRandom().nextDouble() - 0.5) * 12.0;
                    ((ServerLevel)goku.level()).sendParticles(new net.minecraft.core.particles.BlockParticleOption(ParticleTypes.BLOCK, ground),
                            goku.getX() + dx, goku.getY(), goku.getZ() + dz, 0, 0.0, 0.4 + goku.getRandom().nextDouble(), 0.0, 1.0);
                }
            }

            if (form >= 9) {
                for (int i = 0; i < 80; i++) {
                    double angle = goku.getRandom().nextDouble() * 2 * Math.PI;
                    double radius = goku.getRandom().nextDouble() * 2.5;
                    double offsetX = Math.cos(angle) * radius;
                    double offsetZ = Math.sin(angle) * radius;
                    double offsetY = goku.getRandom().nextDouble() * 30.0;

                    org.joml.Vector3f beamColor = goku.getRandom().nextBoolean() ?
                            new org.joml.Vector3f(1.0f, 1.0f, 1.0f) :
                            new org.joml.Vector3f(0.8f, 0.9f, 1.0f);

                    ((ServerLevel)goku.level()).sendParticles(FxBudget.dust(beamColor, 4.0f),
                            goku.getX() + offsetX, goku.getY() + offsetY, goku.getZ() + offsetZ, 1, 0, 0, 0, 0);

                    if (goku.getRandom().nextFloat() < 0.1f) {
                        ((ServerLevel)goku.level()).sendParticles(ParticleTypes.FLASH, goku.getX() + offsetX, goku.getY() + offsetY, goku.getZ() + offsetZ, 1, 0, 0, 0, 0);
                    }
                }
            }
            else if (form >= 4) {
                for (int i = 0; i < 30; i++) {
                    double phi = Math.acos(1.0 - 2.0 * goku.getRandom().nextDouble());
                    double theta = 2.0 * Math.PI * goku.getRandom().nextDouble();
                    double r = 4.5;
                    double dx = r * Math.sin(phi) * Math.cos(theta);
                    double dy = r * Math.sin(phi) * Math.sin(theta);
                    double dz = r * Math.cos(phi);

                    org.joml.Vector3f domeColor;
                    if (form == 5) {
                        boolean isRedAura = goku.getEntityData().get(IS_AURA_RED);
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

                    ((ServerLevel)goku.level()).sendParticles(FxBudget.dust(domeColor, 1.5f),
                            goku.getX() + dx, goku.getY() + 1.0 + dy, goku.getZ() + dz, 1, 0, 0, 0, 0);
                }
            }
        }
    }

    @Override
    public boolean canContinueToUse() { return this.timer > 0; }

    @Override
    public void stop() {
        goku.getEntityData().set(IS_CHARGING_KI, false);
        goku.getEntityData().set(HAS_AURA, true);
        goku.auraDuration = 0;

        int currentForm = goku.getEntityData().get(FORM_LEVEL);
        goku.updateStatsByForm(currentForm, false);

        goku.combatTimer = 0;
        goku.kiChargeCooldown = 20;

        if (this.isInitialTransformation) {
            goku.getEntityData().set(IS_TRANSFORMING, false);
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
                    if (goku.getEntityData().get(IS_AURA_RED)) {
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
                    Vec3 dir = new Vec3(b.getX() - goku.getX(), 0.5 + goku.getRandom().nextDouble(), b.getZ() - goku.getZ()).normalize().scale(1.5 + goku.getRandom().nextDouble() * 2.0);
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
