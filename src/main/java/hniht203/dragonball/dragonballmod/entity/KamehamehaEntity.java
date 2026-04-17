package hniht203.dragonball.dragonballmod.entity;

import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ThrowableItemProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import org.joml.Vector3f;

public class KamehamehaEntity extends ThrowableItemProjectile {
    public KamehamehaEntity(EntityType<? extends ThrowableItemProjectile> type, Level level) {
        super(type, level);
        this.setNoGravity(true);
    }

    public KamehamehaEntity(Level level, LivingEntity shooter) {
        super(hniht203.dragonball.dragonballmod.Dragonballmod.KAMEHAMEHA_ENTITY.get(), shooter, level);
        this.setNoGravity(true);
    }

    private float damageMultiplier = 1.0F;

    public void setDamageMultiplier(float multiplier) {
        this.damageMultiplier = multiplier;
    }

    @Override
    protected Item getDefaultItem() { return Items.SEA_LANTERN; } // Dùng Sea Lantern cho nó sáng xanh

    @Override
    public void tick() {
        super.tick();
        if (this.level().isClientSide) {
            // Màu Xanh Cyan đặc sáng
            Vector3f cyanColor = new Vector3f(0.0f, 1.0f, 1.0f);
            for (int i = 0; i < 50; i++) { // Tăng mật độ hạt lên 50
                double offsetX = (this.random.nextDouble() - 0.5) * 4.0; // Rộng hơn Ki Blast (4.0 so với 1.5)
                double offsetY = (this.random.nextDouble() - 0.5) * 4.0;
                double offsetZ = (this.random.nextDouble() - 0.5) * 4.0;

                this.level().addParticle(new net.minecraft.core.particles.DustParticleOptions(cyanColor, 5.0f),
                        this.getX() + offsetX, this.getY() + offsetY, this.getZ() + offsetZ, 0, 0, 0);

                // Hạt Flash tạo lõi trắng chói lòa
                if (i % 5 == 0) {
                    this.level().addParticle(net.minecraft.core.particles.ParticleTypes.FLASH,
                            this.getX(), this.getY(), this.getZ(), 0, 0, 0);
                }
            }
        }
    }

    @Override
    protected void onHit(HitResult result) {
        if (!this.level().isClientSide) {
            // Sát thương cực đại: 500 (250 tim) - Chết ngay lập tức hầu hết các mob
            // Đổi 500.0F gốc thành 500.0F nhân với hệ số của Goku
            float damage = 10000.0F * this.damageMultiplier;
            AABB area = this.getBoundingBox().inflate(8.0D); // Nổ lan 8 block
            this.level().getEntitiesOfClass(LivingEntity.class, area).forEach(e -> {
                if (e != this.getOwner()) e.hurt(this.damageSources().magic(), damage);
            });

            // Vụ nổ siêu lớn (Cấp độ 10 - Gấp đôi TNT)
            this.level().explode(this, this.getX(), this.getY(), this.getZ(), 10.0F, Level.ExplosionInteraction.MOB);
            this.discard();
        }
    }
}