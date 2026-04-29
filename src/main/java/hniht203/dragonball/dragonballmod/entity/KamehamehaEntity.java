package hniht203.dragonball.dragonballmod.entity;

import net.minecraft.core.BlockPos;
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
        if (this.level().isClientSide) {
            Vector3f cyanColor = new Vector3f(0.0f, 1.0f, 1.0f);
            for (int i = 0; i < 50; i++) {
                double offsetX = (this.random.nextDouble() - 0.5) * 4.0;
                double offsetY = (this.random.nextDouble() - 0.5) * 4.0;
                double offsetZ = (this.random.nextDouble() - 0.5) * 4.0;

                this.level().addParticle(new net.minecraft.core.particles.DustParticleOptions(cyanColor, 5.0f),
                        this.getX() + offsetX, this.getY() + offsetY, this.getZ() + offsetZ, 0, 0, 0);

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
            float damage = 10000.0F * this.damageMultiplier;

            // Sát thương thực thể
            AABB area = this.getBoundingBox().inflate(12.0D);
            this.level().getEntitiesOfClass(LivingEntity.class, area).forEach(e -> {
                if (e != this.getOwner()) e.hurt(this.damageSources().magic(), damage);
            });

            // [MỚI] TIA LASER PHÁ HỦY ĐỊA HÌNH
            Vec3 impactPos = result.getLocation(); // Vị trí chạm nổ
            Vec3 direction = this.getDeltaMovement().normalize(); // Hướng bay của tia Kame
            int length = 50; // Chiều dài đường hầm khoét được
            int radius = 5;  // Độ rộng của tia Kame

            // Khoét một đường hầm hình trụ dọc theo hướng bay
            for (int step = 0; step < length; step++) {
                Vec3 centerAtStep = impactPos.add(direction.scale(step));

                for (int x = -radius; x <= radius; x++) {
                    for (int y = -radius; y <= radius; y++) {
                        for (int z = -radius; z <= radius; z++) {
                            // Tạo thành hình trụ tròn
                            if (x * x + y * y + z * z <= radius * radius) {
                                BlockPos targetPos = BlockPos.containing(centerAtStep.x + x, centerAtStep.y + y, centerAtStep.z + z);
                                BlockState state = this.level().getBlockState(targetPos);

                                // Nếu không phải Không Khí VÀ không phải Đá Nền (Bedrock) -> Phá hủy!
                                if (!state.isAir() && !state.is(Blocks.BEDROCK)) {
                                    this.level().setBlockAndUpdate(targetPos, Blocks.AIR.defaultBlockState());
                                }
                            }
                        }
                    }
                }
            }

            // Nổ kèm hiệu ứng mồi
            this.level().explode(this, this.getX(), this.getY(), this.getZ(), 10.0F, Level.ExplosionInteraction.MOB);
            this.discard();
        }
    }
}