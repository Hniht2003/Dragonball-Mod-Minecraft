package hniht203.dragonball.dragonballmod.skill;

import hniht203.dragonball.dragonballmod.Dragonballmod;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;

/** Các kiểu dịch chuyển DÙNG CHUNG cho mọi nhân vật. */
public final class MovementSkills {
    private MovementSkills() {}

    /** Dịch chuyển lên cao quanh mục tiêu (dùng trước khi bắn Ki từ trên không). */
    public static void teleportHigh(Mob user, LivingEntity target) {
        double radius = 5.0 + user.getRandom().nextDouble() * 15.0;
        double angle = user.getRandom().nextDouble() * Math.PI * 2;
        double dx = target.getX() + Math.cos(angle) * radius;
        double dz = target.getZ() + Math.sin(angle) * radius;
        double dy = target.getY() + 15.0 + user.getRandom().nextDouble() * 10.0;
        user.teleportTo(dx, dy, dz);
        user.playSound(Dragonballmod.TELEPORT.get(), 1.0F, 1.0F);
    }

    /** Dịch chuyển tức thời (Instant Transmission): xuất hiện gần mục tiêu, gần hoặc xa tuỳ ngẫu nhiên. */
    public static void instantTransmission(Mob user, LivingEntity target, double distSq, boolean airCombat) {
        Vec3 targetPos = target.position();
        double yOffset;
        if (airCombat || Math.abs(user.getY() - target.getY()) > 4.0) {
            yOffset = targetPos.y + (user.getRandom().nextDouble() * 4.0);
        } else {
            yOffset = targetPos.y;
        }

        Vec3 pos;
        if (distSq > 400.0D || user.getRandom().nextFloat() < 0.5f) {
            pos = new Vec3(targetPos.x + (user.getRandom().nextDouble() - 0.5) * 5, yOffset, targetPos.z + (user.getRandom().nextDouble() - 0.5) * 5);
        } else {
            pos = new Vec3(targetPos.x + (user.getRandom().nextDouble() - 0.5) * 25, yOffset + 2.0, targetPos.z + (user.getRandom().nextDouble() - 0.5) * 25);
        }

        user.teleportTo(pos.x, pos.y, pos.z);
        user.playSound(Dragonballmod.TELEPORT.get(), 1.0F, 1.0F);
    }
}
