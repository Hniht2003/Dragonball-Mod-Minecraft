package hniht203.dragonball.dragonballmod.entity;

import net.minecraft.core.BlockPos;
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

            // 1. SÁT THƯƠNG MÔI TRƯỜNG: Nổ mồi bằng hệ thống game
            this.level().explode(this, this.getX(), this.getY(), this.getZ(), 25.0F, Level.ExplosionInteraction.MOB);

            // [MỚI] THUẬT TOÁN HỦY DIỆT MỌI THỨ (KỂ CẢ BEDROCK)
            int radius = 25; // Bán kính quả cầu hủy diệt
            BlockPos center = this.blockPosition();
            for (int x = -radius; x <= radius; x++) {
                for (int y = -radius; y <= radius; y++) {
                    for (int z = -radius; z <= radius; z++) {
                        // Kiểm tra nếu khối này nằm trong hình cầu
                        if (x * x + y * y + z * z <= radius * radius) {
                            BlockPos targetPos = center.offset(x, y, z);
                            // Xóa sạch mọi thứ thành Khí (AIR), kể cả Bedrock (Ngoại trừ block Không khí)
                            if (!this.level().getBlockState(targetPos).isAir()) {
                                this.level().setBlockAndUpdate(targetPos, Blocks.AIR.defaultBlockState());
                            }
                        }
                    }
                }
            }

            // 2. SÁT THƯƠNG THỰC THỂ
            java.util.List<LivingEntity> entities = this.level().getEntitiesOfClass(LivingEntity.class, this.getBoundingBox().inflate(50.0D));
            for (LivingEntity e : entities) {
                if (e != this.getOwner()) {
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
                double radius = 12.0;
                double x = radius * Math.sin(angle1) * Math.cos(angle2);
                double y = radius * Math.sin(angle1) * Math.sin(angle2);
                double z = radius * Math.cos(angle1);

                this.level().addParticle(new DustParticleOptions(blueAura, 6.0f),
                        this.getX() + x, this.getY() + y, this.getZ() + z, 0, 0, 0);
            }
        }
    }
}