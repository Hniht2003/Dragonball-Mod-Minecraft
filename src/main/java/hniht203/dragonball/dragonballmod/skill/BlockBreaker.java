package hniht203.dragonball.dragonballmod.skill;

import hniht203.dragonball.dragonballmod.Dragonballmod;
import hniht203.dragonball.dragonballmod.config.DbConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * PHÁ BLOCK KHÔNG GÂY LAG.
 *
 * Vì sao cần: phá hàng chục nghìn block trong MỘT tick (Kamehameha, Genki Dama, hố đất...) làm server đứng hình,
 * còn destroyBlock() gửi hiệu ứng vỡ block (64 hạt + âm thanh) cho từng block về máy người chơi.
 *
 * Cách làm: xếp các vị trí vào hàng đợi, mỗi tick chỉ phá BLOCKS_PER_TICK block, không gửi hiệu ứng vỡ,
 * không cập nhật hàng xóm, không rơi vật phẩm. Tôn trọng gamerule mobGriefing.
 * Hàng đợi sắp từ tâm ra ngoài nên nhìn như vụ nổ lan rộng.
 */
@Mod.EventBusSubscriber(modid = Dragonballmod.MODID)
public final class BlockBreaker {
    private BlockBreaker() {}

    // cờ: gửi cho client + không cập nhật hình dạng hàng xóm
    private static final int FLAGS = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;

    public enum Mode {
        /** Bỏ qua block không phá được (bedrock) và chất lỏng. */
        NORMAL,
        /** Bỏ qua bedrock nhưng xoá cả chất lỏng. */
        TUNNEL,
        /** Xoá mọi thứ, kể cả bedrock. */
        ABSOLUTE
    }

    private record Entry(BlockPos pos, Mode mode) {}

    private static final Map<ResourceKey<Level>, ArrayDeque<Entry>> QUEUES = new HashMap<>();

    public static boolean canGrief(Level level) {
        return DbConfig.TERRAIN_DESTRUCTION.get() && level.getGameRules().getBoolean(GameRules.RULE_MOBGRIEFING);
    }

    /** Phá NGAY một block (dùng cho vài block, vd. Goku lao xuyên tường). */
    public static void clearNow(Level level, BlockPos pos) {
        if (level.isClientSide || !canGrief(level)) return;
        if (canBreak(level, pos, Mode.NORMAL)) {
            level.setBlock(pos, Blocks.AIR.defaultBlockState(), FLAGS);
        }
    }

    /** Xếp một danh sách block vào hàng đợi phá dần. */
    public static void queueAll(ServerLevel level, Collection<BlockPos> positions, Mode mode) {
        if (!canGrief(level) || positions.isEmpty()) return;
        ArrayDeque<Entry> q = QUEUES.computeIfAbsent(level.dimension(), k -> new ArrayDeque<>());
        for (BlockPos p : positions) q.add(new Entry(p.immutable(), mode));
    }

    /** Hình cầu, phá dần từ tâm ra ngoài. */
    public static void queueSphere(ServerLevel level, BlockPos center, int radius, Mode mode) {
        queueSphere(level, center, radius, radius, mode);
    }

    /** Hình cầu nhưng chỉ lấy từ y = -radius đến y = maxUp (dùng cho hố đất: không phá trời). */
    public static void queueSphere(ServerLevel level, BlockPos center, int radius, int maxUp, Mode mode) {
        if (!canGrief(level)) return;
        List<BlockPos> list = new ArrayList<>();
        for (int x = -radius; x <= radius; x++) {
            for (int y = -radius; y <= maxUp; y++) {
                for (int z = -radius; z <= radius; z++) {
                    if (x * x + y * y + z * z <= radius * radius) list.add(center.offset(x, y, z));
                }
            }
        }
        list.sort(Comparator.comparingDouble(p -> p.distSqr(center)));
        queueAll(level, list, mode);
    }

    private static boolean canBreak(Level level, BlockPos pos, Mode mode) {
        BlockState state = level.getBlockState(pos);
        if (state.isAir()) return false;
        if (mode == Mode.ABSOLUTE) return true;
        if (state.getDestroySpeed(level, pos) < 0.0F) return false;
        return mode == Mode.TUNNEL || state.getFluidState().isEmpty();
    }

    @SubscribeEvent
    public static void onLevelTick(TickEvent.LevelTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.level instanceof ServerLevel level)) return;
        ArrayDeque<Entry> q = QUEUES.get(level.dimension());
        if (q == null) return;

        int perTick = DbConfig.BLOCKS_PER_TICK.get();
        int budget = perTick;
        int scan = perTick * 10; // giới hạn số vị trí kiểm tra mỗi tick (nhiều vị trí là không khí)
        while (budget > 0 && scan-- > 0 && !q.isEmpty()) {
            Entry e = q.poll();
            if (canBreak(level, e.pos(), e.mode())) {
                level.setBlock(e.pos(), Blocks.AIR.defaultBlockState(), FLAGS);
                budget--;
            }
            // block không phá được/đã trống thì không tốn ngân sách
        }
        if (q.isEmpty()) QUEUES.remove(level.dimension());
    }

    /** Thoát thế giới thì bỏ hàng đợi, tránh phá nhầm sang thế giới khác. */
    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        QUEUES.clear();
    }
}
