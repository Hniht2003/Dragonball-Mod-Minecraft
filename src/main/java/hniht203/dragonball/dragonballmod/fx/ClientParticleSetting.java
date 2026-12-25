package hniht203.dragonball.dragonballmod.fx;

import net.minecraft.client.Minecraft;
import net.minecraft.client.ParticleStatus;

/** Đọc tuỳ chọn Particles của game. Tách riêng vì dùng lớp chỉ có ở client. */
final class ClientParticleSetting {
    private ClientParticleSetting() {}

    static float multiplier() {
        ParticleStatus status = Minecraft.getInstance().options.particles().get();
        return switch (status) {
            case ALL -> 1.0F;
            case DECREASED -> 0.5F;
            default -> 0.15F;
        };
    }
}
