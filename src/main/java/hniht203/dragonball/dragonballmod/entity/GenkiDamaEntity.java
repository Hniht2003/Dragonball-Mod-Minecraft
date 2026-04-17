package hniht203.dragonball.dragonballmod.entity;

import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ThrowableItemProjectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.HitResult;
import org.joml.Vector3f;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

public class GenkiDamaEntity extends ThrowableItemProjectile {
    private float damageMultiplier = 1.0F;

    public GenkiDamaEntity(EntityType<? extends ThrowableItemProjectile> type, Level level) {
        super(type, level);
    }

    public GenkiDamaEntity(Level level, LivingEntity shooter) {
        super(hniht203.dragonball.dragonballmod.Dragonballmod.GENKI_DAMA.get(), shooter, level);
    }

    public void setDamageMultiplier(float multiplier) {
        this.damageMultiplier = multiplier;
    }

    @Override
    protected Item getDefaultItem() { return Items.AIR; }

    @Override
    protected void onHit(HitResult result) {
        if (!this.level().isClientSide) {
            float damage = 50000.0F * this.damageMultiplier;

            // 1. SÁT THƯƠNG MÔI TRƯỜNG: Vụ nổ khổng lồ phá hủy địa hình (Bán kính 20)
            this.level().explode(this, this.getX(), this.getY(), this.getZ(), 25.0F, Level.ExplosionInteraction.TNT);

            // 2. ÉP SÁT THƯƠNG CHUẨN LÊN THỰC THỂ
            java.util.List<LivingEntity> entities = this.level().getEntitiesOfClass(LivingEntity.class, this.getBoundingBox().inflate(50.0D));
            for (LivingEntity e : entities) {
                if (e != this.getOwner()) {
                    // Dùng damageSources().generic() để xuyên mọi loại giáp và kháng nổ
                    e.hurt(this.level().damageSources().generic(), damage);
                }
            }

            this.discard();
        }
    }

    @Override
    public void tick() {
        super.tick();
        if (this.level().isClientSide) {
            Vector3f blueAura = new Vector3f(0.2f, 0.8f, 1.0f);
            for (int i = 0; i < 150; i++) {
                double angle1 = this.random.nextDouble() * Math.PI * 2;
                double angle2 = this.random.nextDouble() * Math.PI * 2;
                double radius = 12.0; // Giữ quả cầu khổng lồ trong lúc bay
                double x = radius * Math.sin(angle1) * Math.cos(angle2);
                double y = radius * Math.sin(angle1) * Math.sin(angle2);
                double z = radius * Math.cos(angle1);

                this.level().addParticle(new DustParticleOptions(blueAura, 6.0f),
                        this.getX() + x, this.getY() + y, this.getZ() + z, 0, 0, 0);
            }
        }
    }
}