package hniht203.dragonball.dragonballmod.entity;

import hniht203.dragonball.dragonballmod.fx.FxBudget;

import hniht203.dragonball.dragonballmod.skill.BlockBreaker;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ThrowableItemProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import org.joml.Vector3f;

import java.util.List;

public class KiBlastEntity extends ThrowableItemProjectile {
    private float damageMultiplier = 1.0F;

    public void setDamageMultiplier(float multiplier) {
        this.damageMultiplier = multiplier;
    }

    // 1. Tạo biến đánh dấu quả đạn siêu cấp
    private boolean isSuper = false;
    // 1. THÊM BIẾN NÀY ĐỂ ĐÁNH DẤU KI LIÊN HOÀN
    private boolean isBarrage = false;

    public void setSuper(boolean isSuper) { this.isSuper = isSuper; }
    public void setBarrage(boolean isBarrage) { this.isBarrage = isBarrage; }

    public KiBlastEntity(EntityType<? extends ThrowableItemProjectile> type, Level level) {
        super(type, level);
    }

    public KiBlastEntity(Level level, LivingEntity shooter) {
        super(hniht203.dragonball.dragonballmod.Dragonballmod.KI_BLAST.get(), shooter, level);
        // Tắt trọng lực để chưởng bay thẳng tắp như tia laser
        this.setNoGravity(true);
    }

    @Override
    protected Item getDefaultItem() {
        return Items.RAW_GOLD;
    }

    @Override
    protected void onHit(HitResult result) {
        if (!this.level().isClientSide) {
            // 2. TỰ ĐỘNG X3 CHỈ SỐ NẾU LÀ QUẢ ĐẠN SIÊU CẤP
            float multiplier = this.damageMultiplier;
            if (isBarrage) {
                multiplier *= 0.8F;
            }

            float directDamage = 5000.0F * multiplier; // Trúng đích: 300 máu (150 tim)
            float splashDamage = 2500.0F * multiplier;  // Nổ lan: 150 máu (75 tim)
            double explosionRadius = 5.0D * (isSuper ? 1.5D : 1.0D) * (isBarrage ? 0.8D : 1.0D); // Nổ to hơn 1.5 lần

            AABB boundingBox = this.getBoundingBox().inflate(explosionRadius);
            List<LivingEntity> nearbyEntities = this.level().getEntitiesOfClass(LivingEntity.class, boundingBox);
            LivingEntity shooter = this.getOwner() instanceof LivingEntity owner ? owner : null;

            for (LivingEntity entity : nearbyEntities) {
                if (entity == shooter) continue;
                if (result instanceof EntityHitResult entityHit && entityHit.getEntity() == entity) {
                    entity.hurt(this.damageSources().mobProjectile(this, shooter), directDamage);
                } else {
                    entity.hurt(this.damageSources().explosion(this, shooter), splashDamage);
                }
            }

            // Hiệu ứng hình ảnh nổ to hơn nếu là Super Ki
            float explosionPower = isSuper ? 6.0F : 2.5F;
            this.level().explode(this, this.getX(), this.getY(), this.getZ(), explosionPower, Level.ExplosionInteraction.NONE);
            BlockBreaker.queueSphere((ServerLevel) this.level(), this.blockPosition(), isSuper ? 5 : 3, BlockBreaker.Mode.NORMAL);
            this.discard();
        }
    }

    // 3. Cho quả chưởng to hơn và đẹp hơn khi là Super Ki
    @Override
    public void tick() {
        super.tick();
        if (!this.level().isClientSide && this.tickCount > 60) { this.discard(); return; }
        if (this.level().isClientSide) {
            Vector3f yellowAura = new Vector3f(1.0f, 0.8f, 0.0f);
            // Nếu là Super, tạo nhiều hạt hơn gấp đôi
            int particleCount = isSuper ? 12 : 6;
            float particleSize = (isSuper ? 5.0f : 2.5f) * (isBarrage ? 0.8f : 1.0f);

            for (int i = 0; i < particleCount; i++) {
                double spread = (isSuper ? 2.5 : 1.2) * (isBarrage ? 0.8 : 1.0);
                double offsetX = (this.random.nextDouble() - 0.5) * spread;
                double offsetY = (this.random.nextDouble() - 0.5) * spread;
                double offsetZ = (this.random.nextDouble() - 0.5) * spread;

                // Hiển thị hạt
                FxBudget.add(this.level(), FxBudget.dust(yellowAura, particleSize),
                        this.getX() + offsetX, this.getY() + offsetY, this.getZ() + offsetZ, 0, 0, 0);
            }
        }
    }

}