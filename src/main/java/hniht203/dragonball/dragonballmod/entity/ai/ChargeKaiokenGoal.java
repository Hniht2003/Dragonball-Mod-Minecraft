package hniht203.dragonball.dragonballmod.entity.ai;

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

public class ChargeKaiokenGoal extends Goal {
    private final GokuEntity goku;
    private int timer;

    public ChargeKaiokenGoal(GokuEntity goku) { this.goku = goku; this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK)); }

    @Override
    public boolean canUse() {
        boolean isCasting = goku.getEntityData().get(IS_CASTING_KAME) ||
                goku.getEntityData().get(IS_CASTING_GENKI_DAMA) ||
                goku.getEntityData().get(IS_CASTING_SOLAR) ||
                goku.getEntityData().get(IS_CASTING_DRAGON_FIST) ||
                goku.getEntityData().get(IS_CASTING_KI_SPHERE);
        if (isCasting) return false;

        return goku.pendingKaiokenLevel > 0 && goku.getEntityData().get(KAIOKEN_LEVEL) < goku.pendingKaiokenLevel;
    }

    @Override
    public void start() {
        this.timer = 20;
        goku.getEntityData().set(IS_CHARGING_KAIOKEN, true);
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
        goku.getEntityData().set(IS_CHARGING_KAIOKEN, false);
        goku.activateKaioken(goku.pendingKaiokenLevel);
        goku.pendingKaiokenLevel = 0;
        goku.heal(goku.getMaxHealth() * 0.05F);
    }
}
