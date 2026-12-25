package hniht203.dragonball.dragonballmod.entity;

import hniht203.dragonball.dragonballmod.fx.FxBudget;

import hniht203.dragonball.dragonballmod.skill.BlockBreaker;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ThrowableItemProjectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.HitResult;
import org.joml.Vector3f;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;

public class GenkiDamaEntity extends ThrowableItemProjectile {
    private float damageMultiplier = 1.0F;

    public GenkiDamaEntity(EntityType<? extends ThrowableItemProjectile> type, Level level) {
        super(type, level);
    }

    public GenkiDamaEntity(Level level, LivingEntity shooter) {
        super(hniht203.dragonball.dragonballmod.Dragonballmod.GENKI_DAMA.get(), shooter, level);
        this.setNoGravity(true);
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

            // 1. PHÁ ĐỊA HÌNH: hình cầu bán kính 25 (kể cả Bedrock), phá dần từ tâm ra ngoài mỗi tick
            this.level().explode(this, this.getX(), this.getY(), this.getZ(), 25.0F, Level.ExplosionInteraction.NONE);
            BlockBreaker.queueSphere((ServerLevel) this.level(), this.blockPosition(), 25, BlockBreaker.Mode.ABSOLUTE);

            // 2. SÁT THƯƠNG THỰC THỂ
            java.util.List<LivingEntity> entities = this.level().getEntitiesOfClass(LivingEntity.class, this.getBoundingBox().inflate(50.0D));
            for (LivingEntity e : entities) {
                if (e != this.getOwner()) {
                    e.hurt(this.damageSources().indirectMagic(this, this.getOwner()), damage);
                }
            }

            this.discard();
        }
    }

    @Override
    public void tick() {
        super.tick();
        if (!this.level().isClientSide && this.tickCount > 400) { this.discard(); return; }
        if (this.level().isClientSide) {
            Vector3f blueAura = new Vector3f(0.2f, 0.8f, 1.0f);
            for (int i = 0; i < 40; i++) {
                double angle1 = this.random.nextDouble() * Math.PI * 2;
                double angle2 = this.random.nextDouble() * Math.PI * 2;
                double radius = 12.0;
                double x = radius * Math.sin(angle1) * Math.cos(angle2);
                double y = radius * Math.sin(angle1) * Math.sin(angle2);
                double z = radius * Math.cos(angle1);

                FxBudget.add(this.level(), FxBudget.dust(blueAura, 4.0f),
                        this.getX() + x, this.getY() + y, this.getZ() + z, 0, 0, 0);
            }
        }
    }
}