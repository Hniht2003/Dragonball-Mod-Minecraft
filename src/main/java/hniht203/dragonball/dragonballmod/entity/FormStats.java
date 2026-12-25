package hniht203.dragonball.dragonballmod.entity;

/**
 * BẢNG CHỈ SỐ THEO DẠNG (FORM). Muốn chỉnh sức mạnh/máu thì chỉ sửa file này.
 *
 * Cách hoạt động:
 *  - Cột "display..." là con số hiển thị / thiết kế (có thể rất lớn).
 *  - Minecraft bản gốc giới hạn cứng: sát thương 2048, giáp 30, độ cứng giáp 20, máu 1024.
 *    Số vượt giới hạn sẽ bị cắt, nên khi áp vào entity ta dùng realXxx() (đã cắt sẵn).
 *  - Sức mạnh THẬT giữa các Goku với nhau nằm ở GokuEntity.hurt() (bảng chênh lệch tier theo %máu),
 *    không phải ở sát thương/giáp ở đây.
 *  - Máu hiển thị trên boss bar = máu thật x hpDisplayMultiplier.
 */
public record FormStats(double hp, double damage, double speed, double armor, double toughness, long hpDisplayMultiplier) {

    // Giới hạn của Minecraft vanilla
    public static final double CAP_HP = 1024.0D;
    public static final double CAP_DAMAGE = 2048.0D;
    public static final double CAP_ARMOR = 30.0D;
    public static final double CAP_TOUGHNESS = 20.0D;

    public static final int MAX_FORM = 9;

    // Chỉ số 0 = không dùng, 1 = Base, 2 = SSJ1 ... 9 = MUI
    private static final FormStats[] TABLE = {
            null,
            new FormStats(75.0D,   10_000.0D,     0.40D,      1_000.0D,     500.0D,       1_000L),     // 1 Base
            new FormStats(375.0D,  60_000.0D,     0.60D,      5_000.0D,   2_500.0D,      10_000L),     // 2 SSJ1
            new FormStats(750.0D,  180_000.0D,    0.80D,     10_000.0D,   5_000.0D,      10_000L),     // 3 SSJ2
            new FormStats(1000.0D, 600_000.0D,    1.10D,     25_000.0D,  12_500.0D,      30_000L),     // 4 SSJ3
            new FormStats(1000.0D, 2_500_000.0D,  1.50D,    150_000.0D,  50_000.0D,     100_000L),     // 5 SSJ4
            new FormStats(1000.0D, 4_000_000.0D,  1.75D,    400_000.0D, 200_000.0D,     200_000L),     // 6 SSJ God
            new FormStats(1000.0D, 10_000_000.0D, 2.00D,  1_000_000.0D, 500_000.0D,     500_000L),     // 7 SSJ Blue
            // UI / MUI: tốc độ nền thấp để dáng đi tản bộ, lúc né/dash mới nhanh
            new FormStats(1000.0D, 50_000_000.0D, 0.05D,  5_000_000.0D, 1_200_000.0D, 1_000_000L),     // 8 UI
            new FormStats(1000.0D, 100_000_000.0D, 0.03D, 10_000_000.0D, 2_500_000.0D, 1_500_000L),    // 9 MUI
    };

    public static FormStats get(int form) {
        int i = Math.max(1, Math.min(MAX_FORM, form));
        return TABLE[i];
    }

    public double realHp() { return Math.min(hp, CAP_HP); }
    public double realDamage() { return Math.min(damage, CAP_DAMAGE); }
    public double realArmor() { return Math.min(armor, CAP_ARMOR); }
    public double realToughness() { return Math.min(toughness, CAP_TOUGHNESS); }
}
