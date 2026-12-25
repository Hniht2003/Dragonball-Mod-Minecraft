package hniht203.dragonball.dragonballmod.entity;

import hniht203.dragonball.dragonballmod.fx.FxBudget;

import hniht203.dragonball.dragonballmod.skill.BlockBreaker;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ThrowableItemProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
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
    protected Item getDefaultItem() { return Items.SEA_LANTERN; }

    @Override
    public void tick() {
        super.tick();
        if (!this.level().isClientSide && this.tickCount > 80) { this.discard(); return; }
        if (this.level().isClientSide) {
            Vector3f cyanColor = new Vector3f(0.0f, 1.0f, 1.0f);
            for (int i = 0; i < 14; i++) {
                double offsetX = (this.random.nextDouble() - 0.5) * 4.0;
                double offsetY = (this.random.nextDouble() - 0.5) * 4.0;
                double offsetZ = (this.random.nextDouble() - 0.5) * 4.0;

                FxBudget.add(this.level(), FxBudget.dust(cyanColor, 3.5f),
                        this.getX() + offsetX, this.getY() + offsetY, this.getZ() + offsetZ, 0, 0, 0);

                if (i % 5 == 0 && i < 10) {
                    FxBudget.add(this.level(), net.minecraft.core.particles.ParticleTypes.FLASH,
                            this.getX(), this.getY(), this.getZ(), 0, 0, 0);
                }
            }
        }
    }

    @Override
    protected void onHit(HitResult result) {
        if (!this.level().isClientSide) {
            float damage = 10000.0F * this.damageMultiplier;

            // Sát thương thực thể
            AABB area = this.getBoundingBox().inflate(12.0D);
            this.level().getEntitiesOfClass(LivingEntity.class, area).forEach(e -> {
                if (e != this.getOwner()) e.hurt(this.damageSources().indirectMagic(this, this.getOwner()), damage);
            });

            // [MỚI] TIA LASER PHÁ HỦY ĐỊA HÌNH
            Vec3 impactPos = result.getLocation(); // Vị trí chạm nổ
            Vec3 direction = this.getDeltaMovement().normalize(); // Hướng bay của tia Kame
            int length = 50; // Chiều dài đường hầm khoét được
            int radius = 5;  // Độ rộng của tia Kame

            // Khoét đường hầm: xếp vào hàng đợi, phá dần mỗi tick (không giật lag)
            java.util.Set<BlockPos> tunnel = new java.util.LinkedHashSet<>();
            for (int step = 0; step < length; step++) {
                Vec3 centerAtStep = impactPos.add(direction.scale(step));
                for (int x = -radius; x <= radius; x++) {
                    for (int y = -radius; y <= radius; y++) {
                        for (int z = -radius; z <= radius; z++) {
                            if (x * x + y * y + z * z <= radius * radius) {
                                tunnel.add(BlockPos.containing(centerAtStep.x + x, centerAtStep.y + y, centerAtStep.z + z));
                            }
                        }
                    }
                }
            }
            BlockBreaker.queueAll((ServerLevel) this.level(), tunnel, BlockBreaker.Mode.TUNNEL);

            // Nổ kèm hiệu ứng mồi
            this.level().explode(this, this.getX(), this.getY(), this.getZ(), 10.0F, Level.ExplosionInteraction.NONE);
            this.discard();
        }
    }
}