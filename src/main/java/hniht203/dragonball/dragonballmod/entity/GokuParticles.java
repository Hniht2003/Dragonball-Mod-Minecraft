package hniht203.dragonball.dragonballmod.entity;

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

import static hniht203.dragonball.dragonballmod.entity.GokuEntity.*;

/** Hiệu ứng hạt (chỉ chạy phía người chơi/client) của Goku: aura, biến hình, chiêu thức. */
public final class GokuParticles {
    private GokuParticles() {}

    public static void render(GokuEntity goku) {
        int form = goku.getEntityData().get(FORM_LEVEL);
        boolean isSSJ1 = form == 2;
        boolean isSSJ2 = form == 3;
        boolean isSSJ3 = form == 4;
        boolean isSSJ4 = form == 5;
        boolean isSSJG = form == 6;
        boolean isSSJB = form == 7;
        boolean isUI = form >= 8;
        int kaiokenLvl = goku.getEntityData().get(KAIOKEN_LEVEL);

        if (isSSJ2 || isSSJ3) {
            float lightningChance = isSSJ3 ? 1.0f : 0.8f;
            if (goku.getRandom().nextFloat() < lightningChance) {
                int sparkCount = goku.getRandom().nextInt(isSSJ3 ? 8 : 5) + 3;
                for (int s = 0; s < sparkCount; s++) {
                    FxBudget.add(goku.level(), ParticleTypes.ELECTRIC_SPARK,
                            goku.getRandomX(isSSJ3 ? 1.6 : 1.3), goku.getRandomY() + 0.5, goku.getRandomZ(isSSJ3 ? 1.6 : 1.3), 0, 0, 0);
                }
            }
        }

        // [FIX 1] AURA TĨNH LẶNG VĨNH VIỄN CHO UI (GIỐNG ẢNH 2 NHƯNG ÍT HƠN)
        if (isUI && !goku.getEntityData().get(IS_CHARGING_KI)) {
            // Render hạt bạc xung quanh cơ thể liên tục (Chỉ Visual, không sát thương)
            for (int i = 0; i < 3; i++) { // Rất ít hạt để không bị rối mắt
                double angle = goku.getRandom().nextDouble() * Math.PI * 2;
                double radius = 0.4 + goku.getRandom().nextDouble() * 0.4; // Ôm sát cơ thể
                double offsetX = Math.cos(angle) * radius;
                double offsetZ = Math.sin(angle) * radius;
                double bodyHeight = goku.getRandom().nextDouble() * 2.2;

                org.joml.Vector3f uiColor = new org.joml.Vector3f(0.8f, 0.8f, 0.9f); // Màu Bạc/Trắng Xanh
                FxBudget.add(goku.level(), FxBudget.dust(uiColor, 1.0f),
                        goku.getX() + offsetX, goku.getY() + 0.2 + bodyHeight, goku.getZ() + offsetZ, 0, 0.05, 0);

                if (goku.getRandom().nextFloat() < 0.05f) { // Chớp trắng nhỏ xíu bay lên
                    FxBudget.add(goku.level(), ParticleTypes.END_ROD, goku.getX() + offsetX, goku.getY() + bodyHeight, goku.getZ() + offsetZ, 0, 0.05, 0);
                }
            }
        }

        if (goku.getEntityData().get(IS_UI_SIDESTEPPING)) {
            FxBudget.add(goku.level(), ParticleTypes.CLOUD, goku.getRandomX(1.0), goku.getRandomY(), goku.getRandomZ(1.0), 0, 0, 0);
            FxBudget.add(goku.level(), FxBudget.dust(new org.joml.Vector3f(0.8f, 0.8f, 0.8f), 1.0f), goku.getRandomX(1.0), goku.getRandomY(), goku.getRandomZ(1.0), 0, 0, 0);
        }

        if (goku.getEntityData().get(IS_CASTING_KI_SPHERE)) {
            for (int i = 0; i < 15; i++) {
                double angle1 = goku.getRandom().nextDouble() * Math.PI * 2;
                double angle2 = goku.getRandom().nextDouble() * Math.PI * 2;
                double radius = 1.0;
                double x = radius * Math.sin(angle1) * Math.cos(angle2);
                double y = radius * Math.sin(angle1) * Math.sin(angle2);
                double z = radius * Math.cos(angle1);

                FxBudget.add(goku.level(), ParticleTypes.SOUL_FIRE_FLAME,
                        goku.getX() + x, goku.getY() + 1.2 + y, goku.getZ() + z, 0, 0, 0);
            }
        }

        if (goku.getEntityData().get(IS_CASTING_DRAGON_FIST)) {
            double time = goku.tickCount * 0.8;
            for (int j = 0; j < 2; j++) {
                double offsetAngle = j * Math.PI;
                double radius = 1.0 + (goku.tickCount % 30) * 0.05;
                double x = Math.cos(time + offsetAngle) * radius;
                double z = Math.sin(time + offsetAngle) * radius;
                double y = (goku.tickCount % 30) * 0.1;

                FxBudget.add(goku.level(), FxBudget.dust(new org.joml.Vector3f(1.0f, 0.8f, 0.0f), 2.5f),
                        goku.getX() + x, goku.getY() + y, goku.getZ() + z, 0, 0.2, 0);
            }
            FxBudget.add(goku.level(), ParticleTypes.END_ROD, goku.getRandomX(1.5), goku.getRandomY(), goku.getRandomZ(1.5), 0, 0.3, 0);
            FxBudget.add(goku.level(), ParticleTypes.FLAME, goku.getRandomX(1.0), goku.getRandomY(), goku.getRandomZ(1.0), 0, 0.1, 0);
        }

        if (goku.getEntityData().get(IS_CHARGING_KI)) {
            for (int i = 0; i < 40; i++) {
                double angle = goku.getRandom().nextDouble() * Math.PI * 2;
                double radius = 0.5 + goku.getRandom().nextDouble() * 0.8;
                double offsetX = Math.cos(angle) * radius;
                double offsetZ = Math.sin(angle) * radius;

                if (isSSJ1 || isSSJ2 || isSSJ3 || isSSJ4 || isSSJG || isSSJB || isUI) {
                    double maxChargeHeight = (isSSJ3 || isSSJ4 || isSSJG || isSSJB || isUI) ? 8.5 : (isSSJ2 ? 6.5 : 3.5);
                    double heightOffset = goku.getRandom().nextDouble() * maxChargeHeight;

                    org.joml.Vector3f colorCharge;
                    if (isSSJ4) {
                        boolean isRedAura = goku.getEntityData().get(IS_AURA_RED);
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

                    if (isSSJ4 && goku.getEntityData().get(IS_AURA_RED) && goku.getRandom().nextFloat() < 0.2f) {
                        FxBudget.add(goku.level(), FxBudget.dust(new org.joml.Vector3f(0.1f, 0.1f, 0.1f), 2.5f),
                                goku.getX() + offsetX, goku.getY() + 0.2 + heightOffset, goku.getZ() + offsetZ, 0, 0, 0);
                    } else if (isSSJG || isSSJB || isUI) {
                        FxBudget.add(goku.level(), FxBudget.dust(colorCharge, 2.5f),
                                goku.getX() + offsetX, goku.getY() + 0.2 + heightOffset, goku.getZ() + offsetZ, 0, 0, 0);
                        if(goku.getRandom().nextFloat() < 0.2f) FxBudget.add(goku.level(), ParticleTypes.END_ROD, goku.getX() + offsetX, goku.getY() + heightOffset, goku.getZ() + offsetZ, 0, 0.1, 0);
                        if(goku.getRandom().nextFloat() < 0.1f && !isUI) FxBudget.add(goku.level(), ParticleTypes.SOUL_FIRE_FLAME, goku.getX() + offsetX, goku.getY() + heightOffset, goku.getZ() + offsetZ, 0, 0.1, 0);
                        if (isUI && goku.getRandom().nextFloat() < 0.05f) FxBudget.add(goku.level(), ParticleTypes.FIREWORK, goku.getX() + offsetX, goku.getY() + heightOffset, goku.getZ() + offsetZ, 0, 0, 0);
                    } else {
                        FxBudget.add(goku.level(), FxBudget.dust(colorCharge, 2.5f),
                                goku.getX() + offsetX, goku.getY() + 0.2 + heightOffset, goku.getZ() + offsetZ, 0, 0, 0);
                    }
                } else {
                    double heightOffset = goku.getRandom().nextDouble() * 3.5;
                    FxBudget.add(goku.level(), ParticleTypes.END_ROD, goku.getX() + offsetX, goku.getY() + 0.2 + heightOffset, goku.getZ() + offsetZ, 0, 0, 0);
                }
            }
        }

        if (goku.getEntityData().get(HAS_AURA) && !goku.getEntityData().get(IS_CHARGING_KI) && !goku.getEntityData().get(IS_CHARGING_KAIOKEN) && !goku.getEntityData().get(IS_CASTING_DRAGON_FIST)) {
            if (isSSJ1 || isSSJ2 || isSSJ3 || isSSJ4 || isSSJG || isSSJB || isUI) {
                double auraRadius = (isSSJ3 || isSSJ4 || isSSJG || isSSJB || isUI) ? 0.9 : (isSSJ2 ? 0.7 : 0.6);
                for (int i = 0; i < 8; i++) {
                    double angle = goku.getRandom().nextDouble() * Math.PI * 2;
                    double radius = 0.5 + goku.getRandom().nextDouble() * auraRadius;
                    double offsetX = Math.cos(angle) * radius;
                    double offsetZ = Math.sin(angle) * radius;
                    double bodyHeight = goku.getRandom().nextDouble() * 2.8;

                    org.joml.Vector3f colorAura;
                    if (isSSJ4) {
                        boolean isRedAura = goku.getEntityData().get(IS_AURA_RED);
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

                    if (isSSJ4 && goku.getEntityData().get(IS_AURA_RED) && goku.getRandom().nextFloat() < 0.2f) {
                        FxBudget.add(goku.level(), FxBudget.dust(new org.joml.Vector3f(0.1f, 0.1f, 0.1f), 1.8f),
                                goku.getX() + offsetX, goku.getY() + 0.2 + bodyHeight, goku.getZ() + offsetZ, 0, 0, 0);
                    } else if (isSSJG || isSSJB) {
                        FxBudget.add(goku.level(), FxBudget.dust(colorAura, 1.8f),
                                goku.getX() + offsetX, goku.getY() + 0.2 + bodyHeight, goku.getZ() + offsetZ, 0, 0, 0);
                        if(goku.getRandom().nextFloat() < 0.1f) FxBudget.add(goku.level(), ParticleTypes.END_ROD, goku.getX() + offsetX, goku.getY() + bodyHeight, goku.getZ() + offsetZ, 0, 0.1, 0);
                        if(goku.getRandom().nextFloat() < 0.05f) FxBudget.add(goku.level(), ParticleTypes.REVERSE_PORTAL, goku.getX() + offsetX*2, goku.getY() + bodyHeight, goku.getZ() + offsetZ*2, 0, 0, 0);
                    } else if (!isUI) { // UI có particle tĩnh lặng riêng biệt bên trên rồi
                        FxBudget.add(goku.level(), FxBudget.dust(colorAura, 1.8f),
                                goku.getX() + offsetX, goku.getY() + 0.2 + bodyHeight, goku.getZ() + offsetZ, 0, 0, 0);
                    }
                }

                if (isSSJ1 && goku.getRandom().nextFloat() < 0.1f) {
                    FxBudget.add(goku.level(), ParticleTypes.ELECTRIC_SPARK, goku.getRandomX(1.0), goku.getRandomY(), goku.getRandomZ(1.0), 0, 0, 0);
                }

            } else {
                for (int i = 0; i < 4; i++) {
                    double angle = goku.getRandom().nextDouble() * Math.PI * 2;
                    double radius = 0.5 + goku.getRandom().nextDouble() * 0.5;
                    double offsetX = Math.cos(angle) * radius;
                    double offsetZ = Math.sin(angle) * radius;
                    double velocityY = 0.2 + goku.getRandom().nextDouble() * 0.5;
                    FxBudget.add(goku.level(), ParticleTypes.END_ROD, goku.getX() + offsetX, goku.getY() + 0.2, goku.getZ() + offsetZ, 0, velocityY, 0);
                }
            }
        }

        // ... Các phần Kaioken và Genkidama giữ nguyên ...
        if (kaiokenLvl > 0 && !goku.getEntityData().get(IS_CHARGING_KI) && !goku.getEntityData().get(IS_CHARGING_KAIOKEN) && !goku.getEntityData().get(IS_CASTING_DRAGON_FIST)) {
            float scale = (kaiokenLvl >= 20) ? 1.5F : 1.0F;
            int count = (kaiokenLvl >= 20) ? 15 : 8;

            if (isSSJB) {
                scale *= 1.4F;
                count += 12;
            }

            for (int i = 0; i < count; i++) {
                double angle = goku.getRandom().nextDouble() * Math.PI * 2;
                double auraRadius = (isSSJB ? 1.2 : 0.8) * scale;
                double radius = 0.5 + goku.getRandom().nextDouble() * auraRadius;

                double offsetX = Math.cos(angle) * radius;
                double offsetZ = Math.sin(angle) * radius;
                double bodyHeight = goku.getRandom().nextDouble() * 3.0;

                org.joml.Vector3f redAuraColor = new org.joml.Vector3f(1.0f, 0.05f, 0.05f);

                FxBudget.add(goku.level(), FxBudget.dust(redAuraColor, 2.5f * scale),
                        goku.getX() + offsetX, goku.getY() + 0.2 + bodyHeight, goku.getZ() + offsetZ, 0, 0.05, 0);

                if (goku.getRandom().nextFloat() < 0.15f) {
                    FxBudget.add(goku.level(), ParticleTypes.END_ROD, goku.getX() + offsetX, goku.getY() + bodyHeight, goku.getZ() + offsetZ, 0, 0.2, 0);
                }
                if (goku.getRandom().nextFloat() < 0.1f) {
                    FxBudget.add(goku.level(), ParticleTypes.FLAME, goku.getX() + offsetX, goku.getY() + bodyHeight, goku.getZ() + offsetZ, 0, 0.1, 0);
                }
            }
        }

        if (goku.getEntityData().get(IS_CHARGING_KAIOKEN)) {
            for (int i = 0; i < 15; i++) {
                double offsetX = (goku.getRandom().nextDouble() - 0.5) * 2.0;
                double offsetY = goku.getRandom().nextDouble() * 3.0;
                double offsetZ = (goku.getRandom().nextDouble() - 0.5) * 2.0;
                FxBudget.add(goku.level(), FxBudget.dust(new org.joml.Vector3f(1.0f, 0.1f, 0.1f), 2.0f),
                        goku.getX() + offsetX, goku.getY() + offsetY, goku.getZ() + offsetZ, 0, -0.1, 0);
                if (i % 3 == 0) FxBudget.add(goku.level(), ParticleTypes.FLAME, goku.getX() + offsetX, goku.getY() + offsetY, goku.getZ() + offsetZ, 0, 0.05, 0);
            }
        }

        if (goku.getEntityData().get(IS_CASTING_GENKI_DAMA)) {
            int ticks = goku.getEntityData().get(GENKI_DAMA_TICKS);
            double radius = Math.min(12.0, (ticks / 100.0) * 12.0);

            for (int i = 0; i < 6; i++) {
                double dx = (goku.getRandom().nextDouble() - 0.5) * 30.0;
                double dz = (goku.getRandom().nextDouble() - 0.5) * 30.0;
                FxBudget.add(goku.level(), ParticleTypes.ENCHANT, goku.getX() + dx, goku.getY(), goku.getZ() + dz, 0, 2.0, 0);
            }

            org.joml.Vector3f blueColor = new org.joml.Vector3f(0.2f, 0.8f, 1.0f);
            for (int i = 0; i < 40; i++) {
                double angle1 = goku.getRandom().nextDouble() * Math.PI * 2;
                double angle2 = goku.getRandom().nextDouble() * Math.PI * 2;
                double x = radius * Math.sin(angle1) * Math.cos(angle2);
                double y = radius * Math.sin(angle1) * Math.sin(angle2);
                double z = radius * Math.cos(angle1);

                FxBudget.add(goku.level(), FxBudget.dust(blueColor, 4.0f),
                        goku.getX() + x, goku.getY() + radius + 1.0 + y, goku.getZ() + z, 0, 0, 0);
            }
        }

        if (goku.getEntityData().get(IS_CASTING_SOLAR)) {
            for (int i = 0; i < 10; i++) FxBudget.add(goku.level(), ParticleTypes.FLASH, goku.getRandomX(1.0), goku.getRandomY() + 1.0, goku.getRandomZ(1.0), 0, 0, 0);
        }

        if (goku.getEntityData().get(IS_CASTING_KAME)) {
            boolean isRedKame = form == 5 && goku.getEntityData().get(IS_KAME_RED);

            for (int i = 0; i < 5; i++) {
                if (isRedKame) {
                    FxBudget.add(goku.level(), FxBudget.dust(new org.joml.Vector3f(1.0f, 0.1f, 0.1f), 2.0f), goku.getX(), goku.getEyeY() - 0.5, goku.getZ(), 0, 0, 0);
                    FxBudget.add(goku.level(), ParticleTypes.FLAME, goku.getX(), goku.getEyeY() - 0.5, goku.getZ(), 0, 0, 0);
                } else {
                    FxBudget.add(goku.level(), ParticleTypes.SOUL_FIRE_FLAME, goku.getX(), goku.getEyeY() - 0.5, goku.getZ(), 0, 0, 0);
                }
            }
        }
    }
}
