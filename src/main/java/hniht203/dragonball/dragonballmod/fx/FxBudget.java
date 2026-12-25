package hniht203.dragonball.dragonballmod.fx;

import hniht203.dragonball.dragonballmod.config.DbConfig;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.world.level.Level;
import org.joml.Vector3f;

/**
 * NGÂN SÁCH HẠT: mọi hiệu ứng hạt của mod đi qua đây để không làm máy đứng hình.
 *
 * - dust(): hạt bụi màu. Trong Minecraft, hạt bụi to SỐNG LÂU HƠN theo đúng kích thước
 *   (cỡ 5 sống gấp 5 lần cỡ 1) nên cỡ lớn làm số hạt đang tồn tại tăng vọt. Ta chặn kích thước tối đa.
 * - add(): chỉ phát một phần hạt, theo cấu hình particleAmount và tuỳ chọn Particles của game.
 */
public final class FxBudget {
    private FxBudget() {}

    public static final float MAX_DUST_SIZE = 1.6F;

    public static DustParticleOptions dust(Vector3f color, float size) {
        return new DustParticleOptions(color, Math.min(size, MAX_DUST_SIZE));
    }

    /** Chỉ dùng phía client (trong nhánh level.isClientSide). */
    public static void add(Level level, ParticleOptions particle, double x, double y, double z, double vx, double vy, double vz) {
        float keep = (float) (double) DbConfig.PARTICLE_AMOUNT.get() * ClientParticleSetting.multiplier();
        if (keep < 1.0F && level.random.nextFloat() >= keep) return;
        level.addParticle(particle, x, y, z, vx, vy, vz);
    }
}
