package hniht203.dragonball.dragonballmod.entity;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;

public class GokuRenderer extends MobRenderer<GokuEntity, HumanoidModel<GokuEntity>> {

    private static final ResourceLocation GOKU_TEXTURE = new ResourceLocation("dragonballmod", "textures/entity/goku.png");
    private static final ResourceLocation SSJ_TEXTURE = new ResourceLocation("dragonballmod", "textures/entity/ssj1.png");
    private static final ResourceLocation SSJ2_TEXTURE = new ResourceLocation("dragonballmod", "textures/entity/ssj2.png");
    // Thêm đường dẫn SSJ3 nếu bạn test:
    // private static final ResourceLocation SSJ3_TEXTURE = new ResourceLocation("dragonballmod", "textures/entity/ssj3.png");

    public GokuRenderer(EntityRendererProvider.Context context) {
        super(context, new HumanoidModel<>(context.bakeLayer(ModelLayers.PLAYER)), 0.5f);
    }

    @Override
    public ResourceLocation getTextureLocation(GokuEntity entity) {
        int form = entity.getEntityData().get(GokuEntity.FORM_LEVEL);

        // Nếu bạn test SSJ3 (form == 4) thì mở dòng dưới ra nhé:
        // if (form == 4) return SSJ3_TEXTURE;

        if (form == 3) {
            return SSJ2_TEXTURE;
        } else if (form == 2) {
            return SSJ_TEXTURE;
        }

        return GOKU_TEXTURE;
    }

    @Override
    protected void scale(GokuEntity entity, PoseStack poseStack, float partialTickTime) {
        // [ĐÃ SỬA] Đưa kích thước về chuẩn người chơi (1.0f) để không bị lỗi ẩn tóc / outer layer
        float scaleFactor = 1.0f;
        poseStack.scale(scaleFactor, scaleFactor, scaleFactor);
    }
}