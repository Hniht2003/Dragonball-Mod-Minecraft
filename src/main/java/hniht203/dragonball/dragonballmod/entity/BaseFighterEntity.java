package hniht203.dragonball.dragonballmod.entity;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.core.animation.Animation;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.AnimationState;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.core.object.PlayState;
import software.bernie.geckolib.util.GeckoLibUtil;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * LỚP CHA CHO MỌI NHÂN VẬT CHIẾN ĐẤU (Goku, sau này Vegeta...).
 *
 * Lớp này lo phần hoạt ảnh GeckoLib dùng chung. Nhân vật con chỉ cần nói 2 điều:
 *   - getAnimId():        tên nhân vật trong file hoạt ảnh, vd. "goku" -> "animation.goku.xxx"
 *   - getPoseAnimation(): đang ở tư thế đặc biệt nào (gồng Ki, bắn Kame...), hoặc null
 *
 * Có hai "bộ điều khiển" chạy song song:
 *   - "main":   tư thế/di chuyển (idle, walk, run, fly... và các tư thế chiêu thức) tự chọn theo trạng thái
 *   - "action": hành động một lần (đấm, đá, bắn Ki, ngã) do server gọi playAction("punch_r")
 */
public abstract class BaseFighterEntity extends Monster implements IDragonBallCharacter, GeoEntity {
    /** Các hành động một lần. Mỗi tên cần có animation.<id>.<tên> trong file hoạt ảnh. */
    private static final String[] ACTIONS = {"punch_r", "punch_l", "kick", "kick_high", "flurry", "spin_kick", "sweep_kick", "uppercut", "kick_flying", "backstep", "hit", "ki_shot_1h", "ki_shot_2h", "fall"};

    private final AnimatableInstanceCache animCache = GeckoLibUtil.createInstanceCache(this);
    private final Map<String, RawAnimation> animLookup = new ConcurrentHashMap<>();

    protected BaseFighterEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level);
    }

    /** Tên dùng trong file hoạt ảnh, vd. "goku". */
    protected abstract String getAnimId();

    /** Tư thế chiêu thức hiện tại (vd. "kamehameha") hoặc null nếu đang di chuyển bình thường. */
    protected abstract String getPoseAnimation();

    /** Tư thế nào chạy một lần rồi GIỮ nguyên động tác cuối (thay vì lặp lại). */
    protected boolean holdsLastFrame(String pose) { return false; }

    /** Gọi từ server để bật hoạt ảnh một lần (đấm, đá...). Tên phải nằm trong ACTIONS. */
    public void playAction(String name) {
        if (!this.level().isClientSide) {
            this.triggerAnim("action", name);
        }
    }

    // ---------------- GeckoLib ----------------

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.animCache;
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "main", 5, this::mainController));

        AnimationController<BaseFighterEntity> action = new AnimationController<>(this, "action", 2, state -> PlayState.STOP);
        for (String name : ACTIONS) {
            action.triggerableAnim(name, RawAnimation.begin().thenPlay(fullName(name)));
        }
        controllers.add(action);
    }

    private String fullName(String shortName) {
        return "animation." + getAnimId() + "." + shortName;
    }

    private RawAnimation lookup(String shortName, boolean hold) {
        return animLookup.computeIfAbsent(shortName + (hold ? "#h" : "#l"), k ->
                RawAnimation.begin().then(fullName(shortName), hold ? Animation.LoopType.HOLD_ON_LAST_FRAME : Animation.LoopType.LOOP));
    }

    /** Đang đứng hoặc chỉ lơ lửng thấp (trong 3 block) trên mặt đất -> coi như đứng đánh nhau, không phải bay. */
    private boolean nearGround() {
        if (this.onGround()) return true;
        net.minecraft.core.BlockPos p = this.blockPosition();
        for (int i = 1; i <= 3; i++) {
            if (!this.level().getBlockState(p.below(i)).isAir()) return true;
        }
        return false;
    }

    private PlayState mainController(AnimationState<BaseFighterEntity> state) {
        String pose = getPoseAnimation();
        if (pose != null) {
            return state.setAndContinue(lookup(pose, holdsLastFrame(pose)));
        }

        boolean moving = state.isMoving();
        if ((this.isAggressive() || this.hurtTime > 0) && nearGround() && !this.isInWater()) {
            return state.setAndContinue(lookup(moving ? "fight_move" : "fight_idle", false));
        }
        boolean fighting = this.isAggressive() || this.hurtTime > 0;
        if (fighting && !nearGround() && !this.isInWater() && this.walkAnimation.speed() < 0.8F) {
            // đang đánh nhau trên không: thế boxing lơ lửng
            return state.setAndContinue(lookup(moving ? "air_fight_move" : "air_fight_idle", false));
        }
        if (!nearGround() && !this.isInWater()) {
            return state.setAndContinue(lookup(moving ? "fly" : "hover", false));
        }
        if (moving) {
            boolean fast = this.walkAnimation.speed() > 0.6F;
            return state.setAndContinue(lookup(fast ? "run" : "walk", false));
        }
        return state.setAndContinue(lookup("idle", false));
    }
}
