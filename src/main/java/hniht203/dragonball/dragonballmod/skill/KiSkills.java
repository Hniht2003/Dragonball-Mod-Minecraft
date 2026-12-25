package hniht203.dragonball.dragonballmod.skill;

import hniht203.dragonball.dragonballmod.entity.GenkiDamaEntity;
import hniht203.dragonball.dragonballmod.entity.KamehamehaEntity;
import hniht203.dragonball.dragonballmod.entity.KiBlastEntity;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/**
 * Các chiêu bắn Ki DÙNG CHUNG. Nhân vật nào (Goku, Vegeta, ...) cũng gọi được:
 *   KiSkills.shootKi(vegeta, target, false, damageMulti, speedMulti);
 * Nhân vật tự quyết hệ số sát thương/tốc độ theo dạng của mình rồi truyền vào.
 */
public final class KiSkills {
    private KiSkills() {}

    /** Chưởng Ki thường hoặc loạt đạn (barrage). */
    public static KiBlastEntity shootKi(Mob shooter, LivingEntity target, boolean barrage, float damageMultiplier, float speedMultiplier) {
        KiBlastEntity blast = new KiBlastEntity(shooter.level(), shooter);
        blast.setDamageMultiplier(damageMultiplier);
        if (barrage) {
            blast.setBarrage(true);
            blast.shoot(
                    target.getX() - shooter.getX() + (shooter.getRandom().nextDouble() - 0.5) * 2.0,
                    target.getY(0.5D) - shooter.getY(0.5D) + (shooter.getRandom().nextDouble() - 0.5) * 1.5,
                    target.getZ() - shooter.getZ() + (shooter.getRandom().nextDouble() - 0.5) * 2.0,
                    3.5F * speedMultiplier, 0.0F);
            shooter.playSound(SoundEvents.FIRECHARGE_USE, 0.8F, 1.5F);
        } else {
            blast.shoot(
                    target.getX() - shooter.getX(),
                    target.getY(0.5D) - shooter.getY(0.5D),
                    target.getZ() - shooter.getZ(),
                    2.5F * speedMultiplier, 0.0F);
            shooter.playSound(SoundEvents.FIRECHARGE_USE, 1.0F, 1.0F);
        }
        shooter.level().addFreshEntity(blast);
        return blast;
    }

    /** Bắn 1-2 quả cầu Ki lớn. Trả về danh sách để người gọi theo dõi (vd. cho hiệu ứng nổ). */
    public static List<KiBlastEntity> shootKiSphere(Mob shooter, LivingEntity target, int count, float damageMultiplier, float speedMultiplier) {
        List<KiBlastEntity> result = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            KiBlastEntity blast = new KiBlastEntity(shooter.level(), shooter);
            blast.setDamageMultiplier(damageMultiplier);
            double offsetX = (count == 2 && i == 1) ? 1.5 : 0.0;
            blast.shoot(
                    target.getX() - shooter.getX() + offsetX,
                    target.getY(0.5D) - shooter.getY(0.5D),
                    target.getZ() - shooter.getZ(),
                    3.5F * speedMultiplier, 0.0F);
            shooter.level().addFreshEntity(blast);
            result.add(blast);
        }
        shooter.playSound(SoundEvents.GENERIC_EXPLODE, 1.5F, 1.2F);
        return result;
    }

    /** Kamehameha. Tốc độ thực = 4.0 x speedMultiplier. */
    public static KamehamehaEntity shootKame(Mob shooter, LivingEntity target, float damageMultiplier, float speedMultiplier) {
        KamehamehaEntity beam = new KamehamehaEntity(shooter.level(), shooter);
        beam.setDamageMultiplier(damageMultiplier);
        beam.shoot(
                target.getX() - shooter.getX(),
                target.getY(0.5D) - shooter.getY(0.5D),
                target.getZ() - shooter.getZ(),
                4.0F * speedMultiplier, 0.0F);
        shooter.level().addFreshEntity(beam);
        return beam;
    }

    /** Genki Dama: quả cầu xuất hiện phía trên đầu người bắn (heightOffset) rồi lao về mục tiêu. */
    public static GenkiDamaEntity shootGenkiDama(Mob shooter, LivingEntity target, float damageMultiplier, float speedMultiplier, double heightOffset) {
        GenkiDamaEntity ball = new GenkiDamaEntity(shooter.level(), shooter);
        ball.setDamageMultiplier(damageMultiplier);

        Vec3 dir = target.position().subtract(shooter.position()).normalize();
        double startX = shooter.getX() + dir.x * 2.0;
        double startY = shooter.getY() + heightOffset;
        double startZ = shooter.getZ() + dir.z * 2.0;
        ball.setPos(startX, startY, startZ);

        ball.shoot(target.getX() - startX, target.getY(0.5D) - startY, target.getZ() - startZ, 1.0F * speedMultiplier, 0.0F);
        shooter.level().addFreshEntity(ball);
        return ball;
    }
}
