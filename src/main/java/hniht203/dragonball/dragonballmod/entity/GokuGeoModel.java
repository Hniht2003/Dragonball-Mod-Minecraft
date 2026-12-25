package hniht203.dragonball.dragonballmod.entity;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import software.bernie.geckolib.constant.DataTickets;
import software.bernie.geckolib.core.animatable.model.CoreGeoBone;
import software.bernie.geckolib.core.animation.AnimationState;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.model.data.EntityModelData;

/** Nối Goku với file model (.geo.json), hoạt ảnh (.animation.json) và skin theo dạng. */
public class GokuGeoModel extends GeoModel<GokuEntity> {
    private static final String MOD = "dragonballmod";
    private static final ResourceLocation MODEL = new ResourceLocation(MOD, "geo/goku.geo.json");
    private static final ResourceLocation ANIMATION = new ResourceLocation(MOD, "animations/goku.animation.json");

    // Chỉ số 1 = Base ... 9 = MUI
    private static final ResourceLocation[] SKINS = {
            tex("goku"),   // (không dùng)
            tex("goku"),   // 1 Base
            tex("ssj1"),   // 2
            tex("ssj2"),   // 3
            tex("ssj3"),   // 4
            tex("ssj4"),   // 5
            tex("ssjg"),   // 6
            tex("ssjb"),   // 7
            tex("ui"),     // 8
            tex("mui"),    // 9
    };

    private static ResourceLocation tex(String name) {
        return new ResourceLocation(MOD, "textures/entity/" + name + ".png");
    }

    @Override
    public ResourceLocation getModelResource(GokuEntity animatable) { return MODEL; }

    @Override
    public ResourceLocation getAnimationResource(GokuEntity animatable) { return ANIMATION; }

    @Override
    public ResourceLocation getTextureResource(GokuEntity animatable) {
        int form = animatable.getEntityData().get(GokuEntity.FORM_LEVEL);
        return SKINS[Math.max(1, Math.min(9, form))];
    }

    /**
     * Đầu quay theo hướng nhìn. PHẢI gán thẳng giá trị (không cộng dồn),
     * vì GeckoLib không tự reset xương đầu mỗi khung hình: cộng dồn sẽ làm đầu xoay tròn.
     */
    @Override
    public void setCustomAnimations(GokuEntity animatable, long instanceId, AnimationState<GokuEntity> animationState) {
        CoreGeoBone head = getAnimationProcessor().getBone("head");
        if (head != null) {
            EntityModelData data = animationState.getData(DataTickets.ENTITY_MODEL_DATA);
            // góc hoạt ảnh của đầu (mọi hoạt ảnh đều có kênh 'head', GeckoLib gán lại mỗi khung hình)
            // + góc nhìn theo mục tiêu. Dùng giá trị hiện tại của xương nên PHẢI có kênh head trong mọi animation.
            head.setRotX(head.getRotX() + data.headPitch() * Mth.DEG_TO_RAD);
            head.setRotY(head.getRotY() + data.netHeadYaw() * Mth.DEG_TO_RAD);
        }
    }
}
