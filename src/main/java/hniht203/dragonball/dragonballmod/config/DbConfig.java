package hniht203.dragonball.dragonballmod.config;

import net.minecraftforge.common.ForgeConfigSpec;

/**
 * Cấu hình mod. File nằm ở: <thư mục game>/config/dragonballmod-common.toml
 * (khi chạy runClient: thư mục run/config/). Sửa file rồi vào lại thế giới là có hiệu lực.
 */
public final class DbConfig {
    private DbConfig() {}

    public static final ForgeConfigSpec SPEC;
    public static final ForgeConfigSpec.BooleanValue TERRAIN_DESTRUCTION;
    public static final ForgeConfigSpec.IntValue BLOCKS_PER_TICK;
    public static final ForgeConfigSpec.DoubleValue PARTICLE_AMOUNT;
    public static final ForgeConfigSpec.DoubleValue MELEE_DAMAGE_SCALE;
    public static final ForgeConfigSpec.BooleanValue DEBUG_COMBAT;

    static {
        ForgeConfigSpec.Builder b = new ForgeConfigSpec.Builder();

        b.push("terrain");
        TERRAIN_DESTRUCTION = b
                .comment("Cho phép chiêu thức phá địa hình (Kamehameha, Genki Dama, hố đất...). Tắt nếu thấy lag.")
                .define("terrainDestruction", false);
        BLOCKS_PER_TICK = b
                .comment("Số block tối đa được phá mỗi tick khi bật phá địa hình. Giảm xuống nếu còn lag.")
                .defineInRange("blocksPerTick", 1000, 100, 20000);
        b.pop();

        b.push("effects");
        PARTICLE_AMOUNT = b
                .comment("Lượng hạt hiệu ứng của mod (0.0 - 1.0). Giảm nếu máy yếu. Tuỳ chọn Particles của game vẫn được nhân thêm.")
                .defineInRange("particleAmount", 0.5D, 0.0D, 1.0D);
        b.pop();

        b.push("combat");
        MELEE_DAMAGE_SCALE = b
                .comment("Nhân sát thương đòn đánh thường/combo (không áp dụng cho chiêu Ki). 1.0 = bản cũ (mỗi cú đấm chỉ 0.5% máu khi cùng dạng).")
                .defineInRange("meleeDamageScale", 2.5D, 0.1D, 20.0D);
        DEBUG_COMBAT = b
                .comment("Ghi log mỗi cú đánh trúng Goku (ai đánh ai, trừ bao nhiêu máu) vào latest.log để kiểm tra lỗi.")
                .define("debugCombat", false);
        b.pop();

        SPEC = b.build();
    }
}
